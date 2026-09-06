package com.cogito.app.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.data.AppStats
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.Deck
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
    val stats: AppStats = AppStats(0, 0, 0),
    val decks: List<Deck> = emptyList(),
    val isLoading: Boolean = true
)

class StatsViewModel(
    private val repository: DeckRepository
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(
        repository.getAppStats(),
        repository.getAllDecks()
    ) { stats, decks ->
        StatsUiState(
            stats = stats,
            decks = decks,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState()
    )

    class Factory(private val repository: DeckRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(repository) as T
        }
    }
}
