package com.cogito.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterSplitterTest {

    @Test
    fun `test strip Gutenberg header and footer`() {
        val raw = """
            The Project Gutenberg eBook of Pride and Prejudice
            *** START OF THE PROJECT GUTENBERG EBOOK PRIDE AND PREJUDICE ***
            Chapter 1
            It is a truth universally acknowledged...
            *** END OF THE PROJECT GUTENBERG EBOOK PRIDE AND PREJUDICE ***
            Legal disclaimer here.
        """.trimIndent()

        val stripped = ChapterSplitter.stripGutenbergHeaders(raw)
        assertTrue(stripped.startsWith("Chapter 1"))
        assertTrue(stripped.endsWith("It is a truth universally acknowledged..."))
    }

    @Test
    fun `test chapter regex splitting`() {
        val content = """
            *** START OF THE PROJECT GUTENBERG EBOOK TEST ***
            CHAPTER I.
            This is the first chapter content. It has many interesting thoughts and words.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.

            CHAPTER II.
            This is the second chapter content. Mr Darcy arrived in town with Mr Bingley.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.
            Repeating some text to meet word threshold easily. Repeating some text to meet word threshold easily.

            *** END OF THE PROJECT GUTENBERG EBOOK TEST ***
        """.trimIndent()

        val chapters = ChapterSplitter.splitIntoChapters(content)
        assertEquals(2, chapters.size)
        assertEquals("Chapter I", chapters[0].title)
        assertEquals("Chapter II", chapters[1].title)
        assertEquals(1, chapters[0].chapterIndex)
        assertEquals(2, chapters[1].chapterIndex)
    }

    @Test
    fun `test clean chapter title removes editorial noise and quotes`() {
        val messyTitle = "BOOK II \"BOTH TO FREQUENT\" (4). GR. TO M'H, C."
        val cleaned = ChapterSplitter.cleanChapterTitle(messyTitle)
        assertEquals("Book II", cleaned)

        val standardTitle = "CHAPTER I."
        assertEquals("Chapter I", ChapterSplitter.cleanChapterTitle(standardTitle))

        val titleWithSubtitle = "Chapter 1: The Journey Begins"
        assertEquals("Chapter 1 • The Journey Begins", ChapterSplitter.cleanChapterTitle(titleWithSubtitle))
    }

    @Test
    fun `test fallback chunking when no chapter markers present`() {
        val longText = (1..6000).joinToString(" ") { "word$it" }
        val chapters = ChapterSplitter.splitIntoChapters(longText)

        // 6000 words / 2500 = 3 chunks (2500, 2500, 1000)
        assertEquals(3, chapters.size)
        assertEquals("Part 1", chapters[0].title)
        assertEquals(2500, chapters[0].wordCount)
        assertEquals("Part 2", chapters[1].title)
        assertEquals(2500, chapters[1].wordCount)
        assertEquals("Part 3", chapters[2].title)
        assertEquals(1000, chapters[2].wordCount)
    }
}
