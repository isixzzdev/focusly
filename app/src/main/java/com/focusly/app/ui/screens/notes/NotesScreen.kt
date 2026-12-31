package com.focusly.app.ui.screens.notes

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.NoteEntity
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AiResponseOutcome
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.model.AiLearningMode
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.EmptyStateCard
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    studyRepository: StudyRepository,
    aiRepository: AiRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notes by studyRepository.notes.collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    AuroraBackground {
        if (editingNote != null || isCreating) {
            var id by remember(editingNote) { mutableStateOf(editingNote?.id ?: 0L) }
            var title by remember(editingNote) { mutableStateOf(editingNote?.title.orEmpty()) }
            var content by remember(editingNote) { mutableStateOf(editingNote?.content.orEmpty()) }
            var subject by remember(editingNote) { mutableStateOf(editingNote?.subject ?: "General") }
            var folder by remember(editingNote) { mutableStateOf(editingNote?.folder ?: "Default") }
            var tags by remember(editingNote) { mutableStateOf(editingNote?.tagsCsv.orEmpty()) }
            var pinned by remember(editingNote) { mutableStateOf(editingNote?.isPinned ?: false) }
            var aiOutput by remember { mutableStateOf<String?>(null) }
            var status by remember { mutableStateOf<String?>(null) }

            // Debounced autosave
            LaunchedEffect(title, content, subject, folder, tags, pinned) {
                if (title.isBlank() && content.isBlank()) return@LaunchedEffect
                delay(1000L)
                id = studyRepository.saveNote(id, title, content, subject, folder, tags, pinned)
                status = "Autosaved"
            }

            val docImporter = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
                uri ?: return@rememberLauncherForActivityResult
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                    val text = String(bytes.take(200_000).toByteArray(), Charsets.UTF_8)
                    content = if (content.isBlank()) text else "$content\n\n$text"
                    status = "Document text imported"
                }.onFailure {
                    status = "Could not import document."
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                FocuslyTopBar(
                    title = if (id == 0L) "New Note" else "Edit Note",
                    subtitle = status ?: "Markdown supported · Autosaves automatically",
                    onBack = {
                        editingNote = null
                        isCreating = false
                    },
                    trailing = {
                        IconButton(onClick = { docImporter.launch("text/*") }) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = "Import text document", tint = PrimaryPurple)
                        }
                        IconButton(onClick = { pinned = !pinned }) {
                            Icon(
                                Icons.Outlined.PushPin,
                                contentDescription = "Pin note",
                                tint = if (pinned) PrimaryPurple else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocuslyTextField(value = title, onValueChange = { title = it }, label = "Note Title")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject", modifier = Modifier.weight(1f))
                        FocuslyTextField(value = folder, onValueChange = { folder = it }, label = "Folder", modifier = Modifier.weight(1f))
                    }
                    FocuslyTextField(value = tags, onValueChange = { tags = it }, label = "Tags (comma separated)")
                    FocuslyTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = "Write notes in Markdown...",
                        singleLine = false,
                        maxLines = 18
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    aiOutput = "Summarizing with Focus AI..."
                                    when (val res = aiRepository.generateResponse("Summarize the key points clearly:\n\n$content", AiLearningMode.QUICK)) {
                                        is AiResponseOutcome.Success -> aiOutput = res.text
                                        is AiResponseOutcome.NotConfigured -> aiOutput = res.reason
                                        is AiResponseOutcome.Error -> aiOutput = res.message
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                            Text("Summarize")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    aiOutput = "Generating revision notes..."
                                    when (val res = aiRepository.generateResponse("Extract exam-ready revision bullets from these notes:\n\n$content", AiLearningMode.EXAM)) {
                                        is AiResponseOutcome.Success -> aiOutput = res.text
                                        is AiResponseOutcome.NotConfigured -> aiOutput = res.reason
                                        is AiResponseOutcome.Error -> aiOutput = res.message
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Key Points")
                        }
                    }

                    aiOutput?.let { out ->
                        GlassCard {
                            Text("Focus AI Result", style = MaterialTheme.typography.labelLarge, color = PrimaryPurple)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(out, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    FocuslyPrimaryButton(
                        text = "Save & Close",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                studyRepository.saveNote(id, title, content, subject, folder, tags, pinned)
                                editingNote = null
                                isCreating = false
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                FocuslyTopBar(
                    title = "Study Notebook",
                    subtitle = "${notes.size} notes saved offline",
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        FocuslyTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Search notes, subjects, or tags"
                        )
                    }
                    item {
                        FocuslyPrimaryButton(
                            text = "New Study Note",
                            icon = FocuslyIcons.Plus,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { isCreating = true }
                        )
                    }

                    val filtered = notes.filter {
                        searchQuery.isBlank() ||
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.content.contains(searchQuery, ignoreCase = true) ||
                            it.subject.contains(searchQuery, ignoreCase = true) ||
                            it.tagsCsv.contains(searchQuery, ignoreCase = true)
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = FocuslyIcons.Note,
                                title = "Your notebook is ready",
                                description = "Create structured Markdown notes, organize by subject folders, pin favorites, and summarize with Focus AI.",
                                actionText = "Write First Note",
                                onAction = { isCreating = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { note ->
                            GlassCard(onClick = { editingNote = note }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (note.isPinned) {
                                                GlassPill(tint = MintAccentDeep) {
                                                    Text("Pinned", style = MaterialTheme.typography.labelSmall, color = MintAccentDeep)
                                                }
                                            }
                                        }
                                        Text(
                                            text = note.content.ifBlank { "No content yet" },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${note.subject} · ${note.folder} · ${DateTimeUtils.formatDate(note.updatedAtMillis)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrimaryPurple
                                        )
                                    }
                                    IconButton(onClick = { scope.launch { studyRepository.deleteNote(note) } }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
