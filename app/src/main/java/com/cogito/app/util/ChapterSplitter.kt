package com.cogito.app.util

data class BookChapter(
    val chapterIndex: Int,
    val title: String,
    val content: String,
    val wordCount: Int
)

object ChapterSplitter {

    private val GUTENBERG_START_REGEX = Regex(
        """\*\*\*\s*START OF TH(E|IS) PROJECT GUTENBERG EBOOK[^\r\n]*\*\*\*""",
        RegexOption.IGNORE_CASE
    )

    private val GUTENBERG_END_REGEX = Regex(
        """\*\*\*\s*END OF TH(E|IS) PROJECT GUTENBERG EBOOK[^\r\n]*\*\*\*""",
        RegexOption.IGNORE_CASE
    )

    // Regex to match chapter headings strictly on a single line:
    // "CHAPTER I", "CHAPTER 1", "Chapter One", "BOOK I", "Book 1", "CANTO I"
    private val CHAPTER_HEADER_REGEX = Regex(
        """(?m)^[ \t]*(?:CHAPTER|Chapter|BOOK|Book|CANTO|Canto|ACT|Act)[ \t]+(?:THE[ \t]+)?([0-9IVXLCDMivxlcdm]+|[A-Za-z]+)[ \t\.\:\-]*[^\r\n]*$"""
    )

    private const val WORDS_PER_FALLBACK_CHUNK = 2500
    private const val MIN_CHAPTER_WORDS = 80

    /**
     * Strips Project Gutenberg header and footer metadata.
     */
    fun stripGutenbergHeaders(rawText: String): String {
        var text = rawText

        val startMatch = GUTENBERG_START_REGEX.find(text)
        if (startMatch != null) {
            text = text.substring(startMatch.range.last + 1)
        }

        val endMatch = GUTENBERG_END_REGEX.find(text)
        if (endMatch != null) {
            text = text.substring(0, endMatch.range.first)
        }

        return text.trim()
    }

    /**
     * Splits book text into chapters. First strips headers, then searches for
     * chapter markers. If chapter markers yield reasonable chapters, uses them.
     * Otherwise, falls back to word-count based chunking.
     */
    fun splitIntoChapters(rawBookText: String): List<BookChapter> {
        val cleanText = stripGutenbergHeaders(rawBookText)
        if (cleanText.isBlank()) return emptyList()

        val matches = CHAPTER_HEADER_REGEX.findAll(cleanText).toList()

        if (matches.size >= 2) {
            val chapters = mutableListOf<BookChapter>()
            var chapterNum = 1

            for (i in matches.indices) {
                val currentMatch = matches[i]
                val headerTitle = currentMatch.value.lineSequence().first().trim()
                val startIndex = currentMatch.range.first
                val endIndex = if (i < matches.size - 1) matches[i + 1].range.first else cleanText.length

                val chapterBody = cleanText.substring(startIndex, endIndex).trim()
                val wordCount = countWords(chapterBody)

                val cleanTitle = cleanChapterTitle(headerTitle)

                if (wordCount >= MIN_CHAPTER_WORDS || i == matches.size - 1) {
                    chapters.add(
                        BookChapter(
                            chapterIndex = chapterNum++,
                            title = cleanTitle,
                            content = chapterBody,
                            wordCount = wordCount
                        )
                    )
                }
            }

            if (chapters.isNotEmpty()) {
                return chapters
            }
        }

        // Fallback: chunk by word count
        return chunkByWordCount(cleanText)
    }

    fun cleanChapterTitle(raw: String): String {
        var title = raw.trim()
        if (title.isBlank()) return "Micro-Lesson"

        // Remove citations, footnote numbers like (4), [1], Gr. to M'h, C.
        title = title.replace(Regex("""\(\d+\)"""), "")
        title = title.replace(Regex("""\[\d+\]"""), "")
        title = title.replace(Regex("""(?i)\b(?:GR\.|LAT\.|ED\.|NOTE)[^\n\r]*"""), "")
        title = title.replace("\"", "").replace("'", "")
        title = title.replace(Regex("""\s+"""), " ").trim()

        // Match main heading pattern: BOOK II, CHAPTER 1, etc.
        val match = Regex(
            """^(?:BOOK|CHAPTER|CANTO|ACT|PART|SECTION)\s+([0-9IVXLCDMivxlcdm]+|[A-Za-z]+)(?:[\s\.\:\-]+(.*))?${'$'}""",
            RegexOption.IGNORE_CASE
        ).find(title)

        if (match != null) {
            val rawType = title.takeWhile { it.isLetter() }
            val word = rawType.lowercase().replaceFirstChar { it.uppercase() }
            val num = match.groupValues[1].uppercase()
            val rest = match.groupValues[2].trim().trim('.', ':', '-', ' ')

            return if (rest.isNotBlank() && rest.length > 2 && !rest.startsWith("BOTH TO", ignoreCase = true)) {
                val cleanRest = rest.take(28).trim().lowercase().split(" ").joinToString(" ") { part ->
                    part.replaceFirstChar { it.uppercase() }
                }
                "$word $num • $cleanRest"
            } else {
                "$word $num"
            }
        }

        return title.take(30).trim()
    }

    private fun chunkByWordCount(text: String): List<BookChapter> {
        val words = text.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()

        val chapters = mutableListOf<BookChapter>()
        var chunkIndex = 1
        var startIndex = 0

        while (startIndex < words.size) {
            val endIndex = (startIndex + WORDS_PER_FALLBACK_CHUNK).coerceAtMost(words.size)
            val chunkWords = words.subList(startIndex, endIndex)
            val content = chunkWords.joinToString(" ")
            chapters.add(
                BookChapter(
                    chapterIndex = chunkIndex,
                    title = "Part $chunkIndex",
                    content = content,
                    wordCount = chunkWords.size
                )
            )
            chunkIndex++
            startIndex = endIndex
        }

        return chapters
    }

    fun countWords(text: String): Int {
        return text.split(Regex("""\s+""")).count { it.isNotBlank() }
    }
}
