package com.focusly.app.data.repository

import com.focusly.app.core.security.SecurityUtils
import com.focusly.app.data.local.MusicDao
import com.focusly.app.data.local.MusicPlaylistEntity
import com.focusly.app.data.local.MusicTrackEntity
import com.focusly.app.data.local.PreferencesManager
import com.focusly.app.data.remote.DownloadJobStatus
import com.focusly.app.data.remote.DownloadStartRequest
import com.focusly.app.data.remote.FocuslyBackendApi
import com.focusly.app.data.remote.MusicSearchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class MusicRepository(
    private val musicDao: MusicDao,
    private val prefs: PreferencesManager,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    val tracks: Flow<List<MusicTrackEntity>> = musicDao.observeTracks()
    val recentlyPlayed: Flow<List<MusicTrackEntity>> = musicDao.observeRecentlyPlayed()
    val playlists: Flow<List<MusicPlaylistEntity>> = musicDao.observePlaylists()

    /**
     * Seeds built-in offline procedural ambient soundscapes (synthesized directly on-device
     * via AudioTrack — zero copyright risk and 100% functional offline).
     */
    suspend fun seedBuiltInAmbientTracks() {
        val builtins = listOf(
            MusicTrackEntity("amb_rain", "Soft Window Rain", "Focusly Soundscape", "Rain", 1800, "synth://rain", isAmbientSynth = true),
            MusicTrackEntity("amb_brown", "Warm Brown Noise", "Focusly Soundscape", "Brown Noise", 1800, "synth://brown", isAmbientSynth = true),
            MusicTrackEntity("amb_white", "Pure White Noise", "Focusly Soundscape", "White Noise", 1800, "synth://white", isAmbientSynth = true),
            MusicTrackEntity("amb_deep", "Lavender Deep Focus", "Focusly Soundscape", "Deep Focus", 1800, "synth://deep", isAmbientSynth = true),
            MusicTrackEntity("amb_nature", "Evening Breeze", "Focusly Soundscape", "Nature", 1800, "synth://nature", isAmbientSynth = true),
            MusicTrackEntity("amb_piano", "Gentle Study Drone", "Focusly Soundscape", "Ambient", 1800, "synth://ambient", isAmbientSynth = true),
            MusicTrackEntity("amb_relax", "Moonlight Calm", "Focusly Soundscape", "Relaxation", 1800, "synth://calm", isAmbientSynth = true)
        )
        musicDao.insertTracks(builtins)
    }

    suspend fun toggleFavorite(track: MusicTrackEntity) =
        musicDao.setFavorite(track.id, !track.isFavorite)

    suspend fun markPlayed(trackId: String) =
        musicDao.markPlayed(trackId, System.currentTimeMillis())

    suspend fun createPlaylist(name: String, trackIds: List<String> = emptyList()) =
        musicDao.insertPlaylist(MusicPlaylistEntity(name = name.trim(), trackIdsCsv = trackIds.joinToString(",")))

    suspend fun deletePlaylist(playlist: MusicPlaylistEntity) = musicDao.deletePlaylist(playlist)

    suspend fun addDownloadedTrack(track: MusicTrackEntity) = musicDao.upsertTrack(track)

    suspend fun deleteTrack(track: MusicTrackEntity) = musicDao.deleteTrack(track)

    private suspend fun backendApi(): FocuslyBackendApi? {
        val baseUrl = prefs.settingsFlow.first().backendBaseUrl.trim()
        if (!SecurityUtils.isSafeHttpsUrl(baseUrl)) return null
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FocuslyBackendApi::class.java)
    }

    suspend fun searchRemoteMusic(query: String): Result<List<MusicSearchResult>> {
        val api = backendApi()
            ?: return Result.failure(IllegalStateException("Configure your FOCUSLY backend URL in Settings to enable music search and yt-dlp downloads."))
        return runCatching { api.searchMusic(query.trim()).results }
    }

    suspend fun startBackendDownload(url: String, format: String = "mp3"): Result<DownloadJobStatus> {
        if (!SecurityUtils.isSafeHttpsUrl(url, allowLocalHttp = false)) {
            return Result.failure(IllegalArgumentException("Please enter a valid HTTPS media URL from an authorized source."))
        }
        val api = backendApi()
            ?: return Result.failure(IllegalStateException("Configure your FOCUSLY backend URL in Settings to use secure server-side yt-dlp downloads."))
        return runCatching { api.startDownload(DownloadStartRequest(url = url.trim(), format = format)) }
    }

    suspend fun getDownloadStatus(jobId: String): Result<DownloadJobStatus> {
        val api = backendApi() ?: return Result.failure(IllegalStateException("Backend not configured."))
        return runCatching { api.getDownloadStatus(jobId) }
    }

    suspend fun cancelDownload(jobId: String): Result<DownloadJobStatus> {
        val api = backendApi() ?: return Result.failure(IllegalStateException("Backend not configured."))
        return runCatching { api.cancelDownload(jobId) }
    }
}
