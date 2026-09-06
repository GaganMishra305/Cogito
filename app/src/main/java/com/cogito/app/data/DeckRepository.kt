package com.cogito.app.data

import com.cogito.app.api.gemini.MicroCardData
import com.cogito.app.model.Card
import com.cogito.app.model.Deck
import com.cogito.app.model.ReviewQuality
import com.cogito.app.model.SourceType
import com.cogito.app.srs.Sm2Scheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class DeckItem(
    val deck: Deck,
    val dueCount: Int
)

data class AppStats(
    val totalDueToday: Int,
    val streakDays: Int,
    val totalCardsReviewed: Int
)

class DeckRepository(
    private val deckDao: DeckDao,
    private val cardDao: CardDao
) {
    fun getAllDecks(): Flow<List<Deck>> = deckDao.getAllDecks()

    fun getDeckByIdFlow(id: Long): Flow<Deck?> = deckDao.getDeckByIdFlow(id)

    suspend fun getDeckById(id: Long): Deck? = deckDao.getDeckById(id)

    fun getCardsForDeck(deckId: Long): Flow<List<Card>> = cardDao.getCardsForDeck(deckId)

    fun getDueCardsForDeck(deckId: Long): Flow<List<Card>> =
        cardDao.getDueCardsForDeck(deckId, System.currentTimeMillis())

    suspend fun getDueCardsForDeckSync(deckId: Long): List<Card> =
        cardDao.getDueCardsForDeckSync(deckId, System.currentTimeMillis())

    fun getDueCountForDeck(deckId: Long): Flow<Int> =
        cardDao.getDueCountForDeck(deckId, System.currentTimeMillis())

    suspend fun createTopicDeck(title: String, microCards: List<MicroCardData>): Long {
        val deck = Deck(
            title = title,
            cardCount = microCards.size,
            sourceType = SourceType.TOPIC,
            coveragePercent = 0f, // Starts at 0% - earned as user studies!
            chaptersCovered = 0
        )
        val deckId = deckDao.insertDeck(deck)
        val cards = microCards.map { item ->
            Card(
                deckId = deckId,
                insight = item.insight,
                chapterTitle = "Topic Overview",
                front = item.front,
                back = item.back,
                dueDate = System.currentTimeMillis()
            )
        }
        cardDao.insertCards(cards)
        return deckId
    }

    suspend fun createBookDeck(
        title: String,
        gutenbergBookId: Int?,
        totalChapters: Int,
        sourceType: SourceType = SourceType.GUTENBERG_BOOK
    ): Long {
        val deck = Deck(
            title = title,
            cardCount = 0,
            sourceType = sourceType,
            gutenbergBookId = gutenbergBookId,
            totalChapters = totalChapters,
            chaptersCovered = 0,
            coveragePercent = 0f // Brand new climb starts at 0% Basecamp!
        )
        return deckDao.insertDeck(deck)
    }

    suspend fun appendChapterCards(
        deckId: Long,
        chapterIndex: Int,
        totalChapters: Int,
        chapterTitle: String,
        cardData: List<MicroCardData>
    ) {
        val now = System.currentTimeMillis()
        // Stagger chapters across days: Chapter 1 is ready immediately (Day 0)
        // Chapter 2 unlocks Day 1, Chapter 3 Day 2, etc. (Can always study ahead)
        val dayOffset = (chapterIndex - 1).coerceAtLeast(0)
        val initialDueDate = now + (dayOffset * 24L * 60 * 60 * 1000L)

        val cards = cardData.map { item ->
            Card(
                deckId = deckId,
                insight = item.insight,
                chapterTitle = chapterTitle,
                front = item.front,
                back = item.back,
                dueDate = initialDueDate
            )
        }
        cardDao.insertCards(cards)
        val totalCardsInDeck = cardDao.getCardCountForDeck(deckId)

        // Peak progress remains at actual user mastery (0% initially, not artificial 100%)
        deckDao.updateDeckProgress(
            id = deckId,
            chaptersCovered = 0,
            coveragePercent = 0f,
            cardCount = totalCardsInDeck
        )
    }

    suspend fun reviewCard(card: Card, quality: ReviewQuality): Card {
        val now = System.currentTimeMillis()
        val result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = card.repetitions,
            currentIntervalDays = card.intervalDays,
            currentEaseFactor = card.easeFactor,
            quality = quality.score,
            currentTimeMillis = now
        )

        val updated = card.copy(
            repetitions = result.repetitions,
            intervalDays = result.intervalDays,
            easeFactor = result.easeFactor,
            dueDate = result.dueDate,
            lastReviewed = result.lastReviewed
        )
        cardDao.updateCard(updated)

        // Update mountain elevation progress based on user's real mastery!
        updateDeckClimbProgress(card.deckId)

        return updated
    }

    private suspend fun updateDeckClimbProgress(deckId: Long) {
        val deck = deckDao.getDeckById(deckId) ?: return
        val cards = cardDao.getCardsForDeckSync(deckId)
        if (cards.isEmpty()) return

        // Cards learned: user has successfully reviewed them (repetitions > 0 or lastReviewed != null)
        val learnedCards = cards.count { it.repetitions > 0 }
        val coverage = ((learnedCards.toFloat() / cards.size.toFloat()) * 100f).coerceIn(0f, 100f)

        val totalChapters = deck.totalChapters ?: 1
        val chaptersCovered = ((coverage / 100f) * totalChapters).roundToInt().coerceIn(0, totalChapters)

        deckDao.updateDeckProgress(
            id = deckId,
            chaptersCovered = chaptersCovered,
            coveragePercent = coverage,
            cardCount = cards.size
        )
    }

    suspend fun addCard(deckId: Long, front: String, back: String, insight: String = ""): Long {
        val card = Card(
            deckId = deckId,
            insight = insight,
            front = front,
            back = back
        )
        val id = cardDao.insertCard(card)
        val count = cardDao.getCardCountForDeck(deckId)
        deckDao.updateDeckCardCount(deckId, count)
        return id
    }

    suspend fun updateCard(card: Card) {
        cardDao.updateCard(card)
    }

    suspend fun deleteCard(card: Card) {
        cardDao.deleteCard(card)
        val count = cardDao.getCardCountForDeck(card.deckId)
        deckDao.updateDeckCardCount(card.deckId, count)
        updateDeckClimbProgress(card.deckId)
    }

    suspend fun deleteDeck(deckId: Long) {
        deckDao.deleteDeckById(deckId)
    }

    fun getTotalDueCount(): Flow<Int> = cardDao.getTotalDueCount(System.currentTimeMillis())

    fun getTotalReviewedCount(): Flow<Int> = cardDao.getTotalReviewedCount()

    fun getStreakDays(): Flow<Int> {
        return cardDao.getAllReviewTimestamps().map { timestamps ->
            calculateStreak(timestamps)
        }
    }

    fun getAppStats(): Flow<AppStats> {
        return combine(
            getTotalDueCount(),
            getStreakDays(),
            getTotalReviewedCount()
        ) { due, streak, reviewed ->
            AppStats(
                totalDueToday = due,
                streakDays = streak,
                totalCardsReviewed = reviewed
            )
        }
    }

    companion object {
        fun calculateStreak(timestamps: List<Long>, zoneId: ZoneId = ZoneId.systemDefault()): Int {
            if (timestamps.isEmpty()) return 0

            val reviewDates = timestamps
                .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
                .distinct()
                .sortedDescending()

            if (reviewDates.isEmpty()) return 0

            val today = LocalDate.now(zoneId)
            val yesterday = today.minusDays(1)

            val mostRecent = reviewDates.first()
            if (mostRecent != today && mostRecent != yesterday) {
                return 0
            }

            var streak = 0
            var expectedDate = mostRecent

            for (date in reviewDates) {
                if (date == expectedDate) {
                    streak++
                    expectedDate = expectedDate.minusDays(1)
                } else if (date.isBefore(expectedDate)) {
                    break
                }
            }

            return streak
        }
    }
}
