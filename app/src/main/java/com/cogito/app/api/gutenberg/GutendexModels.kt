package com.cogito.app.api.gutenberg

import com.google.gson.annotations.SerializedName

data class GutendexSearchResponse(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<GutenbergBookItem>
)

data class GutenbergBookItem(
    val id: Int,
    val title: String,
    val authors: List<GutenbergAuthor>,
    val languages: List<String>,
    @SerializedName("download_count") val downloadCount: Int,
    val formats: Map<String, String>
) {
    fun getFormattedAuthor(): String {
        return authors.joinToString(", ") { it.name }
    }

    fun getPlainTextUrl(): String? {
        return formats["text/plain; charset=utf-8"]
            ?: formats["text/plain; charset=us-ascii"]
            ?: formats["text/plain"]
            ?: formats.entries.firstOrNull { it.key.startsWith("text/plain") }?.value
    }
}

data class GutenbergAuthor(
    val name: String,
    @SerializedName("birth_year") val birthYear: Int? = null,
    @SerializedName("death_year") val deathYear: Int? = null
)
