package com.focusly.app.ui.screens.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.PreferencesManager
import com.focusly.app.data.local.UserSettings
import com.focusly.app.data.repository.AuthRepository
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.AnalyticsEngine
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch

@Composable
fun ProfileSettingsScreen(
    authRepository: AuthRepository,
    studyRepository: StudyRepository,
    prefs: PreferencesManager,
    settings: UserSettings,
    onLoggedOut: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user by authRepository.activeUser.collectAsStateWithLifecycle(initialValue = null)
    val sessions by studyRepository.sessions.collectAsStateWithLifecycle(initialValue = emptyList())

    val streak = remember(sessions) {
        val dates = sessions.filter { it.phaseType == "FOCUS" }.map { DateTimeUtils.toLocalDate(it.completedAtMillis) }.toSet()
        AnalyticsEngine.computeStreakDays(dates)
    }

    var backendUrlInput by remember(settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }
    var geminiKeyInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryPurple, PinkAccent))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (user?.fullName?.firstOrNull() ?: 'S').uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user?.fullName ?: "Student", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                user?.email ?: "Local Guest Mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GlassPill(tint = PrimaryPurple) {
                                    Text("${user?.totalXp ?: 0} XP", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                                }
                                GlassPill(tint = MintAccentDeep) {
                                    Text("${streak}d streak", style = MaterialTheme.typography.labelSmall, color = MintAccentDeep)
                                }
                                if (user?.isGuest == true) {
                                    GlassPill(tint = PrimaryPurple) {
                                        Text("Guest Mode", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "${user?.academicLevel ?: "Student"} · ${user?.subjectsCsv.orEmpty().ifBlank { "All subjects" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Secondary hub shortcuts
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onNavigate("analytics") }, modifier = Modifier.weight(1f)) { Text("Analytics") }
                    OutlinedButton(onClick = { onNavigate("achievements") }, modifier = Modifier.weight(1f)) { Text("Plant & Badges") }
                    OutlinedButton(onClick = { onNavigate("tools") }, modifier = Modifier.weight(1f)) { Text("Tools") }
                }
            }

            // Appearance Theme
            item {
                GlassCard {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LIGHT" to "Light", "DARK" to "Dark", "SYSTEM" to "System").forEach { (id, label) ->
                            FilterChip(
                                selected = settings.themeMode == id,
                                onClick = { scope.launch { prefs.updateTheme(id) } },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryPurple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // Language & Preferences
            item {
                GlassCard {
                    Text("Study Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("English", "සිංහල").forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { scope.launch { prefs.updateLanguage(lang) } },
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryPurple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notifications & gentle reminders", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { scope.launch { prefs.updateNotifications(it) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = PrimaryPurple)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-start breaks after focus", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.autoStartBreaks,
                            onCheckedChange = {
                                scope.launch {
                                    prefs.updateTimerDurations(settings.pomodoroMinutes, settings.shortBreakMinutes, settings.longBreakMinutes, it)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = PrimaryPurple)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Privacy-safe idle focus tracking", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.distractionTrackingEnabled,
                            onCheckedChange = { scope.launch { prefs.updateDistractionTracking(it) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = PrimaryPurple)
                        )
                    }
                }
            }

            // AI & Backend Configuration (Encrypted locally with Android Keystore)
            item {
                GlassCard {
                    Text("AI & Backend Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "API keys are never hardcoded in the APK. Point to your FOCUSLY backend URL (recommended) or save a personal Gemini key encrypted inside Android Keystore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FocuslyTextField(
                        value = backendUrlInput,
                        onValueChange = { backendUrlInput = it },
                        label = "Backend URL (https://... or http://10.0.2.2:8787)"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FocuslyTextField(
                        value = geminiKeyInput,
                        onValueChange = { geminiKeyInput = it },
                        label = if (settings.hasPersonalGeminiKey) "Personal Gemini Key (saved encrypted — enter to replace)"
                        else "Personal Gemini Key (optional, encrypted locally)",
                        visualTransformation = PasswordVisualTransformation()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocuslyPrimaryButton(
                            text = "Save Config",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    prefs.updateBackendUrl(backendUrlInput)
                                    if (geminiKeyInput.isNotBlank()) {
                                        prefs.setPersonalGeminiKey(geminiKeyInput)
                                        geminiKeyInput = ""
                                    }
                                    statusMessage = "AI & backend settings saved securely."
                                }
                            }
                        )
                        if (settings.hasPersonalGeminiKey) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    prefs.setPersonalGeminiKey("")
                                    statusMessage = "Cleared personal Gemini key."
                                }
                            }) { Text("Clear Key") }
                        }
                    }
                    statusMessage?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MintAccentDeep)
                    }
                }
            }

            // Data Export & Account Management
            item {
                GlassCard {
                    Text("Privacy & Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val data = studyRepository.exportAllDataJson()
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("FOCUSLY Export", data))
                                    statusMessage = "Study data exported to clipboard as JSON."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Export Data") }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    authRepository.logout()
                                    onLoggedOut()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Log Out") }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Delete Local Account", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Account?") },
            text = { Text("This permanently removes your local profile credentials from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        authRepository.deleteActiveAccount()
                        confirmDelete = false
                        onLoggedOut()
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}
