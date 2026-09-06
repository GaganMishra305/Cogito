package com.cogito.app.api.gemini

import com.cogito.app.api.ApiKeyManager
import com.cogito.app.api.ApiKeyProvider
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

sealed class GeminiResult<out T> {
    data class Success<T>(val data: T) : GeminiResult<T>()
    data class Error(val message: String, val isRateLimit: Boolean = false) : GeminiResult<Nothing>()
}

class GeminiClient(
    private val apiKeyProvider: ApiKeyProvider,
    private val apiService: GeminiApiService = createDefaultService()
) {
    private val gson = Gson()

    suspend fun generateFlashcardsForTopic(
        topic: String,
        cardCount: Int = 15
    ): GeminiResult<List<Pair<String, String>>> {
        val apiKey = apiKeyProvider.getApiKey()
        if (apiKey.isBlank()) {
            return GeminiResult.Error("Gemini API key is not configured. Please add your key in Settings.")
        }

        val prompt = buildTopicPrompt(topic, cardCount)
        val model = apiKeyProvider.getSelectedModel()

        return callGeminiWithRetry(model, apiKey, prompt)
    }

    suspend fun generateFlashcardsForChapter(
        bookTitle: String,
        chapterTitle: String,
        chapterText: String,
        cardCount: Int = 10
    ): GeminiResult<List<Pair<String, String>>> {
        val apiKey = apiKeyProvider.getApiKey()
        if (apiKey.isBlank()) {
            return GeminiResult.Error("Gemini API key is not configured. Please add your key in Settings.")
        }

        val prompt = buildChapterPrompt(bookTitle, chapterTitle, chapterText, cardCount)
        val model = apiKeyProvider.getSelectedModel()

        return callGeminiWithRetry(model, apiKey, prompt)
    }

    private suspend fun callGeminiWithRetry(
        model: String,
        apiKey: String,
        prompt: String,
        maxRetries: Int = 2
    ): GeminiResult<List<Pair<String, String>>> {
        var currentAttempt = 0
        var currentModel = model
        var lastErrorMessage = "Unknown error"

        while (currentAttempt <= maxRetries) {
            try {
                val request = GenerateContentRequest(
                    contents = listOf(
                        Content(parts = listOf(Part(text = prompt)))
                    ),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.7f
                    )
                )

                val response = apiService.generateContent(currentModel, apiKey, request)

                if (response.isSuccessful) {
                    val body = response.body()
                    val candidate = body?.candidates?.firstOrNull()
                    val responseText = candidate?.content?.parts?.firstOrNull()?.text

                    if (responseText.isNullOrBlank()) {
                        return GeminiResult.Error("Model returned an empty response.")
                    }

                    val cards = parseFlashcardsJson(responseText)
                    if (cards.isEmpty()) {
                        return GeminiResult.Error("Failed to parse flashcards from model response.")
                    }
                    return GeminiResult.Success(cards)
                } else {
                    val code = response.code()
                    val errorBody = response.errorBody()?.string() ?: ""
                    lastErrorMessage = "API error ($code): $errorBody"

                    // If 503 (model overloaded), auto-fallback to gemini-3.6-flash if using another model
                    if (code == 503 && currentModel != ApiKeyManager.DEFAULT_MODEL) {
                        currentModel = ApiKeyManager.DEFAULT_MODEL
                        currentAttempt++
                        delay(1000)
                        continue
                    }

                    if (code == 429) {
                        currentAttempt++
                        if (currentAttempt <= maxRetries) {
                            delay(2000L * currentAttempt)
                            continue
                        }
                        return GeminiResult.Error("Rate limit reached. Please wait a moment before trying again.", isRateLimit = true)
                    } else if (code == 400 && errorBody.contains("API_KEY_INVALID", ignoreCase = true)) {
                        return GeminiResult.Error("Invalid Gemini API Key. Please verify your key in Settings.")
                    }
                    return GeminiResult.Error(lastErrorMessage)
                }
            } catch (e: Exception) {
                lastErrorMessage = e.localizedMessage ?: "Network connection error."
                currentAttempt++
                if (currentAttempt <= maxRetries) {
                    delay(1500L * currentAttempt)
                }
            }
        }

        return GeminiResult.Error(lastErrorMessage)
    }

    fun parseFlashcardsJson(rawJson: String): List<Pair<String, String>> {
        val cleanJson = sanitizeJsonText(rawJson)

        return try {
            val listType = object : TypeToken<List<RawFlashcard>>() {}.type
            val rawList: List<RawFlashcard> = gson.fromJson(cleanJson, listType) ?: emptyList()
            rawList.mapNotNull { it.toCardPair() }
        } catch (e: Exception) {
            val arrayStart = cleanJson.indexOf('[')
            val arrayEnd = cleanJson.lastIndexOf(']')
            if (arrayStart != -1 && arrayEnd != -1 && arrayEnd > arrayStart) {
                val subJson = cleanJson.substring(arrayStart, arrayEnd + 1)
                try {
                    val listType = object : TypeToken<List<RawFlashcard>>() {}.type
                    val rawList: List<RawFlashcard> = gson.fromJson(subJson, listType) ?: emptyList()
                    rawList.mapNotNull { it.toCardPair() }
                } catch (e2: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }
    }

    companion object {
        fun buildTopicPrompt(topic: String, cardCount: Int): String {
            return "Generate $cardCount flashcards for studying the topic: '$topic'. " +
                    "Each card should have a clear, concise question on the front and a correct, concise answer on the back. " +
                    "Return ONLY a JSON array of objects with 'front' and 'back' string fields. No other text."
        }

        fun buildChapterPrompt(
            bookTitle: String,
            chapterTitle: String,
            chapterText: String,
            cardCount: Int
        ): String {
            val safeChapterText = if (chapterText.length > 50_000) {
                chapterText.take(50_000) + "\n...[truncated]"
            } else {
                chapterText
            }

            return "Here is the text of $chapterTitle from '$bookTitle':\n\n" +
                    "$safeChapterText\n\n" +
                    "Generate $cardCount flashcards testing understanding of the key events, characters, ideas, or arguments in this chapter. " +
                    "Each card should have a clear question on the front and a correct, concise answer on the back. " +
                    "Return ONLY a JSON array of objects with 'front' and 'back' string fields. No other text."
        }

        fun sanitizeJsonText(text: String): String {
            var trimmed = text.trim()
            if (trimmed.startsWith("```json")) {
                trimmed = trimmed.removePrefix("```json")
            } else if (trimmed.startsWith("```")) {
                trimmed = trimmed.removePrefix("```")
            }

            if (trimmed.endsWith("```")) {
                trimmed = trimmed.removeSuffix("```")
            }
            return trimmed.trim()
        }

        fun createDefaultService(): GeminiApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl("https://generativelanguage.googleapis.com/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GeminiApiService::class.java)
        }
    }
}
