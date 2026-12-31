package com.focusly.app.ui.screens.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.FlashcardEntity
import com.focusly.app.data.local.NoteEntity
import com.focusly.app.data.local.TaskEntity
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AiResponseOutcome
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.model.AiLearningMode
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch

/**
 * Extra Intelligent Study Tools:
 * - Smart global search across notes, flashcards, and tasks
 * - Real on-device ML Kit OCR textbook scanner
 * - AI Homework Helper & Daily AI Report
 * - Revision Predictor from real quiz/flashcard history
 */
@Composable
fun SmartToolsScreen(
    studyRepository: StudyRepository,
    aiRepository: AiRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val sessions by studyRepository.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val quizResults by studyRepository.quizResults.collectAsStateWithLifecycle(initialValue = emptyList())
    val cards by studyRepository.allCards.collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<Triple<List<NoteEntity>, List<FlashcardEntity>, List<TaskEntity>>?>(null) }
    var ocrText by remember { mutableStateOf("") }
    var ocrStatus by remember { mutableStateOf<String?>(null) }
    var aiToolOutput by remember { mutableStateOf<String?>(null) }

    val ocrPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        ocrStatus = "Scanning image with on-device ML Kit OCR..."
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    ocrText = result.text.ifBlank { "No readable text found in image." }
                    ocrStatus = "Text extracted offline."
                }
                .addOnFailureListener {
                    ocrStatus = "OCR failed: ${it.localizedMessage}"
                }
        }.onFailure {
            ocrStatus = "Could not load selected image."
        }
    }

    // Real Revision Predictor based on weak quiz subjects and overdue flashcards
    val dueCards = cards.count { it.nextReviewAtMillis <= System.currentTimeMillis() }
    val weakFromQuizzes = remember(quizResults) {
        quizResults
            .flatMap { it.weakSubjectsCsv.split(",") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
    }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = "Smart Study Tools",
                subtitle = "OCR Scanner · Search · Homework Helper · Revision Predictor",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Global Smart Search
                item {
                    GlassCard {
                        Text("Smart Search", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FocuslyTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = "Search notes, cards, tasks",
                                modifier = Modifier.weight(1f)
                            )
                            FocuslyPrimaryButton(text = "Find", onClick = {
                                scope.launch { searchResults = studyRepository.smartSearch(searchQuery) }
                            })
                        }
                        searchResults?.let { (n, c, t) ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Found ${n.size} notes · ${c.size} flashcards · ${t.size} tasks",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryPurple
                            )
                            n.take(3).forEach { Text("• Note: ${it.title}", style = MaterialTheme.typography.bodySmall) }
                            c.take(3).forEach { Text("• Card: ${it.question}", style = MaterialTheme.typography.bodySmall) }
                            t.take(3).forEach { Text("• Task: ${it.title}", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }

                // Revision Predictor (Real Data)
                item {
                    GlassCard {
                        Text("Revision Predictor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                append("$dueCards flashcard(s) are due for SM-2 review. ")
                                if (weakFromQuizzes.isNotEmpty()) {
                                    append("Topics needing extra practice from quizzes: ${weakFromQuizzes.joinToString(", ")}.")
                                } else {
                                    append("Complete a quiz to surface topic-level weak areas.")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (weakFromQuizzes.isNotEmpty()) PinkAccentDeep else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // On-device OCR Textbook Scanner + Homework Helper
                item {
                    GlassCard {
                        Text("OCR Study Scanner & Homework Helper", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Extract text from textbook photos offline using ML Kit, then send to Focus AI for step-by-step explanations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FocuslyPrimaryButton(
                                text = "Scan Photo",
                                icon = FocuslyIcons.Camera,
                                modifier = Modifier.weight(1f),
                                onClick = { ocrPicker.launch("image/*") }
                            )
                            OutlinedButton(
                                onClick = {
                                    if (ocrText.isNotBlank()) {
                                        scope.launch {
                                            aiToolOutput = "Asking Focus AI for step-by-step help..."
                                            when (val out = aiRepository.generateResponse("Solve and explain this homework step by step:\n\n$ocrText", AiLearningMode.TUTOR)) {
                                                is AiResponseOutcome.Success -> aiToolOutput = out.text
                                                is AiResponseOutcome.NotConfigured -> aiToolOutput = out.reason
                                                is AiResponseOutcome.Error -> aiToolOutput = out.message
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Text("Explain Steps")
                            }
                        }
                        ocrStatus?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MintAccentDeep)
                        }
                        if (ocrText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(ocrText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Daily AI Report
                item {
                    GlassCard {
                        Text("Daily AI Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            val todayStart = DateTimeUtils.startOfDayMillis()
                            val mins = sessions.filter { it.phaseType == "FOCUS" && it.completedAtMillis >= todayStart }.sumOf { it.durationMinutes }
                            val subjects = sessions.filter { it.completedAtMillis >= todayStart }.map { it.subject }.distinct()
                            scope.launch {
                                aiToolOutput = "Preparing your daily report..."
                                val prompt = "Today I studied $mins minutes across: ${subjects.joinToString(", ").ifBlank { "no sessions yet" }}. Due flashcards: $dueCards. Give a warm brief summary and 3 realistic goals for tomorrow."
                                when (val out = aiRepository.generateResponse(prompt, AiLearningMode.QUICK)) {
                                    is AiResponseOutcome.Success -> aiToolOutput = out.text
                                    is AiResponseOutcome.NotConfigured -> aiToolOutput = out.reason
                                    is AiResponseOutcome.Error -> aiToolOutput = out.message
                                }
                            }
                        }) {
                            Text("Generate Today's AI Summary")
                        }
                        aiToolOutput?.let {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Study Groups honesty notice
                item {
                    GlassCard {
                        Text("Collaborative Study Rooms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Shared live rooms require connecting a multiplayer backend WebSocket server (not yet configured in this offline-first build). Your local focus sessions, notes, and decks remain private on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
