package com.focusly.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusly.app.data.local.UserSettings
import com.focusly.app.di.AppContainer
import com.focusly.app.ui.components.FocuslyBottomBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.screens.achievements.AchievementsScreen
import com.focusly.app.ui.screens.ai.AiTutorScreen
import com.focusly.app.ui.screens.analytics.AnalyticsScreen
import com.focusly.app.ui.screens.auth.AuthScreen
import com.focusly.app.ui.screens.exams.ExamPrepScreen
import com.focusly.app.ui.screens.flashcards.FlashcardsScreen
import com.focusly.app.ui.screens.home.HomeScreen
import com.focusly.app.ui.screens.music.MusicScreen
import com.focusly.app.ui.screens.notes.NotesScreen
import com.focusly.app.ui.screens.onboarding.OnboardingPreferences
import com.focusly.app.ui.screens.onboarding.OnboardingScreen
import com.focusly.app.ui.screens.planner.PlannerScreen
import com.focusly.app.ui.screens.profile.ProfileSettingsScreen
import com.focusly.app.ui.screens.quizzes.QuizzesScreen
import com.focusly.app.ui.screens.splash.SplashScreen
import com.focusly.app.ui.screens.timer.TimerScreen
import com.focusly.app.ui.screens.tools.SmartToolsScreen
import com.focusly.app.ui.theme.BlueAccentDeep
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple

@Composable
fun FocuslyRoot(
    container: AppContainer,
    settings: UserSettings
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "splash"

    var pendingOnboardingPrefs by remember { mutableStateOf<OnboardingPreferences?>(null) }
    var showQuickCreate by remember { mutableStateOf(false) }

    val primaryTabs = setOf("home", "timer", "ai", "profile")
    val showBottomBar = currentRoute in primaryTabs

    fun navigateTo(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
            if (route in primaryTabs) {
                popUpTo("home") { saveState = true }
                restoreState = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "splash",
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
        ) {
            composable("splash") {
                SplashScreen(
                    onReady = {
                        val dest = when {
                            !settings.onboardingCompleted -> "onboarding"
                            settings.activeUserId > 0L -> "home"
                            else -> "auth"
                        }
                        navController.navigate(dest) {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                )
            }

            composable("onboarding") {
                OnboardingScreen(
                    onFinished = { prefs ->
                        pendingOnboardingPrefs = prefs
                        navController.navigate("auth") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                )
            }

            composable("auth") {
                AuthScreen(
                    authRepository = container.authRepository,
                    pendingPrefs = pendingOnboardingPrefs,
                    onAuthenticated = {
                        navController.navigate("home") {
                            popUpTo("auth") { inclusive = true }
                        }
                    }
                )
            }

            composable("home") {
                HomeScreen(
                    authRepository = container.authRepository,
                    studyRepository = container.studyRepository,
                    onNavigate = ::navigateTo
                )
            }

            composable("timer") {
                TimerScreen(
                    prefs = container.preferencesManager,
                    studyRepository = container.studyRepository,
                    musicRepository = container.musicRepository,
                    audioController = container.audioController,
                    settings = settings
                )
            }

            composable("ai") {
                AiTutorScreen(
                    aiRepository = container.aiRepository,
                    onOpenSettings = { navigateTo("profile") }
                )
            }

            composable("profile") {
                ProfileSettingsScreen(
                    authRepository = container.authRepository,
                    studyRepository = container.studyRepository,
                    prefs = container.preferencesManager,
                    settings = settings,
                    onLoggedOut = {
                        navController.navigate("auth") {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onNavigate = ::navigateTo
                )
            }

            composable("flashcards") {
                FlashcardsScreen(
                    studyRepository = container.studyRepository,
                    aiRepository = container.aiRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("planner") {
                PlannerScreen(
                    studyRepository = container.studyRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("notes") {
                NotesScreen(
                    studyRepository = container.studyRepository,
                    aiRepository = container.aiRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("quizzes") {
                QuizzesScreen(
                    studyRepository = container.studyRepository,
                    aiRepository = container.aiRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("music") {
                MusicScreen(
                    musicRepository = container.musicRepository,
                    audioController = container.audioController,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("analytics") {
                AnalyticsScreen(
                    studyRepository = container.studyRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("achievements") {
                AchievementsScreen(
                    authRepository = container.authRepository,
                    studyRepository = container.studyRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("exams") {
                ExamPrepScreen(
                    studyRepository = container.studyRepository,
                    aiRepository = container.aiRepository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("tools") {
                SmartToolsScreen(
                    studyRepository = container.studyRepository,
                    aiRepository = container.aiRepository,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (showBottomBar) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                FocuslyBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = ::navigateTo,
                    onCreateClick = { showQuickCreate = true }
                )
            }
        }
    }

    if (showQuickCreate) {
        ModalBottomSheet(onDismissRequest = { showQuickCreate = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Quick Create", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Jump directly into any FOCUSLY study tool", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                QuickSheetRow("Create Study Note", "Markdown notebook with AI summarize", FocuslyIcons.Note, PrimaryPurple) {
                    showQuickCreate = false; navigateTo("notes")
                }
                QuickSheetRow("Flashcard Deck", "3D flip review with SM-2 repetition", FocuslyIcons.Cards, PinkAccentDeep) {
                    showQuickCreate = false; navigateTo("flashcards")
                }
                QuickSheetRow("Generate Quiz", "From flashcards or Focus AI", FocuslyIcons.Quiz, MintAccentDeep) {
                    showQuickCreate = false; navigateTo("quizzes")
                }
                QuickSheetRow("Study Plan / Task", "Daily schedule & exam countdowns", FocuslyIcons.Calendar, BlueAccentDeep) {
                    showQuickCreate = false; navigateTo("planner")
                }
                QuickSheetRow("Focus Music", "Rain, brown noise & backend downloads", FocuslyIcons.Music, PrimaryPurple) {
                    showQuickCreate = false; navigateTo("music")
                }
                QuickSheetRow("Smart Tools & OCR", "Scan textbooks & global search", FocuslyIcons.Camera, MintAccentDeep) {
                    showQuickCreate = false; navigateTo("tools")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun QuickSheetRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
