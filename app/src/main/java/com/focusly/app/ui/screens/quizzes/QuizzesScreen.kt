package com.focusly.app.ui.screens.quizzes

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.QuizEntity
import com.focusly.app.data.local.QuizResultEntity
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AiResponseOutcome
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.engine.QuizEngine
import com.focusly.app.domain.engine.QuizEvaluation
import com.focusly.app.domain.engine.QuizQuestionData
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
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class SerializedQuestion(
    val id: String,
    val type: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
    val subject: String
)

@Composable
fun QuizzesScreen(
    studyRepository: StudyRepository,
    aiRepository: AiRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val json = remember { Json { ignoreUnknownKeys = true } }
    val quizzes by studyRepository.quizzes.collectAsStateWithLifecycle(initialValue = emptyList())
    val results by studyRepository.quizResults.collectAsStateWithLifecycle(initialValue = emptyList())
    val flashcards by studyRepository.allCards.collectAsStateWithLifecycle(initialValue = emptyList())

    var activeQuiz by remember { mutableStateOf<QuizEntity?>(null) }
    var activeEvaluation by remember { mutableStateOf<QuizEvaluation?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    AuroraBackground {
        if (activeQuiz != null) {
            val quiz = activeQuiz!!
            val questions = remember(quiz.id) {
                runCatching {
                    json.decodeFromString<List<SerializedQuestion>>(quiz.questionsJson).map {
                        QuizQuestionData(it.id, it.type, it.prompt, it.options, it.correctAnswer, it.explanation, it.subject)
                    }
                }.getOrDefault(emptyList())
            }
            var qIndex by remember(quiz.id) { mutableIntStateOf(0) }
            val answers = remember(quiz.id) { mutableStateMapOf<String, String>() }
            var elapsedSeconds by remember(quiz.id) { mutableIntStateOf(0) }

            LaunchedEffect(quiz.id, activeEvaluation) {
                while (activeEvaluation == null) {
                    delay(1000L)
                    elapsedSeconds++
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                FocuslyTopBar(
                    title = quiz.title,
                    subtitle = "${DateTimeUtils.formatCountdown(elapsedSeconds.toLong())} · ${questions.size} questions",
                    onBack = {
                        activeQuiz = null
                        activeEvaluation = null
                    }
                )

                val eval = activeEvaluation
                if (eval != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedProgressRing(
                            progress = eval.percentage / 100f,
                            size = 140.dp,
                            strokeWidth = 12.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${eval.percentage}%", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                                Text("${eval.score}/${eval.total}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (eval.weakSubjects.isNotEmpty()) {
                            GlassCard {
                                Text("Recommended Revision", style = MaterialTheme.typography.titleSmall, color = PinkAccentDeep)
                                Text(
                                    "Focus extra time on: ${eval.weakSubjects.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        questions.forEach { q ->
                            val isRight = q.id in eval.correctIds
                            GlassCard {
                                Text(q.prompt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isRight) "Correct: ${q.correctAnswer}" else "Expected: ${q.correctAnswer}",
                                    color = if (isRight) MintAccentDeep else PinkAccentDeep,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (q.explanation.isNotBlank()) {
                                    Text(q.explanation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        FocuslyPrimaryButton(
                            text = "Back to Quizzes",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                activeQuiz = null
                                activeEvaluation = null
                            }
                        )
                        Spacer(modifier = Modifier.height(60.dp))
                    }
                } else if (questions.isNotEmpty()) {
                    val q = questions[qIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (qIndex + 1).toFloat() / questions.size },
                            modifier = Modifier.fillMaxWidth(),
                            color = PrimaryPurple
                        )
                        Text("Question ${qIndex + 1} of ${questions.size} · ${q.type.replace("_", " ")}", style = MaterialTheme.typography.labelLarge)
                        GlassCard {
                            Text(q.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(14.dp))
                            if (q.options.isNotEmpty()) {
                                q.options.forEach { opt ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { answers[q.id] = opt }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = answers[q.id] == opt,
                                            onClick = { answers[q.id] = opt },
                                            colors = RadioButtonDefaults.colors(selectedColor = PrimaryPurple)
                                        )
                                        Text(opt, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            } else {
                                FocuslyTextField(
                                    value = answers[q.id].orEmpty(),
                                    onValueChange = { answers[q.id] = it },
                                    label = "Type your answer"
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(enabled = qIndex > 0, onClick = { qIndex-- }) { Text("Previous") }
                            if (qIndex < questions.lastIndex) {
                                FocuslyPrimaryButton(text = "Next", onClick = { qIndex++ })
                            } else {
                                FocuslyPrimaryButton(text = "Submit Quiz", onClick = {
                                    val result = QuizEngine.evaluate(questions, answers)
                                    activeEvaluation = result
                                    scope.launch {
                                        studyRepository.recordQuizResult(
                                            QuizResultEntity(
                                                quizId = quiz.id,
                                                quizTitle = quiz.title,
                                                subject = quiz.subject,
                                                score = result.score,
                                                totalQuestions = result.total,
                                                percentage = result.percentage,
                                                timeSpentSeconds = elapsedSeconds,
                                                weakSubjectsCsv = result.weakSubjects.joinToString(",")
                                            )
                                        )
                                    }
                                })
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                FocuslyTopBar(
                    title = "Quizzes",
                    subtitle = "${quizzes.size} saved · ${results.size} attempts recorded",
                    onBack = onBack
                )
                statusMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = PrimaryPurple, modifier = Modifier.padding(horizontal = 18.dp))
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            FocuslyPrimaryButton(
                                text = "AI Quiz",
                                icon = FocuslyIcons.Sparkles,
                                modifier = Modifier.weight(1f),
                                onClick = { showCreateDialog = true }
                            )
                            OutlinedButton(
                                onClick = {
                                    if (flashcards.size < 2) {
                                        statusMessage = "Add at least 2 flashcards first to build an instant review quiz."
                                    } else {
                                        scope.launch {
                                            val sampled = flashcards.shuffled().take(8)
                                            val built = sampled.mapIndexed { idx, card ->
                                                val distractors = flashcards.filter { it.id != card.id }.shuffled().take(3).map { it.answer }
                                                val opts = (distractors + card.answer).shuffled()
                                                SerializedQuestion("fc_$idx", "MCQ", card.question, opts, card.answer, card.explanation, card.subject.ifBlank { "General" })
                                            }
                                            studyRepository.saveQuiz("Flashcard Review Quiz", sampled.first().subject.ifBlank { "Mixed" }, json.encodeToString(built))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Text("From Flashcards", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (quizzes.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = FocuslyIcons.Quiz,
                                title = "No quizzes yet",
                                description = "Generate a quiz from your flashcards (100% offline) or via Focus AI when configured."
                            )
                        }
                    } else {
                        items(quizzes, key = { it.id }) { q ->
                            GlassCard(onClick = { activeQuiz = q }) {
                                Text(q.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${q.subject} · Tap to begin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryPurple
                                )
                            }
                        }
                    }

                    if (results.isNotEmpty()) {
                        item {
                            Text("Recent Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(results.take(5), key = { it.id }) { res ->
                            GlassCard(contentPadding = PaddingValues(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(res.quizTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(DateTimeUtils.formatDate(res.completedAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "${res.percentage}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (res.percentage >= 70) MintAccentDeep else PinkAccentDeep
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var topic by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("General") }
        var qType by remember { mutableStateOf("MCQ") }
        var msg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Generate AI Quiz") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = topic, onValueChange = { topic = it }, label = "Topic or paste notes", singleLine = false, maxLines = 3)
                    FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER").forEach { t ->
                            FilterChip(
                                selected = qType == t,
                                onClick = { qType = t },
                                label = { Text(t.replace("_", " "), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryPurple, selectedLabelColor = Color.White)
                            )
                        }
                    }
                    msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        msg = "Requesting quiz from Focus AI..."
                        val prompt = "Create 5 $qType questions about $topic. Output one line per question: P: <prompt> | O: <opt1;opt2;opt3;opt4> | A: <exact correct answer> | E: <explanation>"
                        when (val out = aiRepository.generateResponse(prompt, AiLearningMode.QUIZ_MASTER)) {
                            is AiResponseOutcome.Success -> {
                                val parsed = out.text.lines().mapIndexedNotNull { idx, line ->
                                    if (!line.contains("| A:")) return@mapIndexedNotNull null
                                    val p = line.substringBefore("| O:").removePrefix("P:").trim()
                                    val oRaw = if (line.contains("| O:")) line.substringAfter("| O:").substringBefore("| A:").trim() else ""
                                    val opts = if (qType == "TRUE_FALSE") listOf("True", "False") else oRaw.split(";").map { it.trim() }.filter { it.isNotBlank() }
                                    val a = line.substringAfter("| A:").substringBefore("| E:").trim()
                                    val e = if (line.contains("| E:")) line.substringAfter("| E:").trim() else ""
                                    SerializedQuestion("ai_$idx", qType, p, opts, a, e, subject)
                                }
                                if (parsed.isEmpty()) msg = "Could not parse AI output. Try again."
                                else {
                                    studyRepository.saveQuiz(topic.take(36).ifBlank { subject }, subject, json.encodeToString(parsed))
                                    showCreateDialog = false
                                }
                            }
                            is AiResponseOutcome.NotConfigured -> msg = out.reason
                            is AiResponseOutcome.Error -> msg = out.message
                        }
                    }
                }) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Close") } }
        )
    }
}
