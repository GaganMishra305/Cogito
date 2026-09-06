package com.cogito.app.api.gutenberg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GutenbergSearchServiceTest {

    private val sampleHtml = """
        <ul class="results">
        <li class="booklink">
          <a class="link" href="/ebooks/2680" accesskey="2">
            <span class="cell leftcell with-cover">
              <img class="cover-thumb" src="/cache/epub/2680/pg2680.cover.small.jpg" alt="" />
            </span>
            <span class="cell middlecell">
              <span class="title">Meditations &amp; Reflections</span>
              <span class="subtitle">Marcus Aurelius</span>
            </span>
            <span class="cell rightcell">
              <span class="extra">64257 downloads</span>
            </span>
          </a>
        </li>
        <li class="booklink">
          <a class="link" href="/ebooks/1497" accesskey="3">
            <span class="cell middlecell">
              <span class="title">The Republic</span>
              <span class="subtitle">Plato</span>
            </span>
            <span class="cell rightcell">
              <span class="extra">45100 downloads</span>
            </span>
          </a>
        </li>
        </ul>
    """.trimIndent()

    @Test
    fun testParseGutenbergHtml() {
        val service = GutenbergSearchService(gutendexService = null)
        val books = service.parseGutenbergHtml(sampleHtml)

        assertEquals(2, books.size)

        val book1 = books[0]
        assertEquals(2680, book1.id)
        assertEquals("Meditations & Reflections", book1.title)
        assertEquals("Marcus Aurelius", book1.getFormattedAuthor())
        assertEquals(64257, book1.downloadCount)
        assertTrue(book1.getPlainTextUrl().contains("2680"))

        val book2 = books[1]
        assertEquals(1497, book2.id)
        assertEquals("The Republic", book2.title)
        assertEquals("Plato", book2.getFormattedAuthor())
        assertEquals(45100, book2.downloadCount)
    }

    @Test
    fun testCleanHtmlEntities() {
        val service = GutenbergSearchService(gutendexService = null)
        assertEquals("Tom & Jerry", service.cleanHtmlEntities("Tom &amp; Jerry"))
        assertEquals("Dante's Inferno", service.cleanHtmlEntities("Dante&#39;s Inferno"))
        assertEquals("Quotes \"Test\"", service.cleanHtmlEntities("Quotes &quot;Test&quot;"))
        assertEquals("Clean Text", service.cleanHtmlEntities("<b>Clean Text</b>"))
    }
}
