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
    ): GeminiResult<List<MicroCardData>> {
        val apiKey = apiKeyProvider.getApiKey()
        if (apiKey.isBlank()) {
            return GeminiResult.Error("Gemini API key is not configured. Please add your key in Settings.")
        }

        val prompt = buildTopicPrompt(topic, cardCount)
        val model = apiKeyProvider.getSelectedModel()

        return callGeminiWithFallback(model, apiKey, prompt)
    }

    suspend fun generateFlashcardsForChapter(
        bookTitle: String,
        chapterTitle: String,
        chapterText: String,
        cardCount: Int = 8
    ): GeminiResult<List<MicroCardData>> {
        val apiKey = apiKeyProvider.getApiKey()
        if (apiKey.isBlank()) {
            return GeminiResult.Error("Gemini API key is not configured. Please add your key in Settings.")
        }

        val prompt = buildChapterPrompt(bookTitle, chapterTitle, chapterText, cardCount)
        val model = apiKeyProvider.getSelectedModel()

        return callGeminiWithFallback(model, apiKey, prompt)
    }

    private suspend fun callGeminiWithFallback(
        preferredModel: String,
        apiKey: String,
        prompt: String
    ): GeminiResult<List<MicroCardData>> {
        val modelsToTry = listOf(
            preferredModel,
            "gemini-flash-lite-latest",
            "gemini-3.1-flash-lite",
            "gemini-3.6-flash"
        ).distinct()

        var lastErrorMessage = "Unknown error"

        for (model in modelsToTry) {
            val result = executeGenerateRequest(model, apiKey, prompt)
            when (result) {
                is GeminiResult.Success -> return result
                is GeminiResult.Error -> {
                    lastErrorMessage = result.message
                    if (result.isRateLimit) {
                        delay(2000)
                    } else {
                        delay(500)
                    }
                }
            }
        }

        return GeminiResult.Error(lastErrorMessage)
    }

    private suspend fun executeGenerateRequest(
        model: String,
        apiKey: String,
        prompt: String
    ): GeminiResult<List<MicroCardData>> {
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

            val response = apiService.generateContent(model, apiKey, request)

            if (response.isSuccessful) {
                val body = response.body()
                val candidate = body?.candidates?.firstOrNull()
                // Extract text from parts, filtering out empty or null parts
                val responseText = candidate?.content?.parts
                    ?.mapNotNull { it.text }
                    ?.filter { it.isNotBlank() }
                    ?.joinToString("\n")

                if (responseText.isNullOrBlank()) {
                    return GeminiResult.Error("Model returned an empty response.")
                }

                val cards = parseFlashcardsJson(responseText)
                if (cards.isEmpty()) {
                    return GeminiResult.Error("Failed to parse micro-learning cards from model response.")
                }
                return GeminiResult.Success(cards)
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string() ?: ""

                if (code == 503) {
                    return GeminiResult.Error("Model $model temporarily at capacity.", isRateLimit = false)
                }
                if (code == 429) {
                    return GeminiResult.Error("Rate limit reached. Please wait a moment.", isRateLimit = true)
                }
                if (code == 400 && errorBody.contains("API_KEY_INVALID", ignoreCase = true)) {
                    return GeminiResult.Error("Invalid Gemini API Key. Please verify your key in Settings.")
                }
                return GeminiResult.Error("API error ($code): $errorBody")
            }
        } catch (e: Exception) {
            return GeminiResult.Error(e.localizedMessage ?: "Network connection error.")
        }
    }

    fun parseFlashcardsJson(rawJson: String): List<MicroCardData> {
        val cleanJson = sanitizeJsonText(rawJson)

        return try {
            val listType = object : TypeToken<List<RawFlashcard>>() {}.type
            val rawList: List<RawFlashcard> = gson.fromJson(cleanJson, listType) ?: emptyList()
            rawList.mapNotNull { it.toMicroCard() }
        } catch (e: Exception) {
            val arrayStart = cleanJson.indexOf('[')
            val arrayEnd = cleanJson.lastIndexOf(']')
            if (arrayStart != -1 && arrayEnd != -1 && arrayEnd > arrayStart) {
                val subJson = cleanJson.substring(arrayStart, arrayEnd + 1)
                try {
                    val listType = object : TypeToken<List<RawFlashcard>>() {}.type
                    val rawList: List<RawFlashcard> = gson.fromJson(subJson, listType) ?: emptyList()
                    rawList.mapNotNull { it.toMicroCard() }
                } catch (e2: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }
    }

    companion object {
        fun buildChapterPrompt(
            bookTitle: String,
            chapterTitle: String,
            chapterText: String,
            cardCount: Int
        ): String {
            val safeChapterText = if (chapterText.length > 45_000) {
                chapterText.take(45_000) + "\n...[truncated]"
            } else {
                chapterText
            }

            return """
You are an expert educator and philosopher transforming '$bookTitle' ($chapterTitle) into bite-sized micro-learning cards.
CRITICAL PEDAGOGICAL RULE: This is a MICRO-LEARNING app to replace social media scrolling with reading classic books. The user HAS NOT read the book yet! DO NOT ask quiz questions without teaching the concept first.

For each card, provide:
1. "insight": TEACH FIRST. A clear, absorbing 2-4 sentence explanation or story summarizing a key philosophical insight, character turning point, or core argument from this chapter. The reader must learn the concept directly by reading this paragraph.
2. "front": ACTIVE RECALL. A thought-provoking reflection or question asking the reader to explain or apply the wisdom they just learned in the "insight" above.
3. "back": KEY TAKEAWAY. A concise, memorable answer with the core takeaway and actionable life application.

Generate $cardCount cards from this chapter:
$safeChapterText

Return ONLY a valid JSON array of objects with keys: "insight", "front", "back". No other text.
""".trimIndent()
        }

        fun buildTopicPrompt(topic: String, cardCount: Int): String {
            return """
You are an expert micro-learning instructor teaching the topic: '$topic'.
CRITICAL RULE: The user is here to learn and absorb this topic in bite-sized chunks to replace doom-scrolling. DO NOT ask quiz questions without teaching first!

For each card, provide:
1. "insight": TEACH FIRST. A clear, engaging 2-4 sentence explanation of a core mechanism, foundational principle, or key historical event of this topic.
2. "front": ACTIVE RECALL. A question or reflection prompting the reader to apply or explain the concept they just learned above.
3. "back": KEY TAKEAWAY. A clear, crisp answer reinforcing the core concept.

Generate $cardCount cards. Return ONLY a valid JSON array of objects with keys: "insight", "front", "back". No other text.
""".trimIndent()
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
