package com.cogito.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterSplitterBooksTest {

    @Test
    fun `test Marcus Aurelius Meditations style book markers`() {
        val sampleBook = """
            *** START OF THE PROJECT GUTENBERG EBOOK MEDITATIONS ***
            BOOK I
            1. From my grandfather Verus I learned good morals and the government of my temper.
            2. From the reputation and remembrance of my father, modesty and a manliness of character.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.

            BOOK II
            1. When you wake up in the morning, tell yourself: The people I deal with today will be meddling, ungrateful, arrogant, dishonest, jealous, and surly.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.

            *** END OF THE PROJECT GUTENBERG EBOOK MEDITATIONS ***
        """.trimIndent()

        val chapters = ChapterSplitter.splitIntoChapters(sampleBook)
        assertTrue(chapters.size >= 2)
    }

    @Test
    fun `test Arabic number chapters`() {
        val sample = """
            Chapter 1
            The early days of the republic.
            ${(1..100).joinToString(" ") { "text$it" }}

            Chapter 2
            The consolidation of power.
            ${(1..100).joinToString(" ") { "text$it" }}

            Chapter 3
            The imperial era begins.
            ${(1..100).joinToString(" ") { "text$it" }}
        """.trimIndent()

        val chapters = ChapterSplitter.splitIntoChapters(sample)
        assertEquals(3, chapters.size)
        assertEquals("Chapter 1", chapters[0].title)
        assertEquals("Chapter 2", chapters[1].title)
        assertEquals("Chapter 3", chapters[2].title)
    }
}
