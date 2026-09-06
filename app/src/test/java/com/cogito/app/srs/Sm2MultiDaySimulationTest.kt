package com.cogito.app.srs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2MultiDaySimulationTest {

    private val oneDayMillis = 24L * 60 * 60 * 1000L

    @Test
    fun `test multi-week successful learning sequence`() {
        var currentTime = 1700000000000L
        var repetitions = 0
        var intervalDays = 0
        var easeFactor = 2.5f

        // Review 1: Good recall (quality = 4)
        var result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = repetitions,
            currentIntervalDays = intervalDays,
            currentEaseFactor = easeFactor,
            quality = 4,
            currentTimeMillis = currentTime
        )
        assertEquals(1, result.repetitions)
        assertEquals(1, result.intervalDays)
        assertEquals(currentTime + 1 * oneDayMillis, result.dueDate)

        // Advance to Day 1
        currentTime = result.dueDate
        repetitions = result.repetitions
        intervalDays = result.intervalDays
        easeFactor = result.easeFactor

        // Review 2: Easy recall (quality = 5)
        result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = repetitions,
            currentIntervalDays = intervalDays,
            currentEaseFactor = easeFactor,
            quality = 5,
            currentTimeMillis = currentTime
        )
        assertEquals(2, result.repetitions)
        assertEquals(6, result.intervalDays)
        assertEquals(currentTime + 6 * oneDayMillis, result.dueDate)
        assertTrue(result.easeFactor > 2.5f)

        // Advance 6 days to Day 7
        currentTime = result.dueDate
        repetitions = result.repetitions
        intervalDays = result.intervalDays
        easeFactor = result.easeFactor

        // Review 3: Good recall (quality = 4)
        result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = repetitions,
            currentIntervalDays = intervalDays,
            currentEaseFactor = easeFactor,
            quality = 4,
            currentTimeMillis = currentTime
        )
        assertEquals(3, result.repetitions)
        assertEquals(16, result.intervalDays)
        assertEquals(currentTime + 16 * oneDayMillis, result.dueDate)

        // Advance 16 days to Day 23
        currentTime = result.dueDate
        repetitions = result.repetitions
        intervalDays = result.intervalDays
        easeFactor = result.easeFactor

        // Review 4: User lapses / forgets (quality = 1 Again)
        result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = repetitions,
            currentIntervalDays = intervalDays,
            currentEaseFactor = easeFactor,
            quality = 1,
            currentTimeMillis = currentTime
        )
        assertEquals(0, result.repetitions)
        assertEquals(1, result.intervalDays)
        assertEquals(currentTime + 1 * oneDayMillis, result.dueDate)
        assertTrue(result.easeFactor < easeFactor)
    }
}
