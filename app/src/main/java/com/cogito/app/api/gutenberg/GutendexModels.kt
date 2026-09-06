package com.cogito.app.api.gutenberg

import com.google.gson.annotations.SerializedName

data class GutendexSearchResponse(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<GutenbergBookItem> = emptyList()
)

data class GutenbergBookItem(
    val id: Int,
    val title: String,
    val authors: List<GutenbergAuthor> = emptyList(),
    val languages: List<String> = listOf("en"),
    @SerializedName("download_count") val downloadCount: Int = 0,
    val formats: Map<String, String> = emptyMap()
) {
    fun getFormattedAuthor(): String {
        return if (authors.isNotEmpty()) {
            authors.joinToString(", ") { it.name }
        } else {
            "Unknown Author"
        }
    }

    fun getPlainTextUrl(): String {
        return formats["text/plain; charset=utf-8"]
            ?: formats["text/plain; charset=us-ascii"]
            ?: formats["text/plain; charset=iso-8859-1"]
            ?: formats["text/plain"]
            ?: formats.entries.firstOrNull { it.key.startsWith("text/plain") }?.value
            ?: "https://www.gutenberg.org/cache/epub/$id/pg$id.txt"
    }

    fun getCoverImageUrl(): String {
        return formats["image/jpeg"]
            ?: "https://www.gutenberg.org/cache/epub/$id/pg$id.cover.medium.jpg"
    }
}

data class GutenbergAuthor(
    val name: String,
    @SerializedName("birth_year") val birthYear: Int? = null,
    @SerializedName("death_year") val deathYear: Int? = null
)
