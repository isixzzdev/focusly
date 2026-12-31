package com.focusly.app.ui.screens.home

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.repository.AuthRepository
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.AnalyticsEngine
import com.focusly.app.domain.engine.PlantEngine
import com.focusly.app.domain.model.OfflineMotivations
import com.focusly.app.domain.model.TaskPriority
import com.focusly.app.ui.components.AnimatedProgressRing
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.components.GradientHeroCard
import com.focusly.app.ui.components.VirtualPlantView
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.BlueAccent
import com.focusly.app.ui.theme.BlueAccentDeep
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeScreen(
    authRepository: AuthRepository,
    studyRepository: StudyRepository,
    onNavigate: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val user by authRepository.activeUser.collectAsStateWithLifecycle(initialValue = null)
    val tasks by studyRepository.tasks.collectAsStateWithLifecycle(initialValue = emptyList())
    val sessions by studyRepository.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val decks by studyRepository.decks.collectAsStateWithLifecycle(initialValue = emptyList())
    val notes by studyRepository.notes.collectAsStateWithLifecycle(initialValue = emptyList())
    val exams by studyRepository.exams.collectAsStateWithLifecycle(initialValue = emptyList())

    val todayStart = remember { DateTimeUtils.startOfDayMillis() }
    val weekStart = remember { DateTimeUtils.startOfDayMillis(LocalDate.now().minusDays(6)) }

    val focusSessions = remember(sessions) { sessions.filter { it.phaseType == "FOCUS" } }
    val todayMinutes = remember(focusSessions) {
        focusSessions.filter { it.completedAtMillis >= todayStart }.sumOf { it.durationMinutes }
    }
    val weekMinutes = remember(focusSessions) {
        focusSessions.filter { it.completedAtMillis >= weekStart }.sumOf { it.durationMinutes }
    }
    val streak = remember(focusSessions) {
        val dates = focusSessions.map { DateTimeUtils.toLocalDate(it.completedAtMillis) }.toSet()
        AnalyticsEngine.computeStreakDays(dates)
    }

    val completedTasks = tasks.count { it.isCompleted }
    val totalTasks = tasks.size
    val taskProgress = if (totalTasks == 0) {
        val target = (user?.dailyTargetMinutes ?: 120).coerceAtLeast(15)
        (todayMinutes.toFloat() / target).coerceIn(0f, 1f)
    } else {
        completedTasks.toFloat() / totalTasks.toFloat()
    }

    val plantProgress = remember(user?.totalXp) { PlantEngine.calculateProgress(user?.totalXp ?: 0) }
    val dailyQuote = remember {
        OfflineMotivations.quotes[LocalDate.now().dayOfYear % OfflineMotivations.quotes.size]
    }
    val displayName = user?.fullName?.split(" ")?.firstOrNull().orEmpty().ifBlank { "Friend" }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(PrimaryPurple, PinkAccent)))
                        .clickable { onNavigate("profile") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.first().uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${DateTimeUtils.greetingForNow()}, $displayName!",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Today's Focus · ${DateTimeUtils.formatDate(System.currentTimeMillis())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onNavigate("tools") },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                ) {
                    Icon(FocuslyIcons.Search, contentDescription = "Smart search", tint = PrimaryPurple)
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = { onNavigate("achievements") },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                ) {
                    Icon(FocuslyIcons.Bell, contentDescription = "Achievements and updates", tint = PrimaryPurple)
                }
            }

            // A. Daily Progress Hero + Virtual Study Plant
            GradientHeroCard(onClick = { onNavigate("achievements") }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Progress",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${(taskProgress * 100).toInt()}% Complete",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (totalTasks > 0) "$completedTasks of $totalTasks goals finished"
                            else "$todayMinutes / ${user?.dailyTargetMinutes ?: 120} min focused",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassPill(tint = Color.White) {
                                Text(
                                    text = "${plantProgress.stage.title} · ${plantProgress.totalXp} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    VirtualPlantView(
                        stage = plantProgress.stage.stageNumber,
                        environmentTheme = user?.plantTheme ?: "LAVENDER",
                        size = 112.dp
                    )
                }
            }

            // B. Focus Statistics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard("Today", DateTimeUtils.formatDurationMinutes(todayMinutes), PrimaryPurple, Modifier.weight(1f)) { onNavigate("analytics") }
                StatMiniCard("Week", DateTimeUtils.formatDurationMinutes(weekMinutes), BlueAccentDeep, Modifier.weight(1f)) { onNavigate("analytics") }
                StatMiniCard("Sessions", "${focusSessions.size}", PinkAccentDeep, Modifier.weight(1f)) { onNavigate("timer") }
                StatMiniCard("Streak", "${streak}d", MintAccentDeep, Modifier.weight(1f)) { onNavigate("achievements") }
            }

            // D. Quick Actions
            Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile("Ask AI", FocuslyIcons.Sparkles, PrimaryPurple) { onNavigate("ai") }
                QuickActionTile("Flashcards", FocuslyIcons.Cards, PinkAccentDeep) { onNavigate("flashcards") }
                QuickActionTile("Focus Timer", FocuslyIcons.Timer, ElectricPurple) { onNavigate("timer") }
                QuickActionTile("Notes", FocuslyIcons.Note, BlueAccentDeep) { onNavigate("notes") }
                QuickActionTile("Quiz", FocuslyIcons.Quiz, MintAccentDeep) { onNavigate("quizzes") }
                QuickActionTile("Music", FocuslyIcons.Music, PrimaryPurple) { onNavigate("music") }
                QuickActionTile("Planner", FocuslyIcons.Calendar, BlueAccentDeep) { onNavigate("planner") }
                QuickActionTile("Exams", FocuslyIcons.GraduationCap, PinkAccentDeep) { onNavigate("exams") }
            }

            // C. Today's Tasks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "See Planner",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryPurple,
                    modifier = Modifier.clickable { onNavigate("planner") }
                )
            }
            if (tasks.isEmpty()) {
                GlassCard(onClick = { onNavigate("planner") }) {
                    Text("No study tasks yet", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Tap here to add your first task or generate a smart study timetable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                tasks.take(4).forEach { task ->
                    val priorityColor = when (TaskPriority.fromLevel(task.priorityLevel)) {
                        TaskPriority.HIGH -> PinkAccentDeep
                        TaskPriority.MEDIUM -> PrimaryPurple
                        TaskPriority.LOW -> MintAccentDeep
                    }
                    GlassCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.isCompleted,
                                onCheckedChange = { scope.launch { studyRepository.toggleTask(task) } },
                                colors = CheckboxDefaults.colors(checkedColor = PrimaryPurple)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                )
                                Text(
                                    text = "${task.subject} · ${task.estimatedMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlassPill(tint = priorityColor) {
                                Text(
                                    TaskPriority.fromLevel(task.priorityLevel).label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = priorityColor
                                )
                            }
                        }
                    }
                }
            }

            // E. Continue Learning
            Text("Continue Learning", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("notes") }
                ) {
                    Icon(FocuslyIcons.Note, contentDescription = null, tint = PrimaryPurple)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = notes.firstOrNull()?.title ?: "Start a Note",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${notes.size} saved notes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("flashcards") }
                ) {
                    Icon(FocuslyIcons.Cards, contentDescription = null, tint = PinkAccentDeep)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = decks.firstOrNull()?.title ?: "Create a Deck",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${decks.size} decks ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // F. Daily Motivation (clearly labelled offline collection)
            GlassCard(glowColor = PinkAccent.copy(alpha = 0.28f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(FocuslyIcons.Sparkles, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(18.dp))
                    Text("Daily Motivation · Offline Library", style = MaterialTheme.typography.labelMedium, color = PrimaryPurple)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\"${dailyQuote.quote}\"",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }

            // G. Upcoming Exams
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Upcoming Exams", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Manage",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryPurple,
                    modifier = Modifier.clickable { onNavigate("exams") }
                )
            }
            if (exams.isEmpty()) {
                GlassCard(onClick = { onNavigate("exams") }) {
                    Text(
                        "Add exam dates to unlock live countdowns and syllabus progress tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                exams.take(3).forEach { exam ->
                    val days = DateTimeUtils.daysUntil(exam.examDateMillis)
                    GlassCard(onClick = { onNavigate("exams") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedProgressRing(
                                progress = (1f - (days.coerceIn(0, 30) / 30f)),
                                size = 54.dp,
                                strokeWidth = 5.dp,
                                gradientColors = listOf(PrimaryPurple, PinkAccent)
                            ) {
                                Text(
                                    text = if (days < 0) "Done" else "${days}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(exam.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${exam.subject} · ${DateTimeUtils.formatDate(exam.examDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.width(96.dp),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
