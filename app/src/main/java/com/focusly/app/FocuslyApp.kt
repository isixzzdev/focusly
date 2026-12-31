package com.focusly.app

import android.app.Application
import com.focusly.app.core.notification.NotificationHelper
import com.focusly.app.di.AppContainer
import com.focusly.app.service.DailyReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FocuslyApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        DailyReminderWorker.schedule(this)
        appScope.launch {
            container.musicRepository.seedBuiltInAmbientTracks()
        }
    }
}
