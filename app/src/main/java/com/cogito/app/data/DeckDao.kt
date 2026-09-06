package com.cogito.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cogito.app.model.Deck
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query("SELECT * FROM decks ORDER BY createdAt DESC")
    fun getAllDecks(): Flow<List<Deck>>

    @Query("SELECT * FROM decks WHERE id = :id")
    suspend fun getDeckById(id: Long): Deck?

    @Query("SELECT * FROM decks WHERE id = :id")
    fun getDeckByIdFlow(id: Long): Flow<Deck?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeck(deck: Deck): Long

    @Update
    suspend fun updateDeck(deck: Deck)

    @Delete
    suspend fun deleteDeck(deck: Deck)

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun deleteDeckById(id: Long)

    @Query("UPDATE decks SET chaptersCovered = :chaptersCovered, coveragePercent = :coveragePercent, cardCount = :cardCount WHERE id = :id")
    suspend fun updateDeckProgress(id: Long, chaptersCovered: Int, coveragePercent: Float, cardCount: Int)

    @Query("UPDATE decks SET cardCount = :cardCount WHERE id = :id")
    suspend fun updateDeckCardCount(id: Long, cardCount: Int)
}
