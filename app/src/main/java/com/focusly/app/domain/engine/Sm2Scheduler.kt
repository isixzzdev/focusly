package com.focusly.app.domain.engine

import com.focusly.app.domain.model.ReviewRating
import kotlin.math.max
import kotlin.math.roundToInt

data class Sm2State(
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Float = 2.5f,
    val nextReviewAtMillis: Long = 0L,
    val status: String = "NEW" // NEW, LEARNING, REVIEW, MASTERED
)

/**
 * Real SM-2-inspired spaced repetition scheduler.
 * Quality scale: Hard = 2, Medium = 4, Easy = 5.
 */
object Sm2Scheduler {
    private const val DAY_MS = 86_400_000L
    private const val MIN_EASE = 1.3f

    fun review(
        current: Sm2State,
        rating: ReviewRating,
        nowMillis: Long
    ): Sm2State {
        val q = rating.quality
        val newEase = max(
            MIN_EASE,
            current.easeFactor + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f))
        )

        val (newReps, newIntervalDays) = if (q < 3) {
            // Hard/struggled: reset repetition streak gently to reinforce soon
            0 to 1
        } else {
            val reps = current.repetitions + 1
            val interval = when (reps) {
                1 -> 1
                2 -> 6
                else -> (current.intervalDays * newEase).roundToInt().coerceAtLeast(1)
            }
            val bonus = if (rating == ReviewRating.EASY && interval >= 1) {
                (interval * 1.25f).roundToInt().coerceAtLeast(interval + 1)
            } else {
                interval
            }
            reps to bonus
        }

        val status = when {
            newReps == 0 -> "LEARNING"
            newIntervalDays >= 21 && newReps >= 4 -> "MASTERED"
            newReps >= 2 -> "REVIEW"
            else -> "LEARNING"
        }

        val nextAt = if (rating == ReviewRating.HARD) {
            nowMillis + (10 * 60_000L) // revisit in 10 minutes
        } else {
            nowMillis + newIntervalDays * DAY_MS
        }

        return Sm2State(
            repetitions = newReps,
            intervalDays = newIntervalDays,
            easeFactor = newEase,
            nextReviewAtMillis = nextAt,
            status = status
        )
    }
}
