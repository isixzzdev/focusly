package com.focusly.app

import com.focusly.app.domain.engine.Sm2Scheduler
import com.focusly.app.domain.engine.Sm2State
import com.focusly.app.domain.model.ReviewRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2SchedulerTest {
    @Test
    fun firstMediumReviewSchedulesOneDayLearning() {
        val now = 1_700_000_000_000L
        val next = Sm2Scheduler.review(Sm2State(), ReviewRating.MEDIUM, now)
        assertEquals(1, next.repetitions)
        assertEquals(1, next.intervalDays)
        assertEquals("LEARNING", next.status)
        assertTrue(next.nextReviewAtMillis > now)
    }

    @Test
    fun repeatedEasyReviewsProgressToMastered() {
        val now = 1_700_000_000_000L
        var state = Sm2State()
        repeat(5) {
            state = Sm2Scheduler.review(state, ReviewRating.EASY, now)
        }
        assertEquals("MASTERED", state.status)
        assertTrue(state.intervalDays >= 21)
    }

    @Test
    fun hardReviewResetsRepetitionsAndSchedulesSoon() {
        val now = 1_700_000_000_000L
        val initial = Sm2State(repetitions = 3, intervalDays = 10, easeFactor = 2.4f, status = "REVIEW")
        val next = Sm2Scheduler.review(initial, ReviewRating.HARD, now)
        assertEquals(0, next.repetitions)
        assertEquals("LEARNING", next.status)
        assertEquals(now + 10 * 60_000L, next.nextReviewAtMillis)
    }
}
