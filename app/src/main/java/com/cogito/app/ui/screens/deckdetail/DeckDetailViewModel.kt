package com.cogito.app.ui.screens.deckdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.Card
import com.cogito.app.model.Deck
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DeckDetailUiState(
    val deck: Deck? = null,
    val cards: List<Card> = emptyList(),
    val dueCount: Int = 0,
    val isLoading: Boolean = true
)

class DeckDetailViewModel(
    private val deckId: Long,
    private val repository: DeckRepository
) : ViewModel() {

    val uiState: StateFlow<DeckDetailUiState> = combine(
        repository.getDeckByIdFlow(deckId),
        repository.getCardsForDeck(deckId),
        repository.getDueCountForDeck(deckId)
    ) { deck, cards, dueCount ->
        DeckDetailUiState(
            deck = deck,
            cards = cards,
            dueCount = dueCount,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeckDetailUiState()
    )

    fun addCard(front: String, back: String, insight: String = "") {
        viewModelScope.launch {
            repository.addCard(deckId, front.trim(), back.trim(), insight.trim())
        }
    }

    fun updateCard(card: Card, newFront: String, newBack: String, newInsight: String = card.insight) {
        viewModelScope.launch {
            repository.updateCard(
                card.copy(
                    front = newFront.trim(),
                    back = newBack.trim(),
                    insight = newInsight.trim()
                )
            )
        }
    }

    fun deleteCard(card: Card) {
        viewModelScope.launch {
            repository.deleteCard(card)
        }
    }

    fun deleteDeck(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteDeck(deckId)
            onDeleted()
        }
    }

    class Factory(
        private val deckId: Long,
        private val repository: DeckRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeckDetailViewModel(deckId, repository) as T
        }
    }
}
