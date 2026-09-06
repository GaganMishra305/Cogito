package com.cogito.app.ui.screens.generate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.api.gemini.GeminiClient
import com.cogito.app.api.gemini.GeminiResult
import com.cogito.app.api.gemini.MicroCardData
import com.cogito.app.api.gutenberg.CuratedGutenbergCatalog
import com.cogito.app.api.gutenberg.GutenbergAuthor
import com.cogito.app.api.gutenberg.GutenbergBookDownloader
import com.cogito.app.api.gutenberg.GutenbergBookItem
import com.cogito.app.api.gutenberg.GutenbergSearchService
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.SourceType
import com.cogito.app.util.BookChapter
import com.cogito.app.util.ChapterSplitter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookRecommendation(
    val title: String,
    val author: String,
    val category: String,
    val description: String,
    val searchKeyword: String,
    val gutenbergId: Int? = null
) {
    fun toGutenbergBookItem(): GutenbergBookItem? {
        val id = gutenbergId ?: return null
        return GutenbergBookItem(
            id = id,
            title = title,
            authors = listOf(GutenbergAuthor(name = author)),
            languages = listOf("en"),
            downloadCount = 50000,
            formats = mapOf(
                "text/plain; charset=utf-8" to "https://www.gutenberg.org/cache/epub/$id/pg$id.txt",
                "text/plain" to "https://www.gutenberg.org/ebooks/$id.txt.utf-8",
                "image/jpeg" to "https://www.gutenberg.org/cache/epub/$id/pg$id.cover.medium.jpg"
            )
        )
    }
}

sealed class GenerationStep {
    data object Idle : GenerationStep()
    data class SearchingBooks(val query: String) : GenerationStep()
    data class FetchingBook(val title: String) : GenerationStep()
    data class BookFetched(val title: String, val wordCount: Int, val totalChapters: Int) : GenerationStep()
    data class SplittingChapters(val title: String) : GenerationStep()
    data class GeneratingChapters(
        val title: String,
        val currentChapter: Int,
        val totalChapters: Int,
        val chapterTitle: String,
        val totalCardsCreated: Int,
        val wordCount: Int
    ) : GenerationStep()
    data class GeneratingTopic(val topic: String) : GenerationStep()
    data class Success(val deckId: Long, val cardCount: Int, val title: String) : GenerationStep()
    data class Error(val message: String, val canRetry: Boolean = false, val partialDeckId: Long? = null) : GenerationStep()
}

data class GenerateDeckUiState(
    val selectedTab: Int = 0,
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val searchResults: List<GutenbergBookItem> = emptyList(),
    val selectedBook: GutenbergBookItem? = null,
    val bookChapters: List<BookChapter> = emptyList(),
    val recommendations: List<BookRecommendation> = defaultRecommendations,
    val topicInput: String = "",
    val topicCardCount: Int = 15,
    val customTitleInput: String = "",
    val customTextInput: String = "",
    val step: GenerationStep = GenerationStep.Idle
) {
    companion object {
        val defaultRecommendations: List<BookRecommendation> = CuratedGutenbergCatalog.curatedBooks.map {
            BookRecommendation(
                title = it.title,
                author = it.author,
                category = it.category,
                description = it.description,
                searchKeyword = "${it.title} ${it.author}",
                gutenbergId = it.id
            )
        }
    }
}

