package com.cogito.app.api.gemini

import com.google.gson.annotations.SerializedName

data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = GenerationConfig(
        responseMimeType = "application/json",
        temperature = 0.7f
    )
)

data class Content(
    val parts: List<Part>,
    val role: String = "user"
)

data class Part(
    val text: String
)

data class GenerationConfig(
    val responseMimeType: String? = "application/json",
    val temperature: Float? = 0.7f
)

data class GenerateContentResponse(
    val candidates: List<Candidate>? = null,
    val promptFeedback: PromptFeedback? = null,
    val error: GeminiError? = null
)

data class Candidate(
    val content: CandidateContent? = null,
    val finishReason: String? = null
)

data class CandidateContent(
    val parts: List<Part>? = null,
    val role: String? = null
)

data class PromptFeedback(
    val blockReason: String? = null
)

data class GeminiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

data class RawFlashcard(
    @SerializedName("front") val front: String? = null,
    @SerializedName("back") val back: String? = null,
    @SerializedName("question") val question: String? = null,
    @SerializedName("answer") val answer: String? = null
) {
    fun toCardPair(): Pair<String, String>? {
        val q = front?.trim() ?: question?.trim()
        val a = back?.trim() ?: answer?.trim()
        return if (!q.isNullOrEmpty() && !a.isNullOrEmpty()) {
            Pair(q, a)
        } else {
            null
        }
    }
}
