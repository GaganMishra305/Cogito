package com.cogito.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DeckRepositoryStreakTest {

    private val zoneId = ZoneId.of("UTC")

    @Test
    fun `test empty review history yields 0 streak`() {
        assertEquals(0, DeckRepository.calculateStreak(emptyList(), zoneId))
    }

    @Test
    fun `test consecutive days yield correct streak`() {
        val today = LocalDate.now(zoneId)
        val day0 = today.atStartOfDay(zoneId).toInstant().toEpochMilli() + 1000
        val day1 = today.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() + 2000
        val day2 = today.minusDays(2).atStartOfDay(zoneId).toInstant().toEpochMilli() + 3000

        val timestamps = listOf(day0, day1, day2)
        val streak = DeckRepository.calculateStreak(timestamps, zoneId)
        assertEquals(3, streak)
    }

    @Test
    fun `test yesterday review still maintains active streak if today not done yet`() {
        val today = LocalDate.now(zoneId)
        val day1 = today.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() + 2000
        val day2 = today.minusDays(2).atStartOfDay(zoneId).toInstant().toEpochMilli() + 3000

        val timestamps = listOf(day1, day2)
        val streak = DeckRepository.calculateStreak(timestamps, zoneId)
        assertEquals(2, streak)
    }

    @Test
    fun `test missed day resets streak`() {
        val today = LocalDate.now(zoneId)
        val day0 = today.atStartOfDay(zoneId).toInstant().toEpochMilli() + 1000
        val day2 = today.minusDays(2).atStartOfDay(zoneId).toInstant().toEpochMilli() + 3000
        val day3 = today.minusDays(3).atStartOfDay(zoneId).toInstant().toEpochMilli() + 4000

        val timestamps = listOf(day0, day2, day3)
        val streak = DeckRepository.calculateStreak(timestamps, zoneId)
        assertEquals(1, streak)
    }

    @Test
    fun `test multiple reviews on same day count as 1 streak day`() {
        val today = LocalDate.now(zoneId)
        val morning = today.atStartOfDay(zoneId).toInstant().toEpochMilli() + 3600000
        val evening = today.atStartOfDay(zoneId).toInstant().toEpochMilli() + 72000000
        val yesterday = today.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() + 3600000

        val timestamps = listOf(evening, morning, yesterday)
        val streak = DeckRepository.calculateStreak(timestamps, zoneId)
        assertEquals(2, streak)
    }
}
