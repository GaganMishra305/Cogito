package com.cogito.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cogito.app.model.Card
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY id ASC")
    fun getCardsForDeck(deckId: Long): Flow<List<Card>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId ORDER BY id ASC")
    suspend fun getCardsForDeckSync(deckId: Long): List<Card>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND dueDate <= :currentTime ORDER BY dueDate ASC, id ASC")
    fun getDueCardsForDeck(deckId: Long, currentTime: Long): Flow<List<Card>>

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND dueDate <= :currentTime ORDER BY dueDate ASC, id ASC")
    suspend fun getDueCardsForDeckSync(deckId: Long, currentTime: Long): List<Card>

    @Query("SELECT COUNT(*) FROM cards WHERE deckId = :deckId AND dueDate <= :currentTime")
    fun getDueCountForDeck(deckId: Long, currentTime: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM cards WHERE deckId = :deckId AND dueDate <= :currentTime")
    suspend fun getDueCountForDeckSync(deckId: Long, currentTime: Long): Int

    @Query("SELECT COUNT(*) FROM cards WHERE dueDate <= :currentTime")
    fun getTotalDueCount(currentTime: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM cards WHERE lastReviewed IS NOT NULL")
    fun getTotalReviewedCount(): Flow<Int>

    @Query("SELECT lastReviewed FROM cards WHERE lastReviewed IS NOT NULL ORDER BY lastReviewed DESC")
    fun getAllReviewTimestamps(): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM cards WHERE deckId = :deckId")
    suspend fun getCardCountForDeck(deckId: Long): Int

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getCardById(id: Long): Card?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<Card>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: Card): Long

    @Update
    suspend fun updateCard(card: Card)

    @Delete
    suspend fun deleteCard(card: Card)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCardById(id: Long)
}