class GenerateDeckViewModel(
    private val repository: DeckRepository,
    private val geminiClient: GeminiClient,
    private val gutenbergSearchService: GutenbergSearchService,
    private val bookDownloader: GutenbergBookDownloader
) : ViewModel() {

    private val _uiState = MutableStateFlow(GenerateDeckUiState())
    val uiState: StateFlow<GenerateDeckUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun searchBooks(queryToUse: String? = null) {
        val query = (queryToUse ?: _uiState.value.searchQuery).trim()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), searchError = null, isSearching = false) }
            return
        }

        if (queryToUse != null) {
            _uiState.update { it.copy(searchQuery = queryToUse) }
        }

        // Instant matching from curated catalog (0ms latency, 100% offline resilient)
        val instantMatches = CuratedGutenbergCatalog.search(query)
        _uiState.update {
            it.copy(
                isSearching = true,
                searchError = null,
                searchResults = instantMatches
            )
        }

        viewModelScope.launch {
            try {
                val result = gutenbergSearchService.search(query)
                if (result.isSuccess) {
                    val books = result.getOrThrow()
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchResults = books,
                            searchError = if (books.isEmpty()) "No books found for \"$query\"." else null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            searchError = if (it.searchResults.isEmpty()) {
                                "Project Gutenberg lookup timed out. You can climb any curated classic below or retry."
                            } else null
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchError = if (it.searchResults.isEmpty()) {
                            e.localizedMessage ?: "Network error during search."
                        } else null
                    )
                }
            }
        }
    }

    fun clearSearch() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                searchError = null,
                isSearching = false
            )
        }
    }

    fun selectBook(book: GutenbergBookItem) {
        _uiState.update { it.copy(selectedBook = book) }
    }

    fun startCuratedBook(book: GutenbergBookItem) {
        selectBook(book)
        startBookGeneration(book)
    }

    fun startBookGeneration(book: GutenbergBookItem, cardsPerChapter: Int = 6) {
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val textUrl = book.getPlainTextUrl()
            if (textUrl.isBlank()) {
                _uiState.update {
                    it.copy(step = GenerationStep.Error("Plain text format not available for this book."))
                }
                return@launch
            }

            // Step 1: Download book text with fallback mirrors
            _uiState.update { it.copy(step = GenerationStep.FetchingBook(book.title)) }
            val downloadResult = bookDownloader.downloadBookText(textUrl, book.id)
            if (downloadResult.isFailure) {
                _uiState.update {
                    it.copy(step = GenerationStep.Error("Failed to download book text: ${downloadResult.exceptionOrNull()?.message}"))
                }
                return@launch
            }

            val rawText = downloadResult.getOrThrow()
            val totalWords = ChapterSplitter.countWords(rawText)

            // Step 2: Split chapters
            _uiState.update { it.copy(step = GenerationStep.SplittingChapters(book.title)) }
            val chapters = ChapterSplitter.splitIntoChapters(rawText)
            if (chapters.isEmpty()) {
                _uiState.update {
                    it.copy(step = GenerationStep.Error("Could not detect any chapters or readable text in this book."))
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    bookChapters = chapters,
                    step = GenerationStep.BookFetched(book.title, totalWords, chapters.size)
                )
            }
            delay(400)

            // Step 3: Create Deck in Room (Coverage starts at 0% Basecamp!)
            val deckId = repository.createBookDeck(
                title = book.title,
                gutenbergBookId = book.id,
                totalChapters = chapters.size,
                sourceType = SourceType.GUTENBERG_BOOK
            )

            // Step 4: Generate chapter by chapter with Gemini
            var totalCards = 0
            for ((idx, chapter) in chapters.withIndex()) {
                val chapterIndex = idx + 1
                _uiState.update {
                    it.copy(
                        step = GenerationStep.GeneratingChapters(
                            title = book.title,
                            currentChapter = chapterIndex,
                            totalChapters = chapters.size,
                            chapterTitle = chapter.title,
                            totalCardsCreated = totalCards,
                            wordCount = totalWords
                        )
                    )
                }

                val geminiResult = geminiClient.generateFlashcardsForChapter(
                    bookTitle = book.title,
                    chapterTitle = chapter.title,
                    chapterText = chapter.content,
                    cardCount = cardsPerChapter
                )

                when (geminiResult) {
                    is GeminiResult.Success -> {
                        val cards = geminiResult.data
                        repository.appendChapterCards(
                            deckId = deckId,
                            chapterIndex = chapterIndex,
                            totalChapters = chapters.size,
                            chapterTitle = chapter.title,
                            cardData = cards
                        )
                        totalCards += cards.size
                        delay(500)
                    }
                    is GeminiResult.Error -> {
                        _uiState.update {
                            it.copy(
                                step = GenerationStep.Error(
                                    message = "Stopped at chapter $chapterIndex: ${geminiResult.message}",
                                    canRetry = true,
                                    partialDeckId = deckId
                                )
                            )
                        }
                        return@launch
                    }
                }
            }

            _uiState.update {
                it.copy(step = GenerationStep.Success(deckId, totalCards, book.title))
            }
        }
    }

    // --- Mode B: Topic Mode ---
    fun updateTopicInput(topic: String) {
        _uiState.update { it.copy(topicInput = topic) }
    }

    fun updateTopicCardCount(count: Int) {
        _uiState.update { it.copy(topicCardCount = count) }
    }

    fun generateTopicDeck() {
        val topic = _uiState.value.topicInput.trim()
        val count = _uiState.value.topicCardCount
        if (topic.isBlank()) return

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _uiState.update { it.copy(step = GenerationStep.GeneratingTopic(topic)) }

            val result = geminiClient.generateFlashcardsForTopic(topic, count)
            when (result) {
                is GeminiResult.Success -> {
                    val cards = result.data
                    val deckId = repository.createTopicDeck(topic, cards)
                    _uiState.update {
                        it.copy(step = GenerationStep.Success(deckId, cards.size, topic))
                    }
                }
                is GeminiResult.Error -> {
                    _uiState.update {
                        it.copy(step = GenerationStep.Error(result.message, canRetry = true))
                    }
                }
            }
        }
    }

    // --- Mode C: Upload / Custom Text ---
    fun updateCustomTitle(title: String) {
        _uiState.update { it.copy(customTitleInput = title) }
    }

    fun updateCustomText(text: String) {
        _uiState.update { it.copy(customTextInput = text) }
    }

    fun generateCustomTextDeck() {
        val title = _uiState.value.customTitleInput.trim().ifEmpty { "Uploaded Notes" }
        val rawText = _uiState.value.customTextInput.trim()
        if (rawText.isBlank()) return

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _uiState.update { it.copy(step = GenerationStep.SplittingChapters(title)) }
            val chapters = ChapterSplitter.splitIntoChapters(rawText)
            if (chapters.isEmpty()) {
                _uiState.update { it.copy(step = GenerationStep.Error("No text found to generate flashcards from.")) }
                return@launch
            }
            val totalWords = ChapterSplitter.countWords(rawText)

            val deckId = repository.createBookDeck(
                title = title,
                gutenbergBookId = null,
                totalChapters = chapters.size,
                sourceType = SourceType.UPLOADED_TEXT
            )

            var totalCards = 0
            for ((idx, chapter) in chapters.withIndex()) {
                val chapterIndex = idx + 1
                _uiState.update {
                    it.copy(
                        step = GenerationStep.GeneratingChapters(
                            title = title,
                            currentChapter = chapterIndex,
                            totalChapters = chapters.size,
                            chapterTitle = chapter.title,
                            totalCardsCreated = totalCards,
                            wordCount = totalWords
                        )
                    )
                }

                val geminiResult = geminiClient.generateFlashcardsForChapter(
                    bookTitle = title,
                    chapterTitle = chapter.title,
                    chapterText = chapter.content,
                    cardCount = 5
                )

                when (geminiResult) {
                    is GeminiResult.Success -> {
                        val cards = geminiResult.data
                        repository.appendChapterCards(
                            deckId = deckId,
                            chapterIndex = chapterIndex,
                            totalChapters = chapters.size,
                            chapterTitle = chapter.title,
                            cardData = cards
                        )
                        totalCards += cards.size
                        delay(500)
                    }
                    is GeminiResult.Error -> {
                        _uiState.update {
                            it.copy(
                                step = GenerationStep.Error(
                                    message = "Stopped at part $chapterIndex: ${geminiResult.message}",
                                    canRetry = true,
                                    partialDeckId = deckId
                                )
                            )
                        }
                        return@launch
                    }
                }
            }

            _uiState.update {
                it.copy(step = GenerationStep.Success(deckId, totalCards, title))
            }
        }
    }

    fun resetStep() {
        _uiState.update { it.copy(step = GenerationStep.Idle) }
    }

    class Factory(
        private val repository: DeckRepository,
        private val geminiClient: GeminiClient,
        private val gutenbergSearchService: GutenbergSearchService,
        private val bookDownloader: GutenbergBookDownloader
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GenerateDeckViewModel(repository, geminiClient, gutenbergSearchService, bookDownloader) as T
        }
    }
}
