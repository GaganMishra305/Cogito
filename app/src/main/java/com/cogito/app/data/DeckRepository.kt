package com.cogito.app.data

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

    suspend fun createTopicDeck(title: String, cardPairs: List<Pair<String, String>>): Long {
        val deck = Deck(
            title = title,
            cardCount = cardPairs.size,
            sourceType = SourceType.TOPIC,
            coveragePercent = 100f
        )
        val deckId = deckDao.insertDeck(deck)
        val cards = cardPairs.map { (front, back) ->
            Card(
                deckId = deckId,
                front = front,
                back = back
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
            coveragePercent = 0f
        )
        return deckDao.insertDeck(deck)
    }

    suspend fun appendChapterCards(
        deckId: Long,
        chaptersCovered: Int,
        totalChapters: Int,
        cardPairs: List<Pair<String, String>>
    ) {
        val cards = cardPairs.map { (front, back) ->
            Card(
                deckId = deckId,
                front = front,
                back = back
            )
        }
        cardDao.insertCards(cards)
        val totalCardsInDeck = cardDao.getCardCountForDeck(deckId)
        val coverage = if (totalChapters > 0) {
            (chaptersCovered.toFloat() / totalChapters.toFloat()) * 100f
        } else {
            100f
        }
        deckDao.updateDeckProgress(
            id = deckId,
            chaptersCovered = chaptersCovered,
            coveragePercent = coverage.coerceIn(0f, 100f),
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
        return updated
    }

    suspend fun addCard(deckId: Long, front: String, back: String): Long {
        val card = Card(
            deckId = deckId,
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
