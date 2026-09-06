package com.cogito.app.srs

import kotlin.math.roundToInt

data class Sm2CalculationResult(
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Float,
    val dueDate: Long,
    val lastReviewed: Long
)

object Sm2Scheduler {
    const val MINIMUM_EASE_FACTOR = 1.3f
    const val DEFAULT_EASE_FACTOR = 2.5f
    private const val ONE_DAY_MILLIS = 24L * 60 * 60 * 1000

    /**
     * Standard SM-2 algorithm implementation.
     * Pure function with zero Android framework dependencies.
     */
    fun calculateNextReview(
        currentRepetitions: Int,
        currentIntervalDays: Int,
        currentEaseFactor: Float,
        quality: Int,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): Sm2CalculationResult {
        val nextRepetitions: Int
        val nextIntervalDays: Int

        if (quality < 3) {
            nextRepetitions = 0
            nextIntervalDays = 1
        } else {
            nextIntervalDays = when (currentRepetitions) {
                0 -> 1
                1 -> 6
                else -> (currentIntervalDays * currentEaseFactor).roundToInt().coerceAtLeast(1)
            }
            nextRepetitions = currentRepetitions + 1
        }

        // easeFactor = easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))
        val qDiff = 5 - quality
        val delta = 0.1f - (qDiff * (0.08f + qDiff * 0.02f))
        val updatedEaseFactor = (currentEaseFactor + delta).coerceAtLeast(MINIMUM_EASE_FACTOR)

        val nextDueDate = currentTimeMillis + (nextIntervalDays * ONE_DAY_MILLIS)

        return Sm2CalculationResult(
            repetitions = nextRepetitions,
            intervalDays = nextIntervalDays,
            easeFactor = updatedEaseFactor,
            dueDate = nextDueDate,
            lastReviewed = currentTimeMillis
        )
    }
}
