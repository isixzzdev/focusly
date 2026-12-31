package com.focusly.app.domain.engine

import com.focusly.app.domain.model.TimerPhase

data class TimerSnapshot(
    val phase: TimerPhase = TimerPhase.FOCUS,
    val subject: String = "General Study",
    val totalDurationSeconds: Long = 25 * 60L,
    val remainingSeconds: Long = 25 * 60L,
    val endTimestampMillis: Long = 0L,
    val isRunning: Boolean = false,
    val completedPomodorosInCycle: Int = 0
) {
    val progress: Float
        get() = if (totalDurationSeconds <= 0L) 0f
        else 1f - (remainingSeconds.toFloat() / totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
}

/**
 * Reliable Pomodoro timekeeping using persisted wall-clock end timestamps
 * so accuracy never depends on a continuously running UI coroutine.
 */
object TimerEngine {
    fun durationFor(phase: TimerPhase, focusMin: Int, shortBreakMin: Int, longBreakMin: Int): Long {
        val minutes = when (phase) {
            TimerPhase.FOCUS -> focusMin.coerceIn(1, 180)
            TimerPhase.SHORT_BREAK -> shortBreakMin.coerceIn(1, 60)
            TimerPhase.LONG_BREAK -> longBreakMin.coerceIn(1, 90)
        }
        return minutes * 60L
    }

    fun start(snapshot: TimerSnapshot, nowMillis: Long): TimerSnapshot {
        val secs = snapshot.remainingSeconds.coerceAtLeast(1L)
        return snapshot.copy(
            isRunning = true,
            endTimestampMillis = nowMillis + secs * 1000L
        )
    }

    fun pause(snapshot: TimerSnapshot, nowMillis: Long): TimerSnapshot {
        if (!snapshot.isRunning) return snapshot
        val rem = computeRemainingSeconds(snapshot, nowMillis)
        return snapshot.copy(
            isRunning = false,
            remainingSeconds = rem,
            endTimestampMillis = 0L
        )
    }

    fun computeRemainingSeconds(snapshot: TimerSnapshot, nowMillis: Long): Long {
        if (!snapshot.isRunning || snapshot.endTimestampMillis <= 0L) {
            return snapshot.remainingSeconds.coerceAtLeast(0L)
        }
        val diffMs = snapshot.endTimestampMillis - nowMillis
        return if (diffMs <= 0L) 0L else (diffMs + 999L) / 1000L
    }

    fun isFinished(snapshot: TimerSnapshot, nowMillis: Long): Boolean =
        snapshot.isRunning && computeRemainingSeconds(snapshot, nowMillis) == 0L

    fun advancePhase(
        current: TimerSnapshot,
        focusMin: Int,
        shortBreakMin: Int,
        longBreakMin: Int,
        sessionsBeforeLongBreak: Int = 4
    ): TimerSnapshot {
        val (nextPhase, nextCycle) = if (current.phase == TimerPhase.FOCUS) {
            val done = current.completedPomodorosInCycle + 1
            if (done % sessionsBeforeLongBreak == 0) {
                TimerPhase.LONG_BREAK to done
            } else {
                TimerPhase.SHORT_BREAK to done
            }
        } else {
            TimerPhase.FOCUS to current.completedPomodorosInCycle
        }
        val totalSecs = durationFor(nextPhase, focusMin, shortBreakMin, longBreakMin)
        return TimerSnapshot(
            phase = nextPhase,
            subject = current.subject,
            totalDurationSeconds = totalSecs,
            remainingSeconds = totalSecs,
            endTimestampMillis = 0L,
            isRunning = false,
            completedPomodorosInCycle = nextCycle
        )
    }
}
