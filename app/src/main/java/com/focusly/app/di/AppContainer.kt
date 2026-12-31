package com.focusly.app.di

import android.content.Context
import com.focusly.app.data.local.FocuslyDatabase
import com.focusly.app.data.local.PreferencesManager
import com.focusly.app.data.remote.GeminiDirectApi
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AuthRepository
import com.focusly.app.data.repository.MusicRepository
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.service.FocusAudioController
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // Keep BASIC only to avoid logging keys or sensitive chat payloads
                level = HttpLoggingInterceptor.Level.NONE
            }
        )
        .build()

    private val geminiDirectApi: GeminiDirectApi = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GeminiDirectApi::class.java)

    val database: FocuslyDatabase = FocuslyDatabase.getInstance(context)
    val preferencesManager: PreferencesManager = PreferencesManager(context)
    val audioController: FocusAudioController = FocusAudioController(context)

    val authRepository: AuthRepository = AuthRepository(
        userDao = database.userDao(),
        prefs = preferencesManager
    )

    val studyRepository: StudyRepository = StudyRepository(
        db = database,
        authRepository = authRepository,
        json = json
    )

    val aiRepository: AiRepository = AiRepository(
        aiChatDao = database.aiChatDao(),
        prefs = preferencesManager,
        okHttpClient = okHttpClient,
        json = json,
        geminiDirectApi = geminiDirectApi
    )

    val musicRepository: MusicRepository = MusicRepository(
        musicDao = database.musicDao(),
        prefs = preferencesManager,
        okHttpClient = okHttpClient,
        json = json
    )
}
