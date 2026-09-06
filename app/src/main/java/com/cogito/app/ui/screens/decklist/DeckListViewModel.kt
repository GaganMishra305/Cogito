package com.cogito.app.ui.screens.decklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.data.AppStats
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.Deck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DeckUiItem(
    val deck: Deck,
    val dueCount: Int
)

data class DeckListUiState(
    val decks: List<DeckUiItem> = emptyList(),
    val stats: AppStats = AppStats(0, 0, 0),
    val isLoading: Boolean = true
)

class DeckListViewModel(
    private val repository: DeckRepository
) : ViewModel() {

    private val _isCreatingSample = MutableStateFlow(false)
    val isCreatingSample: StateFlow<Boolean> = _isCreatingSample.asStateFlow()

    val uiState: StateFlow<DeckListUiState> = combine(
        repository.getAllDecks(),
        repository.getAppStats()
    ) { decks, stats ->
        val deckItems = decks.map { deck ->
            DeckUiItem(
                deck = deck,
                dueCount = repository.getDueCardsForDeckSync(deck.id).size
            )
        }
        DeckListUiState(
            decks = deckItems,
            stats = stats,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeckListUiState()
    )

    fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            repository.deleteDeck(deckId)
        }
    }

    class Factory(private val repository: DeckRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeckListViewModel(repository) as T
        }
    }
}
