package com.focusly.app.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focusly.app.MainActivity
import com.focusly.app.R
import com.focusly.app.core.notification.NotificationHelper
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.domain.engine.TimerEngine
import com.focusly.app.FocuslyApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service keeping the Pomodoro timer notification live and accurate across
 * backgrounding and screen-off periods using persisted wall-clock timestamps.
 */
class PomodoroService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        startForeground(
            NotificationHelper.TIMER_NOTIFICATION_ID,
            buildNotification("Focus Session", "25:00 remaining")
        )
        startTicker()
        return START_STICKY
    }

    private fun startTicker() {
        tickJob?.cancel()
        val app = applicationContext as FocuslyApp
        val prefs = app.container.preferencesManager
        val repo = app.container.studyRepository
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        tickJob = scope.launch {
            while (isActive) {
                val snap = prefs.timerSnapshotFlow.first()
                if (!snap.isRunning) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                val now = System.currentTimeMillis()
                val remaining = TimerEngine.computeRemainingSeconds(snap, now)
                if (remaining == 0L) {
                    val settings = prefs.settingsFlow.first()
                    if (snap.phase == com.focusly.app.domain.model.TimerPhase.FOCUS) {
                        repo.recordFocusSession(
                            subject = snap.subject,
                            title = "${snap.phase.label}: ${snap.subject}",
                            durationMinutes = (snap.totalDurationSeconds / 60L).toInt().coerceAtLeast(1),
                            phaseType = "FOCUS"
                        )
                    }
                    val next = TimerEngine.advancePhase(
                        snap,
                        settings.pomodoroMinutes,
                        settings.shortBreakMinutes,
                        settings.longBreakMinutes
                    )
                    prefs.saveTimerSnapshot(next)
                    manager.notify(
                        NotificationHelper.TIMER_NOTIFICATION_ID,
                        buildNotification(
                            "${snap.phase.label} complete!",
                            "Up next: ${next.phase.label}. Great focus!"
                        )
                    )
                    stopForeground(STOP_FOREGROUND_DETACH)
                    stopSelf()
                    break
                } else {
                    manager.notify(
                        NotificationHelper.TIMER_NOTIFICATION_ID,
                        buildNotification(
                            "${snap.phase.label} · ${snap.subject}",
                            "${DateTimeUtils.formatCountdown(remaining)} remaining"
                        )
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun buildNotification(title: String, text: String) =
        NotificationCompat.Builder(this, NotificationHelper.CHANNEL_TIMER)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_focusly_logo)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .build()

    override fun onDestroy() {
        tickJob?.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.focusly.app.TIMER_START"
        const val ACTION_STOP = "com.focusly.app.TIMER_STOP"
    }
}
