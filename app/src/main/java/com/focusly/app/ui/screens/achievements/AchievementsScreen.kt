package com.focusly.app.ui.screens.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.repository.AuthRepository
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.AchievementEngine
import com.focusly.app.domain.engine.AnalyticsEngine
import com.focusly.app.domain.engine.PlantEngine
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.components.GradientHeroCard
import com.focusly.app.ui.components.VirtualPlantView
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch

@Composable
fun AchievementsScreen(
    authRepository: AuthRepository,
    studyRepository: StudyRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val user by authRepository.activeUser.collectAsStateWithLifecycle(initialValue = null)
    val sessions by studyRepository.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val notes by studyRepository.notes.collectAsStateWithLifecycle(initialValue = emptyList())
    val cards by studyRepository.allCards.collectAsStateWithLifecycle(initialValue = emptyList())
    val quizResults by studyRepository.quizResults.collectAsStateWithLifecycle(initialValue = emptyList())
    val unlocked by studyRepository.unlockedAchievements.collectAsStateWithLifecycle(initialValue = emptyList())

    val unlockedIds = remember(unlocked) { unlocked.map { it.id }.toSet() }
    val plant = remember(user?.totalXp) { PlantEngine.calculateProgress(user?.totalXp ?: 0) }
    val metrics = remember(sessions, notes, cards, quizResults) {
        val focus = sessions.filter { it.phaseType == "FOCUS" }
        val dates = focus.map { DateTimeUtils.toLocalDate(it.completedAtMillis) }.toSet()
        AchievementEngine.Metrics(
            totalFocusSessions = focus.size,
            hasEarlyBirdSession = focus.any { it.wasEarlyBird },
            currentStreakDays = AnalyticsEngine.computeStreakDays(dates),
            totalNotes = notes.size,
            totalFlashcardReviews = cards.sumOf { it.totalReviews },
            totalQuizzesCompleted = quizResults.size,
            totalStudyMinutes = focus.sumOf { it.durationMinutes }
        )
    }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = "Garden & Badges",
                subtitle = "Your plant only grows — resting is always okay",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GradientHeroCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            VirtualPlantView(
                                stage = plant.stage.stageNumber,
                                environmentTheme = user?.plantTheme ?: "LAVENDER",
                                size = 180.dp
                            )
                            Text(
                                text = "Stage ${plant.stage.stageNumber}: ${plant.stage.title}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = plant.stage.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { plant.stageFraction },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = MintAccent,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (plant.xpToNextStage == 0) "${plant.totalXp} XP · Max Stage Reached!"
                                else "${plant.totalXp} XP · ${plant.xpToNextStage} XP to next bloom",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Pot Environments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("LAVENDER" to 0, "MINT" to 150, "SAKURA" to 400, "STARLIGHT" to 900).forEach { (theme, reqXp) ->
                                val isUnlocked = theme in plant.unlockedThemes
                                val isSelected = (user?.plantTheme ?: "LAVENDER") == theme
                                GlassPill(
                                    tint = if (isSelected) PrimaryPurple else if (isUnlocked) MintAccentDeep else Lavender,
                                    modifier = Modifier.clickable(enabled = isUnlocked) {
                                        scope.launch { authRepository.updatePlantTheme(theme) }
                                    }
                                ) {
                                    Text(
                                        text = if (isUnlocked) theme.lowercase().replaceFirstChar(Char::uppercase) else "$reqXp XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) PrimaryPurple else if (isUnlocked) MintAccentDeep else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Achievements (${unlockedIds.size}/${AchievementEngine.catalog.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(AchievementEngine.catalog, key = { it.id }) { spec ->
                    val isUnlocked = spec.id in unlockedIds
                    val progress = AchievementEngine.progressFor(spec.id, metrics).coerceAtMost(spec.target)
                    val ratio = (progress.toFloat() / spec.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isUnlocked) MintAccent.copy(alpha = 0.4f) else Lavender.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isUnlocked) FocuslyIcons.Trophy else FocuslyIcons.Leaf,
                                    contentDescription = null,
                                    tint = if (isUnlocked) MintAccentDeep else PrimaryPurple
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(spec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("+${spec.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                                }
                                Text(spec.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                    color = if (isUnlocked) MintAccentDeep else PrimaryPurple
                                )
                                Text("$progress / ${spec.target}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
