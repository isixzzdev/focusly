package com.focusly.app.ui.screens.music

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.data.local.MusicTrackEntity
import com.focusly.app.data.remote.DownloadJobStatus
import com.focusly.app.data.remote.MusicSearchResult
import com.focusly.app.data.repository.MusicRepository
import com.focusly.app.service.FocusAudioController
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GradientHeroCard
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun MusicScreen(
    musicRepository: MusicRepository,
    audioController: FocusAudioController,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tracks by musicRepository.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentlyPlayed by musicRepository.recentlyPlayed.collectAsStateWithLifecycle(initialValue = emptyList())
    val playback by audioController.state.collectAsStateWithLifecycle()

    val categories = listOf(
        "All", "Rain", "Brown Noise", "White Noise", "Deep Focus", "Nature",
        "Ambient", "Relaxation", "Lo-Fi", "Piano", "Classical"
    )
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var remoteResults by remember { mutableStateOf<List<MusicSearchResult>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var showDownloadDialog by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<DownloadJobStatus?>(null) }

    val filtered = tracks.filter {
        selectedCategory == "All" || it.category.equals(selectedCategory, ignoreCase = true)
    }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = "Focus Music",
                subtitle = "Offline soundscapes · Media3 · Secure yt-dlp backend",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = { showDownloadDialog = true }) {
                        Icon(FocuslyIcons.Download, contentDescription = "Backend audio download", tint = PrimaryPurple)
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active Player Hero Card with Animated Visualizer
                item {
                    GradientHeroCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playback.currentTrack?.title ?: "Select a soundscape",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = playback.currentTrack?.let { "${it.artist} · ${it.category}" }
                                            ?: "Rain, Brown Noise & Deep Focus work offline",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                                AudioVisualizerBars(active = playback.isPlaying)
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { audioController.toggleShuffle() }) {
                                    Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle", tint = if (playback.shuffle) MintAccent else Color.White.copy(alpha = 0.65f))
                                }
                                IconButton(onClick = { audioController.playPrevious() }) {
                                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable {
                                            if (playback.currentTrack == null) {
                                                tracks.firstOrNull()?.let {
                                                    audioController.playTrack(it, tracks)
                                                    scope.launch { musicRepository.markPlayed(it.id) }
                                                }
                                            } else {
                                                audioController.togglePlayPause()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (playback.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = "Play or pause",
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                IconButton(onClick = { audioController.playNext() }) {
                                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                                IconButton(onClick = { audioController.toggleRepeat() }) {
                                    Icon(Icons.Outlined.Repeat, contentDescription = "Repeat", tint = if (playback.repeatOne) MintAccent else Color.White.copy(alpha = 0.65f))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = playback.volume,
                                onValueChange = { audioController.setVolume(it) },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = MintAccent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                )
                            )
                        }
                    }
                }

                // Active yt-dlp backend download status
                activeJob?.let { job ->
                    item {
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(job.title ?: "Downloading audio...", style = MaterialTheme.typography.titleSmall)
                                    Text("Status: ${job.status} (${job.progress}%)", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                                }
                                if (job.status in listOf("queued", "downloading", "converting")) {
                                    TextButton(onClick = {
                                        scope.launch {
                                            musicRepository.cancelDownload(job.jobId).onSuccess { activeJob = it }
                                        }
                                    }) { Text("Cancel") }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(progress = { job.progress / 100f }, modifier = Modifier.fillMaxWidth(), color = PrimaryPurple)
                            job.error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }

                // Remote search row
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocuslyTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Search via backend provider",
                            modifier = Modifier.weight(1f)
                        )
                        FocuslyPrimaryButton(text = "Search", onClick = {
                            scope.launch {
                                statusMessage = "Searching backend..."
                                musicRepository.searchRemoteMusic(searchQuery)
                                    .onSuccess {
                                        remoteResults = it
                                        statusMessage = if (it.isEmpty()) "No tracks found." else "Found ${it.size} tracks."
                                    }
                                    .onFailure { statusMessage = it.localizedMessage }
                            }
                        })
                    }
                    statusMessage?.let {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (remoteResults.isNotEmpty()) {
                    item { Text("Search Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(remoteResults, key = { it.id }) { res ->
                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(res.artist, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    val stream = res.streamUrl ?: res.sourceUrl
                                    audioController.playTrack(
                                        MusicTrackEntity(res.id, res.title, res.artist, "Remote", res.durationSeconds, stream, artworkUrl = res.artworkUrl)
                                    )
                                }) { Text("Play") }
                            }
                        }
                    }
                }

                // Category chips
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryPurple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                if (recentlyPlayed.isNotEmpty()) {
                    item {
                        Text("Recently Played: ${recentlyPlayed.take(3).joinToString(" · ") { it.title }}", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                    }
                }

                items(filtered, key = { it.id }) { track ->
                    val isCurrent = playback.currentTrack?.id == track.id
                    GlassCard(
                        onClick = {
                            audioController.playTrack(track, filtered)
                            scope.launch { musicRepository.markPlayed(track.id) }
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isCurrent) Brush.linearGradient(listOf(PrimaryPurple, ElectricPurple))
                                        else Brush.linearGradient(listOf(PinkAccent.copy(alpha = 0.45f), MintAccent.copy(alpha = 0.45f)))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isCurrent && playback.isPlaying) Icons.Outlined.Pause else FocuslyIcons.Music,
                                    contentDescription = null,
                                    tint = if (isCurrent) Color.White else PrimaryPurple
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${track.artist} · ${track.category}" + if (track.isAmbientSynth) " · Offline" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { scope.launch { musicRepository.toggleFavorite(track) } }) {
                                Icon(
                                    if (track.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (track.isFavorite) PinkAccentDeep else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDownloadDialog) {
        var url by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showDownloadDialog = false },
            title = { Text("Authorized Audio Download") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Downloads are processed safely on your configured backend server using yt-dlp & FFmpeg (never inside the APK). Only enter HTTPS URLs you have permission to download.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FocuslyTextField(value = url, onValueChange = { url = it }, label = "https://... media URL")
                    error?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        musicRepository.startBackendDownload(url)
                            .onSuccess { job ->
                                activeJob = job
                                showDownloadDialog = false
                                // Poll backend status cleanly
                                repeat(30) {
                                    delay(1500L)
                                    val updated = musicRepository.getDownloadStatus(job.jobId).getOrNull() ?: return@repeat
                                    activeJob = updated
                                    if (updated.status == "completed" && !updated.fileUrl.isNullOrBlank()) {
                                        musicRepository.addDownloadedTrack(
                                            MusicTrackEntity(
                                                id = "dl_${updated.jobId}",
                                                title = updated.title ?: "Downloaded Track",
                                                artist = updated.artist ?: "Backend Library",
                                                category = "Downloaded",
                                                durationSeconds = updated.durationSeconds,
                                                streamUrl = updated.fileUrl
                                            )
                                        )
                                        return@repeat
                                    }
                                    if (updated.status in listOf("failed", "cancelled")) return@repeat
                                }
                            }
                            .onFailure { error = it.localizedMessage }
                    }
                }) { Text("Start Download") }
            },
            dismissButton = { TextButton(onClick = { showDownloadDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AudioVisualizerBars(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "viz")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "vizPhase"
    )
    Canvas(modifier = Modifier.size(width = 48.dp, height = 28.dp)) {
        val barCount = 5
        val gap = 4.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hRatio = if (active) (0.28f + 0.68f * ((sin(phase + i * 1.1f) + 1f) / 2f)) else 0.22f
            val h = size.height * hRatio
            drawRoundRect(
                color = if (i % 2 == 0) MintAccent else Color.White,
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}
