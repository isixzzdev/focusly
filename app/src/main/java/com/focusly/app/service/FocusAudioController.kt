package com.focusly.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.focusly.app.data.local.MusicTrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class PlaybackUiState(
    val currentTrack: MusicTrackEntity? = null,
    val isPlaying: Boolean = false,
    val volume: Float = 0.7f,
    val shuffle: Boolean = false,
    val repeatOne: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Dual-engine audio controller:
 * - AndroidX Media3 ExoPlayer for streamed HTTPS & downloaded local audio files.
 * - Real procedural AudioTrack synthesizer for offline Rain, White Noise, Brown Noise,
 *   Evening Breeze, Lavender Deep Focus Drone, and Calm soundscapes.
 */
class FocusAudioController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var exoPlayer: ExoPlayer? = null
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var currentQueue: List<MusicTrackEntity> = emptyList()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private fun ensurePlayer(): ExoPlayer {
        return exoPlayer ?: ExoPlayer.Builder(appContext).build().also { player ->
            player.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (_state.value.currentTrack?.isAmbientSynth != true) {
                        _state.value = _state.value.copy(
                            isPlaying = isPlaying,
                            durationMs = player.duration.coerceAtLeast(0L)
                        )
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && _state.value.currentTrack?.isAmbientSynth != true) {
                        if (_state.value.repeatOne) {
                            player.seekTo(0L)
                            player.play()
                        } else {
                            playNext()
                        }
                    }
                }
            })
            player.volume = _state.value.volume
            exoPlayer = player
        }
    }

    fun playTrack(track: MusicTrackEntity, queue: List<MusicTrackEntity> = emptyList()) {
        if (queue.isNotEmpty()) currentQueue = queue
        stopAllEngines()
        _state.value = _state.value.copy(currentTrack = track, isPlaying = true, errorMessage = null)

        if (track.isAmbientSynth || track.streamUrl.startsWith("synth://")) {
            startSynth(track.streamUrl.removePrefix("synth://"))
        } else {
            val uri = track.localFilePath?.takeIf { it.isNotBlank() } ?: track.streamUrl
            try {
                val player = ensurePlayer()
                val item = MediaItem.Builder()
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.title)
                            .setArtist(track.artist)
                            .build()
                    )
                    .build()
                player.setMediaItem(item)
                player.prepare()
                player.play()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isPlaying = false,
                    errorMessage = e.localizedMessage ?: "Unable to play this track."
                )
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value.currentTrack ?: return
        if (_state.value.isPlaying) {
            if (current.isAmbientSynth) stopSynth() else exoPlayer?.pause()
            _state.value = _state.value.copy(isPlaying = false)
        } else {
            if (current.isAmbientSynth) {
                startSynth(current.streamUrl.removePrefix("synth://"))
            } else {
                exoPlayer?.play()
            }
            _state.value = _state.value.copy(isPlaying = true)
        }
    }

    fun playNext() {
        if (currentQueue.isEmpty()) return
        val current = _state.value.currentTrack
        val next = if (_state.value.shuffle && currentQueue.size > 1) {
            currentQueue.filter { it.id != current?.id }.random()
        } else {
            val idx = currentQueue.indexOfFirst { it.id == current?.id }
            currentQueue[(idx + 1).mod(currentQueue.size)]
        }
        playTrack(next, currentQueue)
    }

    fun playPrevious() {
        if (currentQueue.isEmpty()) return
        val current = _state.value.currentTrack
        val idx = currentQueue.indexOfFirst { it.id == current?.id }
        val prev = currentQueue[(idx - 1).mod(currentQueue.size)]
        playTrack(prev, currentQueue)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = clamped)
        exoPlayer?.volume = clamped
        audioTrack?.setVolume(clamped)
    }

    fun seekTo(positionMs: Long) {
        if (_state.value.currentTrack?.isAmbientSynth != true) {
            exoPlayer?.seekTo(positionMs.coerceAtLeast(0L))
            _state.value = _state.value.copy(positionMs = positionMs.coerceAtLeast(0L))
        }
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(shuffle = !_state.value.shuffle)
    }

    fun toggleRepeat() {
        _state.value = _state.value.copy(repeatOne = !_state.value.repeatOne)
    }

    private fun startSynth(kind: String) {
        stopSynth()
        synthJob = scope.launch {
            val sampleRate = 22050
            val bufSamples = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufSamples * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.setVolume(_state.value.volume)
            track.play()

            val buffer = ShortArray(bufSamples)
            var lastOut = 0.0
            var phase = 0.0
            var lfoPhase = 0.0

            try {
                while (isActive) {
                    for (i in 0 until bufSamples) {
                        val sample = when (kind) {
                            "white" -> Random.nextDouble(-0.22, 0.22)
                            "brown" -> {
                                val w = Random.nextDouble(-1.0, 1.0)
                                lastOut = (lastOut + 0.025 * w) / 1.025
                                (lastOut * 2.2).coerceIn(-0.45, 0.45)
                            }
                            "rain" -> {
                                val w = Random.nextDouble(-1.0, 1.0)
                                lastOut = (lastOut + 0.14 * w) / 1.14
                                val drop = if (Random.nextFloat() < 0.0005f) Random.nextDouble(-0.35, 0.35) else 0.0
                                ((lastOut * 1.1) + drop).coerceIn(-0.5, 0.5)
                            }
                            "nature" -> {
                                val mod = 0.45 + 0.45 * sin(lfoPhase)
                                lfoPhase += 2.0 * PI * 0.12 / sampleRate
                                val w = Random.nextDouble(-1.0, 1.0)
                                lastOut = (lastOut + 0.05 * w) / 1.05
                                (lastOut * 1.8 * mod).coerceIn(-0.45, 0.45)
                            }
                            "deep" -> {
                                val mod = 0.7 + 0.3 * sin(lfoPhase)
                                lfoPhase += 2.0 * PI * 0.18 / sampleRate
                                val tone = sin(phase) * 0.18 + sin(phase * 1.5) * 0.09
                                phase += 2.0 * PI * 110.0 / sampleRate
                                (tone * mod).coerceIn(-0.45, 0.45)
                            }
                            else -> {
                                // Gentle lavender ambient chord drone
                                val tone = sin(phase) * 0.12 + sin(phase * 1.25) * 0.08 + sin(phase * 1.5) * 0.06
                                val mod = 0.65 + 0.35 * sin(lfoPhase)
                                phase += 2.0 * PI * 174.0 / sampleRate
                                lfoPhase += 2.0 * PI * 0.08 / sampleRate
                                (tone * mod).coerceIn(-0.45, 0.45)
                            }
                        }
                        buffer[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Exception) {
                // Gracefully stopped
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun stopSynth() {
        synthJob?.cancel()
        synthJob = null
        audioTrack = null
    }

    fun stopAllEngines() {
        stopSynth()
        exoPlayer?.pause()
    }

    fun release() {
        stopAllEngines()
        exoPlayer?.release()
        exoPlayer = null
    }
}
