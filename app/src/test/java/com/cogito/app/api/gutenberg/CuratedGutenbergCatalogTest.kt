package com.cogito.app.api.gutenberg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedGutenbergCatalogTest {

    @Test
    fun testCatalogHasCoreClassics() {
        val books = CuratedGutenbergCatalog.curatedBooks
        assertTrue("Catalog should have at least 15 foundational books", books.size >= 15)

        val meditations = books.find { it.id == 2680 }
        assertNotNull("Meditations must be in curated catalog", meditations)
        assertEquals("Meditations", meditations?.title)
        assertEquals("Marcus Aurelius", meditations?.author)

        val republic = books.find { it.id == 1497 }
        assertNotNull("The Republic must be in curated catalog", republic)
        assertEquals("Plato", republic?.author)

        val frankenstein = books.find { it.id == 84 }
        assertNotNull("Frankenstein must be in curated catalog", frankenstein)
    }

    @Test
    fun testSearchCuratedFindsKeywords() {
        val stoicResults = CuratedGutenbergCatalog.search("stoic")
        assertTrue("Searching stoic should return books", stoicResults.isNotEmpty())
        assertTrue("Should include Meditations or Epictetus", stoicResults.any { it.title.contains("Meditations") || it.title.contains("Epictetus") })

        val platoResults = CuratedGutenbergCatalog.search("Plato")
        assertEquals(1, platoResults.size)
        assertEquals("The Republic", platoResults.first().title)

        val austenResults = CuratedGutenbergCatalog.search("austen")
        assertEquals(1, austenResults.size)
        assertEquals("Pride and Prejudice", austenResults.first().title)
    }

    @Test
    fun testCuratedBookItemGeneratesValidTextUrl() {
        val meditations = CuratedGutenbergCatalog.curatedBooks.first { it.id == 2680 }
        val item = meditations.toGutenbergBookItem()

        assertEquals(2680, item.id)
        assertEquals("Marcus Aurelius", item.getFormattedAuthor())
        val textUrl = item.getPlainTextUrl()
        assertTrue("Text URL should point to pg2680.txt or ebooks/2680", textUrl.contains("2680"))
    }
}
