package com.cogito.app.api.gutenberg

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class GutenbergBookDownloader(
    private val client: OkHttpClient = createDefaultClient()
) {
    suspend fun downloadBookText(url: String, bookId: Int? = null): Result<String> = withContext(Dispatchers.IO) {
        val resolvedId = bookId ?: extractBookIdFromUrl(url)
        val candidates = buildCandidateUrls(url, resolvedId)

        var lastException: Exception? = null

        for (candidateUrl in candidates) {
            try {
                val request = Request.Builder()
                    .url(candidateUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile; Cogito/1.0)")
                    .header("Accept", "text/plain,text/html,*/*")
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank() && !isHtmlErrorPage(body)) {
                        return@withContext Result.success(body)
                    }
                }
                response.close()
            } catch (e: Exception) {
                Log.w("GutenbergBookDownloader", "Failed to download from $candidateUrl: ${e.message}")
                lastException = e
            }
        }

        Result.failure(
            lastException ?: IOException("Failed to download book text from any Project Gutenberg mirror.")
        )
    }

    private fun extractBookIdFromUrl(url: String): Int? {
        val patterns = listOf(
            Regex("""(?:ebooks|epub|files|pg)/?(\d+)"""),
            Regex("""(\d+)\.txt""")
        )
        for (pattern in patterns) {
            val match = pattern.find(url)
            if (match != null) {
                return match.groupValues[1].toIntOrNull()
            }
        }
        return null
    }

    private fun buildCandidateUrls(primaryUrl: String, bookId: Int?): List<String> {
        val urls = mutableListOf<String>()
        if (primaryUrl.isNotBlank()) {
            urls.add(primaryUrl)
        }
        if (bookId != null && bookId > 0) {
            val defaults = listOf(
                "https://www.gutenberg.org/cache/epub/$bookId/pg$bookId.txt",
                "https://www.gutenberg.org/ebooks/$bookId.txt.utf-8",
                "https://www.gutenberg.org/files/$bookId/$bookId-0.txt",
                "https://www.gutenberg.org/files/$bookId/$bookId.txt"
            )
            for (defaultUrl in defaults) {
                if (!urls.contains(defaultUrl)) {
                    urls.add(defaultUrl)
                }
            }
        }
        return urls
    }

    private fun isHtmlErrorPage(body: String): Boolean {
        val snippet = body.take(400).lowercase()
        return snippet.contains("<!doctype html") ||
                snippet.contains("<html") ||
                snippet.contains("<title>404") ||
                snippet.contains("404 not found")
    }

    companion object {
        fun createDefaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .build()
        }
    }
}
