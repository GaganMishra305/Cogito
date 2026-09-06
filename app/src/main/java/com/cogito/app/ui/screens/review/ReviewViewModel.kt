package com.cogito.app.ui.screens.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.Card
import com.cogito.app.model.Deck
import com.cogito.app.model.ReviewQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewUiState(
    val deck: Deck? = null,
    val queue: List<Card> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val reviewedCountThisSession: Int = 0,
    val isCompleted: Boolean = false,
    val isStudyAheadMode: Boolean = false,
    val isLoading: Boolean = true
)

class ReviewViewModel(
    private val deckId: Long,
    private val repository: DeckRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        loadDeckAndQueue()
    }

    private fun loadDeckAndQueue() {
        viewModelScope.launch {
            val deck = repository.getDeckById(deckId)
            val dueCards = repository.getDueCardsForDeckSync(deckId)

            _uiState.update {
                it.copy(
                    deck = deck,
                    queue = dueCards,
                    currentIndex = 0,
                    isFlipped = false,
                    isCompleted = dueCards.isEmpty(),
                    isStudyAheadMode = false,
                    isLoading = false
                )
            }
        }
    }

    fun flipCard() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun rateRecall(quality: ReviewQuality) {
        val state = _uiState.value
        val currentCard = state.queue.getOrNull(state.currentIndex) ?: return

        viewModelScope.launch {
            // Apply SM-2 update
            repository.reviewCard(currentCard, quality)

            val nextIndex = state.currentIndex + 1
            val isNowCompleted = nextIndex >= state.queue.size

            _uiState.update {
                it.copy(
                    currentIndex = nextIndex,
                    isFlipped = false,
                    reviewedCountThisSession = it.reviewedCountThisSession + 1,
                    isCompleted = isNowCompleted
                )
            }
        }
    }

    fun enableStudyAhead() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val allCards = repository.getCardsForDeck(deckId).firstOrNull() ?: emptyList()
            _uiState.update {
                it.copy(
                    queue = allCards,
                    currentIndex = 0,
                    isFlipped = false,
                    isCompleted = allCards.isEmpty(),
                    isStudyAheadMode = true,
                    isLoading = false
                )
            }
        }
    }

    class Factory(
        private val deckId: Long,
        private val repository: DeckRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReviewViewModel(deckId, repository) as T
        }
    }
}
