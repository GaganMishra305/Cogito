package com.cogito.app.ui.screens.decklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.data.AppStats
import com.cogito.app.data.DeckRepository
import com.cogito.app.model.Deck
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    val daysSinceReview: Int,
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

            // Only consider decks where the user has actually reviewed cards in the past
            val reviewedCards = cards.filter { it.lastReviewed != null }
            if (reviewedCards.isEmpty()) continue

            val lastReviewed = reviewedCards.mapNotNull { it.lastReviewed }.maxOrNull() ?: continue
            val daysSince = TimeUnit.MILLISECONDS.toDays(now - lastReviewed).toInt()

            // User does not need to revisit peaks right away: minimum 3 days must have elapsed!
            if (daysSince < 3) continue

            val dueCount = cards.count { it.dueDate <= now }

            val reason = when {
                daysSince >= 7 ->
                    "Summit reached $daysSince days ago — prevent neural fading with a quick refresh"
                deck.coveragePercent >= 50f ->
                    "$daysSince days since last climb — reinforce key mental models"
                dueCount > 0 ->
                    "$dueCount cards due from previous climb $daysSince days ago"
                else ->
                    "Last studied $daysSince days ago — ready for spaced maintenance"
            }

            candidates.add(
                PeakToRevisit(
                    deck = deck,
                    reason = reason,
                    daysSinceReview = daysSince,
                    dueCount = dueCount
                )
            )
        }

        return candidates.sortedWith(
            compareByDescending<PeakToRevisit> { it.daysSinceReview }
                .thenByDescending { it.deck.coveragePercent }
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
