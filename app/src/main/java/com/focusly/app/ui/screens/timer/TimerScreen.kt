package com.focusly.app.ui.screens.timer

import android.content.Intent
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.PreferencesManager
import com.focusly.app.data.local.UserSettings
import com.focusly.app.data.repository.MusicRepository
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.TimerEngine
import com.focusly.app.domain.engine.TimerSnapshot
import com.focusly.app.domain.model.TimerPhase
import com.focusly.app.service.FocusAudioController
import com.focusly.app.service.PomodoroService
import com.focusly.app.ui.components.AnimatedProgressRing
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TimerScreen(
    prefs: PreferencesManager,
    studyRepository: StudyRepository,
    musicRepository: MusicRepository,
    audioController: FocusAudioController,
    settings: UserSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot by prefs.timerSnapshotFlow.collectAsStateWithLifecycle(initialValue = TimerSnapshot())
    val tracks by musicRepository.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val playback by audioController.state.collectAsStateWithLifecycle()

    var displayRemaining by remember { mutableLongStateOf(snapshot.remainingSeconds) }
    var showCustomize by remember { mutableStateOf(false) }

    // Synchronize UI from persisted wall-clock end timestamp — resilient to rotation & backgrounding
    LaunchedEffect(snapshot) {
        if (!snapshot.isRunning) {
            displayRemaining = snapshot.remainingSeconds
        } else {
            while (true) {
                val rem = TimerEngine.computeRemainingSeconds(snapshot, System.currentTimeMillis())
                displayRemaining = rem
                if (rem == 0L) {
                    if (snapshot.phase == TimerPhase.FOCUS) {
                        studyRepository.recordFocusSession(
                            subject = snapshot.subject,
                            title = "${snapshot.phase.label}: ${snapshot.subject}",
                            durationMinutes = (snapshot.totalDurationSeconds / 60L).toInt().coerceAtLeast(1),
                            phaseType = "FOCUS"
                        )
                    }
                    val next = TimerEngine.advancePhase(
                        snapshot,
                        settings.pomodoroMinutes,
                        settings.shortBreakMinutes,
                        settings.longBreakMinutes
                    )
                    prefs.saveTimerSnapshot(
                        if (settings.autoStartBreaks) TimerEngine.start(next, System.currentTimeMillis()) else next
                    )
                    break
                }
                delay(500L)
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "timerGlow")
    val glowScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = if (snapshot.isRunning) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(tween(2200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "glowScale"
    )

    val displayProgress = if (snapshot.totalDurationSeconds <= 0L) 0f
    else 1f - (displayRemaining.toFloat() / snapshot.totalDurationSeconds.toFloat()).coerceIn(0f, 1f)

    fun startService() {
        runCatching {
            val intent = Intent(context, PomodoroService::class.java).apply {
                action = PomodoroService.ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun stopService() {
        runCatching {
            context.startService(Intent(context, PomodoroService::class.java).apply {
                action = PomodoroService.ACTION_STOP
            })
        }
    }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Focus Timer", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Cycle ${snapshot.completedPomodorosInCycle} completed today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showCustomize = true }) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Customize durations", tint = PrimaryPurple)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Phase selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerPhase.entries.forEach { phase ->
                    FilterChip(
                        selected = snapshot.phase == phase,
                        onClick = {
                            scope.launch {
                                stopService()
                                val secs = TimerEngine.durationFor(
                                    phase,
                                    settings.pomodoroMinutes,
                                    settings.shortBreakMinutes,
                                    settings.longBreakMinutes
                                )
                                prefs.saveTimerSnapshot(
                                    snapshot.copy(
                                        phase = phase,
                                        totalDurationSeconds = secs,
                                        remainingSeconds = secs,
                                        isRunning = false,
                                        endTimestampMillis = 0L
                                    )
                                )
                            }
                        },
                        label = {
                            Text(
                                when (phase) {
                                    TimerPhase.FOCUS -> "Focus"
                                    TimerPhase.SHORT_BREAK -> "Short Break"
                                    TimerPhase.LONG_BREAK -> "Long Break"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Glowing Circular Countdown
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(278.dp)
                        .scale(glowScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(ElectricPurple.copy(alpha = 0.28f), Lavender.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                )
                AnimatedProgressRing(
                    progress = displayProgress,
                    size = 248.dp,
                    strokeWidth = 14.dp,
                    gradientColors = listOf(PrimaryPurple, ElectricPurple, PinkAccent, MintAccent)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassPill(tint = PrimaryPurple) {
                            Text(snapshot.phase.label, style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = DateTimeUtils.formatCountdown(displayRemaining),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = snapshot.subject,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Transport controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            stopService()
                            val secs = TimerEngine.durationFor(
                                snapshot.phase,
                                settings.pomodoroMinutes,
                                settings.shortBreakMinutes,
                                settings.longBreakMinutes
                            )
                            prefs.saveTimerSnapshot(
                                snapshot.copy(totalDurationSeconds = secs, remainingSeconds = secs, isRunning = false, endTimestampMillis = 0L)
                            )
                        }
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                ) {
                    Icon(Icons.Outlined.Replay, contentDescription = "Reset", tint = PrimaryPurple)
                }

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(PrimaryPurple, ElectricPurple)))
                        .clickable {
                            scope.launch {
                                val now = System.currentTimeMillis()
                                if (snapshot.isRunning) {
                                    prefs.saveTimerSnapshot(TimerEngine.pause(snapshot, now))
                                    stopService()
                                } else {
                                    prefs.saveTimerSnapshot(TimerEngine.start(snapshot, now))
                                    startService()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (snapshot.isRunning) "Pause" else "Start",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            stopService()
                            val next = TimerEngine.advancePhase(
                                snapshot,
                                settings.pomodoroMinutes,
                                settings.shortBreakMinutes,
                                settings.longBreakMinutes
                            )
                            prefs.saveTimerSnapshot(next)
                        }
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                ) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Skip phase", tint = PrimaryPurple)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick ambient sound toggle
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(FocuslyIcons.Music, contentDescription = null, tint = PrimaryPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Ambient Sound", style = MaterialTheme.typography.titleSmall)
                            Text(
                                playback.currentTrack?.title ?: "Tap a soundscape to focus calmly",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = {
                        if (playback.isPlaying) {
                            audioController.togglePlayPause()
                        } else {
                            tracks.firstOrNull()?.let { audioController.playTrack(it, tracks) }
                        }
                    }) {
                        Text(if (playback.isPlaying) "Pause" else "Play Rain", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }

    if (showCustomize) {
        var subject by remember { mutableStateOf(snapshot.subject) }
        var focusMin by remember { mutableStateOf(settings.pomodoroMinutes.toString()) }
        var shortMin by remember { mutableStateOf(settings.shortBreakMinutes.toString()) }
        var longMin by remember { mutableStateOf(settings.longBreakMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomize = false },
            title = { Text("Customize Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject / Session Label")
                    FocuslyTextField(value = focusMin, onValueChange = { focusMin = it.filter(Char::isDigit) }, label = "Focus (minutes)")
                    FocuslyTextField(value = shortMin, onValueChange = { shortMin = it.filter(Char::isDigit) }, label = "Short Break (minutes)")
                    FocuslyTextField(value = longMin, onValueChange = { longMin = it.filter(Char::isDigit) }, label = "Long Break (minutes)")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val f = focusMin.toIntOrNull()?.coerceIn(1, 180) ?: 25
                    val s = shortMin.toIntOrNull()?.coerceIn(1, 60) ?: 5
                    val l = longMin.toIntOrNull()?.coerceIn(1, 90) ?: 15
                    scope.launch {
                        prefs.updateTimerDurations(f, s, l, settings.autoStartBreaks)
                        val secs = TimerEngine.durationFor(snapshot.phase, f, s, l)
                        prefs.saveTimerSnapshot(
                            snapshot.copy(
                                subject = subject.ifBlank { "General Study" },
                                totalDurationSeconds = secs,
                                remainingSeconds = secs,
                                isRunning = false,
                                endTimestampMillis = 0L
                            )
                        )
                        showCustomize = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCustomize = false }) { Text("Cancel") } }
        )
    }
}
