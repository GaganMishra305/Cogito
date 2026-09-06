package com.cogito.app.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "decks")
data class Deck(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val cardCount: Int = 0,
    val sourceType: SourceType = SourceType.TOPIC,
    val gutenbergBookId: Int? = null,
    val totalChapters: Int? = null,
    val chaptersCovered: Int = 0,
    val coveragePercent: Float = 0f
)
