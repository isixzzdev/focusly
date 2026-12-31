package com.focusly.app.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.focusly.app.FocuslyApp
import com.focusly.app.R
import com.focusly.app.core.notification.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as FocuslyApp
        val settings = app.container.preferencesManager.settingsFlow.first()
        if (!settings.notificationsEnabled) return Result.success()

        val hasPerm = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            return Result.success()
        }

        val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_focusly_logo)
            .setContentTitle("Time to nurture your focus")
            .setContentText("Even one calm 25-minute session keeps your study plant growing.")
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext)
                .notify(NotificationHelper.REMINDER_NOTIFICATION_ID, notification)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "focusly_daily_study_reminder"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
