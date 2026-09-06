package com.cogito.app.srs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2SchedulerTest {

    private val now = 1700000000000L
    private val oneDayMillis = 24L * 60 * 60 * 1000

    @Test
    fun `test quality less than 3 resets repetitions and sets 1 day interval`() {
        val result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = 3,
            currentIntervalDays = 15,
            currentEaseFactor = 2.5f,
            quality = 1,
            currentTimeMillis = now
        )

        assertEquals(0, result.repetitions)
        assertEquals(1, result.intervalDays)
        assertEquals(now + oneDayMillis, result.dueDate)
        assertEquals(now, result.lastReviewed)
        // ease factor decreases on quality 1
        assertTrue(result.easeFactor < 2.5f)
    }

    @Test
    fun `test first successful repetition sets 1 day interval`() {
        val result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = 0,
            currentIntervalDays = 0,
            currentEaseFactor = 2.5f,
            quality = 4,
            currentTimeMillis = now
        )

        assertEquals(1, result.repetitions)
        assertEquals(1, result.intervalDays)
        assertEquals(now + oneDayMillis, result.dueDate)
    }

    @Test
    fun `test second successful repetition sets 6 days interval`() {
        val result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = 1,
            currentIntervalDays = 1,
            currentEaseFactor = 2.5f,
            quality = 4,
            currentTimeMillis = now
        )

        assertEquals(2, result.repetitions)
        assertEquals(6, result.intervalDays)
        assertEquals(now + 6 * oneDayMillis, result.dueDate)
    }

    @Test
    fun `test third repetition scales by ease factor`() {
        val result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = 2,
            currentIntervalDays = 6,
            currentEaseFactor = 2.5f,
            quality = 4,
            currentTimeMillis = now
        )

        assertEquals(3, result.repetitions)
        // 6 * 2.5 = 15
        assertEquals(15, result.intervalDays)
        assertEquals(now + 15 * oneDayMillis, result.dueDate)
    }

    @Test
    fun `test ease factor clamping at minimum 1_3`() {
        var ease = 1.4f
        // Repeat failure multiple times
        for (i in 1..5) {
            val res = Sm2Scheduler.calculateNextReview(
                currentRepetitions = 0,
                currentIntervalDays = 1,
                currentEaseFactor = ease,
                quality = 0,
                currentTimeMillis = now
            )
            ease = res.easeFactor
        }

        assertEquals(1.3f, ease, 0.001f)
    }

    @Test
    fun `test perfect score increases ease factor`() {
        val result = Sm2Scheduler.calculateNextReview(
            currentRepetitions = 1,
            currentIntervalDays = 1,
            currentEaseFactor = 2.5f,
            quality = 5,
            currentTimeMillis = now
        )

        // qDiff = 0 => delta = 0.1
        assertEquals(2.6f, result.easeFactor, 0.001f)
    }
}
