package com.cogito.app.ui.screens.decklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.data.AppStats
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.Card
import com.cogito.app.model.Deck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class DeckUiItem(
    val deck: Deck,
    val dueCount: Int
)

data class PeakToRevisit(
    val deck: Deck,
    val reason: String,
    val daysSinceReview: Int?,
    val dueCount: Int
)

data class DeckListUiState(
    val decks: List<DeckUiItem> = emptyList(),
    val peaksToRevisit: List<PeakToRevisit> = emptyList(),
    val stats: AppStats = AppStats(0, 0, 0),
    val isLoading: Boolean = true
)

class DeckListViewModel(
    private val repository: DeckRepository
) : ViewModel() {

    val uiState: StateFlow<DeckListUiState> = combine(
        repository.getAllDecks(),
        repository.getAppStats()
    ) { decks, stats ->
        val deckItems = decks.map { deck ->
            val dueCount = repository.getDueCardsForDeckSync(deck.id).size
            DeckUiItem(deck = deck, dueCount = dueCount)
        }

        val peaks = computePeaksToRevisit(decks)

        DeckListUiState(
            decks = deckItems,
            peaksToRevisit = peaks,
            stats = stats,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeckListUiState()
    )

    private suspend fun computePeaksToRevisit(decks: List<Deck>): List<PeakToRevisit> {
        val now = System.currentTimeMillis()
        val candidates = mutableListOf<PeakToRevisit>()

        for (deck in decks) {
            val cards = repository.getCardsForDeck(deck.id).firstOrNull() ?: emptyList()
            if (cards.isEmpty()) continue

            val dueCount = cards.count { it.dueDate <= now }
            val lastReviewed = cards.mapNotNull { it.lastReviewed }.maxOrNull()

            val daysSince = if (lastReviewed != null) {
                TimeUnit.MILLISECONDS.toDays(now - lastReviewed).toInt()
            } else {
                null
            }

            val reason = when {
                dueCount > 0 -> "$dueCount cards due for spaced review"
                deck.coveragePercent >= 90f && daysSince != null && daysSince >= 3 ->
                    "Summit reached $daysSince days ago — reinforce timeless insights"
                deck.coveragePercent >= 50f && daysSince != null && daysSince >= 2 ->
                    "$daysSince days since last climb — continue upward ascent"
                daysSince != null && daysSince >= 5 ->
                    "Last reviewed $daysSince days ago — prevent neural fading"
                deck.cardCount >= 5 && daysSince == null ->
                    "Fresh peak ready for first review ascent"
                else -> null
            }

            if (reason != null) {
                candidates.add(
                    PeakToRevisit(
                        deck = deck,
                        reason = reason,
                        daysSinceReview = daysSince,
                        dueCount = dueCount
                    )
                )
            }
        }

        // Return up to 3 most relevant peaks to revisit
        return candidates.sortedWith(
            compareByDescending<PeakToRevisit> { it.dueCount > 0 }
                .thenByDescending { it.deck.coveragePercent }
                .thenByDescending { it.daysSinceReview ?: 0 }
        ).take(3)
    }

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
