package com.focusly.app.ui.screens.exams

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AiResponseOutcome
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.model.AiLearningMode
import com.focusly.app.ui.components.AnimatedProgressRing
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.EmptyStateCard
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ExamPrepScreen(
    studyRepository: StudyRepository,
    aiRepository: AiRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val exams by studyRepository.exams.collectAsStateWithLifecycle(initialValue = emptyList())
    val chapters by studyRepository.allChapters.collectAsStateWithLifecycle(initialValue = emptyList())

    var showAddExam by remember { mutableStateOf(false) }
    var chapterExamId by remember { mutableStateOf<Long?>(null) }
    var aiAdvice by remember { mutableStateOf<String?>(null) }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = "Exam Preparation",
                subtitle = "Syllabus tracking, countdowns & revision advice",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FocuslyPrimaryButton(
                        text = "Add Exam",
                        icon = FocuslyIcons.Plus,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showAddExam = true }
                    )
                }

                aiAdvice?.let { tip ->
                    item {
                        GlassCard {
                            Text("Revision Strategy", style = MaterialTheme.typography.titleSmall, color = PrimaryPurple)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (exams.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = FocuslyIcons.GraduationCap,
                            title = "No exams added yet",
                            description = "Add your upcoming exams and syllabus chapters to track completion and get AI revision guidance."
                        )
                    }
                } else {
                    items(exams, key = { it.id }) { exam ->
                        val examChapters = chapters.filter { it.examId == exam.id }
                        val done = examChapters.count { it.isCompleted }
                        val total = examChapters.size
                        val pct = if (total == 0) 0f else done.toFloat() / total.toFloat()
                        val daysLeft = DateTimeUtils.daysUntil(exam.examDateMillis)

                        GlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedProgressRing(
                                    progress = pct,
                                    size = 64.dp,
                                    strokeWidth = 6.dp,
                                    gradientColors = listOf(PrimaryPurple, PinkAccent)
                                ) {
                                    Text("${(pct * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exam.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${exam.subject} · ${if (daysLeft < 0) "Completed" else "$daysLeft days left"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PrimaryPurple
                                    )
                                    Text(
                                        "$done / $total chapters completed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { scope.launch { studyRepository.deleteExam(exam) } }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete exam")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth(), color = MintAccentDeep)
                            Spacer(modifier = Modifier.height(8.dp))

                            examChapters.forEach { ch ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = ch.isCompleted,
                                        onCheckedChange = { scope.launch { studyRepository.toggleChapter(ch) } },
                                        colors = CheckboxDefaults.colors(checkedColor = MintAccentDeep)
                                    )
                                    Text(ch.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    IconButton(onClick = { scope.launch { studyRepository.deleteChapter(ch) } }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove chapter")
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { chapterExamId = exam.id }, modifier = Modifier.weight(1f)) {
                                    Text("+ Chapter")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val pending = examChapters.filter { !it.isCompleted }.map { it.title }
                                        scope.launch {
                                            aiAdvice = "Analyzing remaining syllabus..."
                                            val prompt = "My exam '${exam.name}' (${exam.subject}) is in $daysLeft days. Pending chapters: ${pending.joinToString(", ").ifBlank { "None listed yet" }}. Give me a crisp daily revision recommendation."
                                            when (val res = aiRepository.generateResponse(prompt, AiLearningMode.EXAM)) {
                                                is AiResponseOutcome.Success -> aiAdvice = res.text
                                                is AiResponseOutcome.NotConfigured -> aiAdvice = res.reason
                                                is AiResponseOutcome.Error -> aiAdvice = res.message
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                                    Text("AI Advice")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExam) {
        var name by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var daysFromNow by remember { mutableStateOf("21") }
        AlertDialog(
            onDismissRequest = { showAddExam = false },
            title = { Text("Add Upcoming Exam") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = name, onValueChange = { name = it }, label = "Exam Name")
                    FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject")
                    FocuslyTextField(value = daysFromNow, onValueChange = { daysFromNow = it.filter(Char::isDigit) }, label = "Days until exam")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        val d = daysFromNow.toLongOrNull()?.coerceIn(0, 730) ?: 14L
                        val targetMillis = DateTimeUtils.startOfDayMillis(LocalDate.now().plusDays(d))
                        scope.launch {
                            studyRepository.addExam(name, subject.ifBlank { "General" }, targetMillis)
                            showAddExam = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddExam = false }) { Text("Cancel") } }
        )
    }

    chapterExamId?.let { eid ->
        var chTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { chapterExamId = null },
            title = { Text("Add Syllabus Chapter") },
            text = {
                FocuslyTextField(value = chTitle, onValueChange = { chTitle = it }, label = "Chapter / topic name")
            },
            confirmButton = {
                TextButton(onClick = {
                    if (chTitle.isNotBlank()) {
                        scope.launch {
                            studyRepository.addChapter(eid, chTitle)
                            chapterExamId = null
                        }
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { chapterExamId = null }) { Text("Cancel") } }
        )
    }
}
