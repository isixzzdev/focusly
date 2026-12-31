package com.focusly.app.ui.screens.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.StudyPlanEntity
import com.focusly.app.data.local.TaskEntity
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.PlannerInput
import com.focusly.app.domain.engine.StudyPlanEngine
import com.focusly.app.domain.model.TaskPriority
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.EmptyStateCard
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun PlannerScreen(
    studyRepository: StudyRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tasks by studyRepository.tasks.collectAsStateWithLifecycle(initialValue = emptyList())
    val exams by studyRepository.exams.collectAsStateWithLifecycle(initialValue = emptyList())

    var viewMode by remember { mutableStateOf("DAILY") } // DAILY, WEEKLY, MONTHLY
    var showAddTask by remember { mutableStateOf(false) }
    var showGenerator by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val filteredTasks = remember(tasks, viewMode) {
        when (viewMode) {
            "DAILY" -> tasks.filter { DateTimeUtils.toLocalDate(it.dueDateMillis) <= today }
            "WEEKLY" -> tasks.filter {
                val d = DateTimeUtils.toLocalDate(it.dueDateMillis)
                !d.isAfter(today.plusDays(7))
            }
            else -> tasks
        }
    }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = "Study Planner",
                subtitle = "${tasks.count { !it.isCompleted }} pending · ${exams.size} upcoming exams",
                onBack = onBack
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "All / Month").forEach { (id, label) ->
                    FilterChip(
                        selected = viewMode == id,
                        onClick = { viewMode = id },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FocuslyPrimaryButton(
                            text = "Add Task",
                            icon = FocuslyIcons.Plus,
                            modifier = Modifier.weight(1f),
                            onClick = { showAddTask = true }
                        )
                        OutlinedButton(
                            onClick = { showGenerator = true },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Smart Plan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = FocuslyIcons.Calendar,
                            title = "Your timetable is clear",
                            description = "Add a study task or tap Smart Plan to automatically build a balanced schedule weighted toward your weak subjects.",
                            actionText = "Generate Smart Plan",
                            onAction = { showGenerator = true }
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        val pColor = when (TaskPriority.fromLevel(task.priorityLevel)) {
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
                                        text = "${task.subject} · ${task.estimatedMinutes}m · ${DateTimeUtils.formatDate(task.dueDateMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                GlassPill(tint = pColor) {
                                    Text(TaskPriority.fromLevel(task.priorityLevel).label, style = MaterialTheme.typography.labelSmall, color = pColor)
                                }
                                IconButton(onClick = { scope.launch { studyRepository.postponeTask(task, 1) } }) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = "Postpone 1 day", tint = PrimaryPurple)
                                }
                                IconButton(onClick = { scope.launch { studyRepository.deleteTask(task) } }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTask) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("45") }
        var priority by remember { mutableStateOf(2) }
        AlertDialog(
            onDismissRequest = { showAddTask = false },
            title = { Text("New Study Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = title, onValueChange = { title = it }, label = "Task name")
                    FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject")
                    FocuslyTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = "Estimated minutes")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p.level,
                                onClick = { priority = p.level },
                                label = { Text(p.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        scope.launch {
                            studyRepository.addTask(subject.ifBlank { "General" }, title, mins.toIntOrNull() ?: 30, priority)
                            showAddTask = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddTask = false }) { Text("Cancel") } }
        )
    }

    if (showGenerator) {
        var subjectsCsv by remember { mutableStateOf("Mathematics, Physics, English") }
        var weakCsv by remember { mutableStateOf("Physics") }
        var dailyHours by remember { mutableStateOf("2.5") }
        var days by remember { mutableStateOf("7") }
        AlertDialog(
            onDismissRequest = { showGenerator = false },
            title = { Text("Smart Timetable Generator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = subjectsCsv, onValueChange = { subjectsCsv = it }, label = "Subjects (comma separated)")
                    FocuslyTextField(value = weakCsv, onValueChange = { weakCsv = it }, label = "Weak subjects (extra priority)")
                    FocuslyTextField(value = dailyHours, onValueChange = { dailyHours = it }, label = "Available hours per day")
                    FocuslyTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = "Days to schedule")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val subjects = subjectsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        val weak = weakCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                        val hours = dailyHours.toFloatOrNull()?.coerceIn(0.5f, 10f) ?: 2f
                        val planDays = days.toIntOrNull()?.coerceIn(1, 21) ?: 7
                        val slots = StudyPlanEngine.generateSchedule(
                            PlannerInput(subjects, weak, hours, LocalDate.now(), exams.firstOrNull()?.let { DateTimeUtils.toLocalDate(it.examDateMillis) }),
                            daysToPlan = planDays
                        )
                        studyRepository.saveStudyPlan(
                            StudyPlanEntity(
                                name = "Plan (${subjects.size} subjects)",
                                subjectsCsv = subjectsCsv,
                                weakSubjectsCsv = weakCsv,
                                dailyHours = hours
                            )
                        )
                        studyRepository.addTasksBulk(
                            slots.map {
                                TaskEntity(
                                    subject = it.subject,
                                    title = it.title,
                                    estimatedMinutes = it.durationMinutes,
                                    priorityLevel = it.priority.level,
                                    dueDateMillis = DateTimeUtils.startOfDayMillis(it.date) + 9 * 3600_000L
                                )
                            }
                        )
                        showGenerator = false
                    }
                }) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showGenerator = false }) { Text("Cancel") } }
        )
    }
}
