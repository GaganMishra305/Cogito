package com.cogito.app.api.gutenberg

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class GutenbergSearchService(
    private val gutendexService: GutendexApiService? = null,
    private val okHttpClient: OkHttpClient = createDefaultClient()
) {
    private val booklinkPattern = Pattern.compile("<li class=\"booklink\">(.*?)</li>", Pattern.DOTALL)
    private val idPattern = Pattern.compile("href=\"/ebooks/(\\d+)\"")
    private val titlePattern = Pattern.compile("<span class=\"title\">(.*?)</span>")
    private val authorPattern = Pattern.compile("<span class=\"subtitle\">(.*?)</span>")
    private val extraPattern = Pattern.compile("<span class=\"extra\">(.*?)</span>")
    private val downloadsPattern = Pattern.compile("(\\d+)\\s+downloads?")

    suspend fun search(query: String): Result<List<GutenbergBookItem>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.success(emptyList())
        }

        // 1. Check curated catalog first for instant offline/cache matches
        val curated = CuratedGutenbergCatalog.search(trimmed)

        // 2. Perform direct Gutenberg.org search
        val directResult = searchDirectGutenberg(trimmed)
        val onlineBooks = if (directResult.isSuccess && directResult.getOrThrow().isNotEmpty()) {
            directResult.getOrThrow()
        } else {
            // Fallback to Gutendex mirror if direct Gutenberg search failed or returned nothing
            val fallback = searchGutendex(trimmed)
            if (fallback.isNotEmpty()) fallback else directResult.getOrNull() ?: emptyList()
        }

        // 3. Deduplicate and merge: Curated classics come first, followed by online results
        val combined = mutableListOf<GutenbergBookItem>()
        val seenIds = mutableSetOf<Int>()

        for (item in curated) {
            if (seenIds.add(item.id)) {
                combined.add(item)
            }
        }
        for (item in onlineBooks) {
            if (seenIds.add(item.id)) {
                combined.add(item)
            }
        }

        // If both failed and we found zero curated results, return failure with friendly error
        if (combined.isEmpty() && directResult.isFailure) {
            return@withContext Result.failure(
                directResult.exceptionOrNull() ?: Exception("Failed to reach Project Gutenberg")
            )
        }

        Result.success(combined)
    }

    private fun searchDirectGutenberg(query: String): Result<List<GutenbergBookItem>> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://www.gutenberg.org/ebooks/search/?query=$encoded"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile; Cogito/1.0)")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return Result.failure(Exception("Direct Gutenberg search returned HTTP ${response.code}"))
            }

            val html = response.body?.string().orEmpty()
            val parsed = parseGutenbergHtml(html)
            Result.success(parsed)
        } catch (e: Exception) {
            Log.w("GutenbergSearchService", "Direct search error: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun searchGutendex(query: String): List<GutenbergBookItem> {
        return try {
            if (gutendexService == null) return emptyList()
            val resp = gutendexService.searchBooks(query)
            if (resp.isSuccessful) {
                resp.body()?.results ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.w("GutenbergSearchService", "Gutendex fallback search error: ${e.message}")
            emptyList()
        }
    }

    fun parseGutenbergHtml(html: String): List<GutenbergBookItem> {
        val results = mutableListOf<GutenbergBookItem>()
        val matcher = booklinkPattern.matcher(html)
        while (matcher.find()) {
            val itemHtml = matcher.group(1) ?: continue
            val idMatch = idPattern.matcher(itemHtml)
            if (!idMatch.find()) continue
            val id = idMatch.group(1)?.toIntOrNull() ?: continue

            val titleMatch = titlePattern.matcher(itemHtml)
            val rawTitle = if (titleMatch.find()) titleMatch.group(1).orEmpty() else "Unknown Title"
            val title = cleanHtmlEntities(rawTitle)

            val authorMatch = authorPattern.matcher(itemHtml)
            val rawAuthor = if (authorMatch.find()) authorMatch.group(1).orEmpty() else ""
            val author = cleanHtmlEntities(rawAuthor)

            val extraMatch = extraPattern.matcher(itemHtml)
            val extra = if (extraMatch.find()) extraMatch.group(1).orEmpty() else ""
            val dlMatch = downloadsPattern.matcher(extra)
            val downloadCount = if (dlMatch.find()) dlMatch.group(1)?.toIntOrNull() ?: 0 else 0

            val authorsList = if (author.isNotBlank()) listOf(GutenbergAuthor(name = author)) else emptyList()
            val formats = mapOf(
                "text/plain; charset=utf-8" to "https://www.gutenberg.org/cache/epub/$id/pg$id.txt",
                "text/plain" to "https://www.gutenberg.org/ebooks/$id.txt.utf-8",
                "image/jpeg" to "https://www.gutenberg.org/cache/epub/$id/pg$id.cover.medium.jpg"
            )

            results.add(
                GutenbergBookItem(
                    id = id,
                    title = title,
                    authors = authorsList,
                    languages = listOf("en"),
                    downloadCount = downloadCount,
                    formats = formats
                )
            )
        }
        return results
    }

    fun cleanHtmlEntities(text: String): String {
        var result = text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace(Regex("<[^>]*>"), "")
            .trim()

        result = Regex("&#(\\d+);").replace(result) { match ->
            val code = match.groupValues[1].toIntOrNull()
            if (code != null) code.toChar().toString() else match.value
        }
        return result
    }

    companion object {
        fun createDefaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .build()
        }
    }
}
