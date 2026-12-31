package com.focusly.app

import com.focusly.app.domain.engine.TimerEngine
import com.focusly.app.domain.engine.TimerSnapshot
import com.focusly.app.domain.model.TimerPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {
    @Test
    fun wallClockRemainingCalculatesAccuratelyAcrossTime() {
        val start = 10_000L
        val snap = TimerEngine.start(TimerSnapshot(totalDurationSeconds = 1500, remainingSeconds = 1500), start)
        assertTrue(snap.isRunning)
        assertEquals(1440L, TimerEngine.computeRemainingSeconds(snap, start + 60_000L))
        assertEquals(0L, TimerEngine.computeRemainingSeconds(snap, start + 1_600_000L))
        assertTrue(TimerEngine.isFinished(snap, start + 1_500_000L))
    }

    @Test
    fun pausePreservesExactRemainingSeconds() {
        val start = 50_000L
        val running = TimerEngine.start(TimerSnapshot(totalDurationSeconds = 600, remainingSeconds = 600), start)
        val paused = TimerEngine.pause(running, start + 125_000L)
        assertFalse(paused.isRunning)
        assertEquals(475L, paused.remainingSeconds)
    }

    @Test
    fun fourthFocusSessionAdvancesToLongBreak() {
        val snap = TimerSnapshot(phase = TimerPhase.FOCUS, completedPomodorosInCycle = 3)
        val next = TimerEngine.advancePhase(snap, focusMin = 25, shortBreakMin = 5, longBreakMin = 15)
        assertEquals(TimerPhase.LONG_BREAK, next.phase)
        assertEquals(4, next.completedPomodorosInCycle)
        assertEquals(900L, next.totalDurationSeconds)
    }
}
