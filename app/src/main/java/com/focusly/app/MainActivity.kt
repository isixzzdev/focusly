package com.focusly.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.data.local.UserSettings
import com.focusly.app.ui.navigation.FocuslyRoot
import com.focusly.app.ui.theme.FocuslyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as FocuslyApp).container

        setContent {
            val settings by appContainer.preferencesManager.settingsFlow
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            FocuslyTheme(themeMode = settings.themeMode) {
                FocuslyRoot(container = appContainer, settings = settings)
            }
        }
    }
}
