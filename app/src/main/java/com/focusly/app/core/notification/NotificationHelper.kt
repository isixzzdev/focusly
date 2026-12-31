package com.focusly.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.focusly.app.R

object NotificationHelper {
    const val CHANNEL_TIMER = "focusly_timer_channel"
    const val CHANNEL_REMINDERS = "focusly_reminders_channel"
    const val CHANNEL_MUSIC = "focusly_music_channel"
    const val TIMER_NOTIFICATION_ID = 1001
    const val REMINDER_NOTIFICATION_ID = 1002

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            context.getString(R.string.notification_channel_timer),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_timer_desc)
            setShowBadge(false)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_desc)
        }

        val musicChannel = NotificationChannel(
            CHANNEL_MUSIC,
            context.getString(R.string.notification_channel_music),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_music_desc)
            setShowBadge(false)
        }

        manager.createNotificationChannels(listOf(timerChannel, reminderChannel, musicChannel))
    }
}
