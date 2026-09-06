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
        override fun getSelectedModel(): String = "gemini-3.6-flash"
        override fun setSelectedModel(model: String) {}
    }

    @Test
    fun `test sanitizeJsonText strips markdown code fences`() {
        val fenced = """
            ```json
            [
              {"insight": "Lesson here", "front": "What is Rome?", "back": "Capital of Italy"}
            ]
            ```
        """.trimIndent()

        val sanitized = GeminiClient.sanitizeJsonText(fenced)
        assertTrue(sanitized.startsWith("["))
        assertTrue(sanitized.endsWith("]"))
    }

    @Test
    fun `test parseFlashcardsJson handles micro-learning array with insight`() {
        val client = GeminiClient(fakeApiKeyProvider)
        val json = """
            [
              {
                "insight": "Marcus Aurelius reminds himself that life is fleeting.",
                "front": "Why does Marcus view fame as trivial?",
                "back": "Because both the praiser and the praised will soon be dead and forgotten."
              }
            ]
        """.trimIndent()

        val cards = client.parseFlashcardsJson(json)
        assertEquals(1, cards.size)
        assertEquals("Marcus Aurelius reminds himself that life is fleeting.", cards[0].insight)
        assertEquals("Why does Marcus view fame as trivial?", cards[0].front)
        assertEquals("Because both the praiser and the praised will soon be dead and forgotten.", cards[0].back)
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
        assertEquals("Q1", cards[0].front)
        assertEquals("A1", cards[0].back)
        assertEquals("", cards[0].insight)
    }

    @Test
    fun `test parseFlashcardsJson with markdown backticks and prefix`() {
        val client = GeminiClient(fakeApiKeyProvider)
        val text = """
            Here are your cards:
            ```json
            [
              {
                "insight": "Active recall accelerates retention.",
                "front": "What is Cogito?",
                "back": "A micro-learning app that replaces doom scrolling."
              }
            ]
            ```
        """.trimIndent()

        val cards = client.parseFlashcardsJson(text)
        assertEquals(1, cards.size)
        assertEquals("Active recall accelerates retention.", cards[0].insight)
        assertEquals("What is Cogito?", cards[0].front)
    }
}
