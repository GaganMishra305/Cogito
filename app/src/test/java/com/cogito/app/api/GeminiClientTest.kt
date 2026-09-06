package com.cogito.app.api

import com.cogito.app.api.gemini.GeminiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiClientTest {

    private val fakeApiKeyProvider = object : ApiKeyProvider {
        override fun getApiKey(): String = "test-api-key"
        override fun setApiKey(key: String) {}
        override fun hasApiKey(): Boolean = true
        override fun getSelectedModel(): String = "gemini-2.5-flash"
        override fun setSelectedModel(model: String) {}
    }

    @Test
    fun `test sanitizeJsonText strips markdown code fences`() {
        val fenced = """
            ```json
            [
              {"front": "What is Rome?", "back": "Capital of Italy"}
            ]
            ```
        """.trimIndent()

        val sanitized = GeminiClient.sanitizeJsonText(fenced)
        assertTrue(sanitized.startsWith("["))
        assertTrue(sanitized.endsWith("]"))
    }

    @Test
    fun `test parseFlashcardsJson handles standard array`() {
        val client = GeminiClient(fakeApiKeyProvider)
        val json = """
            [
              {"front": "Q1", "back": "A1"},
              {"front": "Q2", "back": "A2"}
            ]
        """.trimIndent()

        val cards = client.parseFlashcardsJson(json)
        assertEquals(2, cards.size)
        assertEquals("Q1", cards[0].first)
        assertEquals("A1", cards[0].second)
    }

    @Test
    fun `test parseFlashcardsJson handles question and answer keys`() {
        val client = GeminiClient(fakeApiKeyProvider)
        val json = """
            [
              {"question": "Q1", "answer": "A1"}
            ]
        """.trimIndent()

        val cards = client.parseFlashcardsJson(json)
        assertEquals(1, cards.size)
        assertEquals("Q1", cards[0].first)
        assertEquals("A1", cards[0].second)
    }

    @Test
    fun `test parseFlashcardsJson with markdown backticks and prefix`() {
        val client = GeminiClient(fakeApiKeyProvider)
        val text = """
            Here are your cards:
            ```json
            [
              {"front": "What is Cogito?", "back": "A micro-learning app."}
            ]
            ```
        """.trimIndent()

        val cards = client.parseFlashcardsJson(text)
        assertEquals(1, cards.size)
        assertEquals("What is Cogito?", cards[0].first)
    }
}
