package com.focusly.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.focusly.app.BuildConfig
import com.focusly.app.core.security.KeystoreSecretStore
import com.focusly.app.domain.engine.TimerSnapshot
import com.focusly.app.domain.model.TimerPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.focuslyDataStore: DataStore<Preferences> by preferencesDataStore(name = "focusly_prefs")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val activeUserId: Long = -1L,
    val rememberMe: Boolean = true,
    val themeMode: String = "SYSTEM", // LIGHT, DARK, SYSTEM
    val language: String = "English",
    val notificationsEnabled: Boolean = true,
    val pomodoroMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val autoStartBreaks: Boolean = false,
    val musicVolume: Float = 0.7f,
    val backendBaseUrl: String = BuildConfig.DEFAULT_BACKEND_URL,
    val hasPersonalGeminiKey: Boolean = false,
    val distractionTrackingEnabled: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val POMODORO_MIN = intPreferencesKey("pomodoro_min")
        val SHORT_BREAK_MIN = intPreferencesKey("short_break_min")
        val LONG_BREAK_MIN = intPreferencesKey("long_break_min")
        val AUTO_BREAK = booleanPreferencesKey("auto_start_breaks")
        val MUSIC_VOLUME = intPreferencesKey("music_volume_pct")
        val BACKEND_URL = stringPreferencesKey("backend_base_url")
        val ENCRYPTED_GEMINI_KEY = stringPreferencesKey("enc_gemini_key")
        val DISTRACTION_TRACKING = booleanPreferencesKey("distraction_tracking")

        // Persisted Pomodoro timer wall-clock state
        val TIMER_PHASE = stringPreferencesKey("timer_phase")
        val TIMER_SUBJECT = stringPreferencesKey("timer_subject")
        val TIMER_TOTAL_SEC = longPreferencesKey("timer_total_sec")
        val TIMER_REMAINING_SEC = longPreferencesKey("timer_remaining_sec")
        val TIMER_END_TS = longPreferencesKey("timer_end_ts")
        val TIMER_RUNNING = booleanPreferencesKey("timer_running")
        val TIMER_CYCLE_COUNT = intPreferencesKey("timer_cycle_count")
    }

    val settingsFlow: Flow<UserSettings> = context.focuslyDataStore.data.map { p ->
        UserSettings(
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            activeUserId = p[Keys.ACTIVE_USER_ID] ?: -1L,
            rememberMe = p[Keys.REMEMBER_ME] ?: true,
            themeMode = p[Keys.THEME_MODE] ?: "SYSTEM",
            language = p[Keys.LANGUAGE] ?: "English",
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            pomodoroMinutes = p[Keys.POMODORO_MIN] ?: 25,
            shortBreakMinutes = p[Keys.SHORT_BREAK_MIN] ?: 5,
            longBreakMinutes = p[Keys.LONG_BREAK_MIN] ?: 15,
            autoStartBreaks = p[Keys.AUTO_BREAK] ?: false,
            musicVolume = (p[Keys.MUSIC_VOLUME] ?: 70) / 100f,
            backendBaseUrl = p[Keys.BACKEND_URL] ?: BuildConfig.DEFAULT_BACKEND_URL,
            hasPersonalGeminiKey = !p[Keys.ENCRYPTED_GEMINI_KEY].isNullOrBlank(),
            distractionTrackingEnabled = p[Keys.DISTRACTION_TRACKING] ?: false
        )
    }

    val timerSnapshotFlow: Flow<TimerSnapshot> = context.focuslyDataStore.data.map { p ->
        val defaultTotal = (p[Keys.POMODORO_MIN] ?: 25) * 60L
        TimerSnapshot(
            phase = runCatching { TimerPhase.valueOf(p[Keys.TIMER_PHASE] ?: "FOCUS") }.getOrDefault(TimerPhase.FOCUS),
            subject = p[Keys.TIMER_SUBJECT] ?: "General Study",
            totalDurationSeconds = p[Keys.TIMER_TOTAL_SEC] ?: defaultTotal,
            remainingSeconds = p[Keys.TIMER_REMAINING_SEC] ?: defaultTotal,
            endTimestampMillis = p[Keys.TIMER_END_TS] ?: 0L,
            isRunning = p[Keys.TIMER_RUNNING] ?: false,
            completedPomodorosInCycle = p[Keys.TIMER_CYCLE_COUNT] ?: 0
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.focuslyDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setActiveSession(userId: Long, rememberMe: Boolean) {
        context.focuslyDataStore.edit {
            it[Keys.ACTIVE_USER_ID] = userId
            it[Keys.REMEMBER_ME] = rememberMe
        }
    }

    suspend fun clearSession() {
        context.focuslyDataStore.edit { it[Keys.ACTIVE_USER_ID] = -1L }
    }

    suspend fun updateTheme(mode: String) {
        context.focuslyDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun updateLanguage(language: String) {
        context.focuslyDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun updateNotifications(enabled: Boolean) {
        context.focuslyDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun updateTimerDurations(focusMin: Int, shortMin: Int, longMin: Int, autoBreak: Boolean) {
        context.focuslyDataStore.edit {
            it[Keys.POMODORO_MIN] = focusMin.coerceIn(1, 180)
            it[Keys.SHORT_BREAK_MIN] = shortMin.coerceIn(1, 60)
            it[Keys.LONG_BREAK_MIN] = longMin.coerceIn(1, 90)
            it[Keys.AUTO_BREAK] = autoBreak
        }
    }

    suspend fun updateMusicVolume(volume: Float) {
        context.focuslyDataStore.edit { it[Keys.MUSIC_VOLUME] = (volume.coerceIn(0f, 1f) * 100).toInt() }
    }

    suspend fun updateBackendUrl(url: String) {
        context.focuslyDataStore.edit { it[Keys.BACKEND_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setPersonalGeminiKey(rawKey: String) {
        val encrypted = if (rawKey.isBlank()) "" else KeystoreSecretStore.encrypt(rawKey.trim())
        context.focuslyDataStore.edit { it[Keys.ENCRYPTED_GEMINI_KEY] = encrypted }
    }

    suspend fun getDecryptedGeminiKey(): String {
        val enc = context.focuslyDataStore.data.first()[Keys.ENCRYPTED_GEMINI_KEY].orEmpty()
        return KeystoreSecretStore.decrypt(enc)
    }

    suspend fun updateDistractionTracking(enabled: Boolean) {
        context.focuslyDataStore.edit { it[Keys.DISTRACTION_TRACKING] = enabled }
    }

    suspend fun saveTimerSnapshot(snapshot: TimerSnapshot) {
        context.focuslyDataStore.edit {
            it[Keys.TIMER_PHASE] = snapshot.phase.name
            it[Keys.TIMER_SUBJECT] = snapshot.subject
            it[Keys.TIMER_TOTAL_SEC] = snapshot.totalDurationSeconds
            it[Keys.TIMER_REMAINING_SEC] = snapshot.remainingSeconds
            it[Keys.TIMER_END_TS] = snapshot.endTimestampMillis
            it[Keys.TIMER_RUNNING] = snapshot.isRunning
            it[Keys.TIMER_CYCLE_COUNT] = snapshot.completedPomodorosInCycle
        }
    }
}
