package com.focusly.app.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.AnalyticsEngine
import com.focusly.app.domain.engine.SessionPoint
import com.focusly.app.ui.components.AnimatedBarChart
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.BarDatum
import com.focusly.app.ui.components.EmptyStateCard
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.HorizontalMetricBar
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.BlueAccentDeep
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import java.time.LocalDate

@Composable
fun AnalyticsScreen(
    studyRepository: StudyRepository,
    onBack: () -> Unit
) {
    val sessions by studyRepository.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val tasks by studyRepository.tasks.collectAsStateWithLifecycle(initialValue = emptyList())
    val cards by studyRepository.allCards.collectAsStateWithLifecycle(initialValue = emptyList())
    val quizResults by studyRepository.quizResults.collectAsStateWithLifecycle(initialValue = emptyList())

    var rangeDays by remember { mutableStateOf(7) } // 7, 30, 3650

    val focusSessions = remember(sessions, rangeDays) {
        val cutoff = DateTimeUtils.startOfDayMillis(LocalDate.now().minusDays((rangeDays - 1).toLong()))
        sessions.filter { it.phaseType == "FOCUS" && (rangeDays > 365 || it.completedAtMillis >= cutoff) }
    }

    val totalMinutes = focusSessions.sumOf { it.durationMinutes }
    val allDates = remember(sessions) {
        sessions.filter { it.phaseType == "FOCUS" }.map { DateTimeUtils.toLocalDate(it.completedAtMillis) }.toSet()
    }
    val streak = remember(allDates) { AnalyticsEngine.computeStreakDays(allDates) }
    val totalReviews = cards.sumOf { it.totalReviews }
    val avgQuiz = if (quizResults.isEmpty()) null else quizResults.map { it.percentage }.average().toInt()

    val last7Data = remember(sessions) {
        (6 downTo 0).map { offset ->
            val date = LocalDate.now().minusDays(offset.toLong())
            val mins = sessions
                .filter { it.phaseType == "FOCUS" && DateTimeUtils.toLocalDate(it.completedAtMillis) == date }
                .sumOf { it.durationMinutes }
            BarDatum(DateTimeUtils.formatShortDay(date), mins.toFloat(), PrimaryPurple)
        }
    }

    val subjectBreakdown = remember(focusSessions) {
        AnalyticsEngine.subjectMinutesBreakdown(
            focusSessions.map { SessionPoint(it.completedAtMillis, it.durationMinutes, it.subject) }
        )
    }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = "Analytics & Progress",
                subtitle = "100% real data from your recorded study history",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7 to "7 Days", 30 to "30 Days", 3650 to "All Time").forEach { (days, label) ->
                            FilterChip(
                                selected = rangeDays == days,
                                onClick = { rangeDays = days },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryPurple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile("Study Time", DateTimeUtils.formatDurationMinutes(totalMinutes), PrimaryPurple, Modifier.weight(1f))
                        MetricTile("Streak", "$streak days", MintAccentDeep, Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile("Sessions", "${focusSessions.size}", BlueAccentDeep, Modifier.weight(1f))
                        MetricTile("Cards Reviewed", "$totalReviews", PinkAccentDeep, Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile("Tasks Done", "${tasks.count { it.isCompleted }}/${tasks.size}", PrimaryPurple, Modifier.weight(1f))
                        MetricTile("Quiz Avg", avgQuiz?.let { "$it%" } ?: "—", MintAccentDeep, Modifier.weight(1f))
                    }
                }

                item {
                    GlassCard {
                        Text("Last 7 Days Focus Minutes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        AnimatedBarChart(data = last7Data)
                    }
                }

                item {
                    if (subjectBreakdown.isEmpty()) {
                        EmptyStateCard(
                            icon = FocuslyIcons.Analytics,
                            title = "No study sessions recorded yet",
                            description = "Complete a Pomodoro focus session to watch your real charts and subject insights come alive."
                        )
                    } else {
                        GlassCard {
                            Text("Subject Productivity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            val maxMins = (subjectBreakdown.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                            subjectBreakdown.forEach { (subj, mins) ->
                                HorizontalMetricBar(
                                    label = subj,
                                    valueText = DateTimeUtils.formatDurationMinutes(mins),
                                    progress = mins.toFloat() / maxMins.toFloat()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = tint)
    }
}
