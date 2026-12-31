package com.focusly.app.ui.screens.ai

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.data.local.AiConversationEntity
import com.focusly.app.data.local.AiMessageEntity
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AiResponseOutcome
import com.focusly.app.domain.model.AiLearningMode
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AiTutorScreen(
    aiRepository: AiRepository,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val conversations by aiRepository.conversations.collectAsStateWithLifecycle(initialValue = emptyList())
    var activeConvId by remember { mutableStateOf<Long?>(null) }
    var selectedMode by remember { mutableStateOf(AiLearningMode.TUTOR) }
    var isConfigured by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf<String?>(null) }

    var attachedName by remember { mutableStateOf<String?>(null) }
    var attachedImageBase64 by remember { mutableStateOf<String?>(null) }
    var attachedMime by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isConfigured = aiRepository.isConfigured()
    }

    LaunchedEffect(conversations) {
        if (activeConvId == null && conversations.isNotEmpty()) {
            activeConvId = conversations.first().id
        }
    }

    val messages by (activeConvId?.let { aiRepository.messagesFor(it) } ?: kotlinx.coroutines.flow.flowOf(emptyList()))
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.size <= 4_500_000) {
                    if (mime.startsWith("image/")) {
                        attachedImageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        attachedMime = mime
                        attachedName = "Attached image (${bytes.size / 1024} KB)"
                    } else {
                        val preview = String(bytes, Charsets.UTF_8).take(6000)
                        prompt = if (prompt.isBlank()) "Please summarize and explain this content:\n\n$preview"
                        else "$prompt\n\n[Attached excerpt]:\n$preview"
                        attachedName = "Loaded document excerpt"
                    }
                } else {
                    statusBanner = "Please choose a file smaller than 4.5 MB."
                }
            }.onFailure {
                statusBanner = "Could not read attachment."
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                prompt = if (prompt.isBlank()) spoken else "$prompt $spoken"
            }
        }
    }

    fun sendPrompt(overridePrompt: String? = null) {
        val text = (overridePrompt ?: prompt).trim()
        if (text.isBlank() || isGenerating) return
        statusBanner = null
        val attachmentLabel = attachedName
        val imgB64 = attachedImageBase64
        val imgMime = attachedMime
        if (overridePrompt == null) prompt = ""
        attachedName = null
        attachedImageBase64 = null
        attachedMime = null

        scope.launch {
            isGenerating = true
            val convId = activeConvId ?: aiRepository.createConversation(text.take(40), selectedMode).also {
                activeConvId = it
            }
            aiRepository.saveMessage(convId, "user", text, attachmentLabel)

            when (val outcome = aiRepository.generateResponse(text, selectedMode, messages, imgB64, imgMime)) {
                is AiResponseOutcome.Success -> {
                    // Progressive visual reveal for streaming-feel UX
                    val full = outcome.text
                    val chunkSize = (full.length / 18).coerceAtLeast(12)
                    var pos = chunkSize
                    while (pos < full.length) {
                        streamingText = full.take(pos)
                        delay(28L)
                        pos += chunkSize
                    }
                    streamingText = null
                    aiRepository.saveMessage(convId, "assistant", full)
                }
                is AiResponseOutcome.NotConfigured -> {
                    isConfigured = false
                    statusBanner = outcome.reason
                }
                is AiResponseOutcome.Error -> {
                    statusBanner = outcome.message
                }
            }
            isGenerating = false
        }
    }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(PrimaryPurple, ElectricPurple))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(FocuslyIcons.Sparkles, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("FOCUS AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "${selectedMode.label} · ${selectedMode.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showHistorySheet = true }) {
                    Icon(Icons.Outlined.History, contentDescription = "History", tint = PrimaryPurple)
                }
                IconButton(onClick = {
                    activeConvId?.let { cid -> scope.launch { aiRepository.clearConversation(cid) } }
                }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear chat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // 6 AI Learning Modes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiLearningMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryPurple,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Honest configuration warning if no backend or personal Gemini key is set
            AnimatedVisibility(visible = !isConfigured) {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    contentPadding = PaddingValues(12.dp),
                    glowColor = PinkAccentDeep.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "AI provider not configured",
                        style = MaterialTheme.typography.labelLarge,
                        color = PinkAccentDeep
                    )
                    Text(
                        text = "FOCUSLY never embeds API keys in the APK and never fakes AI answers. Connect your backend URL or personal Gemini key in Settings to enable live tutoring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = onOpenSettings) {
                        Text("Open AI Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }

            AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Chat Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        GlassCard {
                            Text("Ready to learn together?", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Ask about maths steps, science concepts, essay feedback, PDF notes, textbook photos, or switch to Sinhala Tutor (සිංහලෙන්).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            listOf(
                                "Explain Newton's 2nd law with a simple example",
                                "Quiz me on cell respiration",
                                "ප්‍රභාසංශ්ලේෂණය සරලව පැහැදිලි කරන්න"
                            ).forEach { starter ->
                                GlassPill(
                                    modifier = Modifier
                                        .padding(vertical = 3.dp)
                                        .clickable { prompt = starter }
                                ) {
                                    Text(starter, style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                                }
                            }
                        }
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Focus AI", msg.content))
                        },
                        onRegenerate = {
                            val lastUser = messages.lastOrNull { it.role == "user" }?.content
                            if (!lastUser.isNullOrBlank()) sendPrompt(lastUser)
                        }
                    )
                }
                if (!streamingText.isNullOrBlank()) {
                    item {
                        ChatBubble(
                            message = AiMessageEntity(conversationId = 0, role = "assistant", content = streamingText.orEmpty()),
                            onCopy = {},
                            onRegenerate = {}
                        )
                    }
                }
                if (isGenerating && streamingText == null) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PrimaryPurple)
                            Text("Focus AI is thinking...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Input bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp)
            ) {
                if (!attachedName.isNullOrBlank()) {
                    GlassPill(tint = MintAccentDeep, modifier = Modifier.padding(bottom = 6.dp)) {
                        Text(attachedName.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MintAccentDeep)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { filePicker.launch("*/*") }) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = "Attach file or image", tint = PrimaryPurple)
                    }
                    IconButton(onClick = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            }
                            voiceLauncher.launch(intent)
                        }.onFailure {
                            statusBanner = "Voice recognition is unavailable on this device."
                        }
                    }) {
                        Icon(FocuslyIcons.Mic, contentDescription = "Voice input", tint = PrimaryPurple)
                    }
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text("Ask Focus AI anything...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryPurple,
                            unfocusedBorderColor = Lavender.copy(alpha = 0.5f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(PrimaryPurple, ElectricPurple)))
                            .clickable(enabled = !isGenerating) { sendPrompt() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(FocuslyIcons.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conversations", style = MaterialTheme.typography.titleLarge)
                    FocuslyPrimaryButton(
                        text = "New Chat",
                        onClick = {
                            scope.launch {
                                activeConvId = aiRepository.createConversation("Study Chat", selectedMode)
                                showHistorySheet = false
                            }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                conversations.forEach { conv: AiConversationEntity ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                activeConvId = conv.id
                                selectedMode = AiLearningMode.fromId(conv.modeId)
                                showHistorySheet = false
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                AiLearningMode.fromId(conv.modeId).label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            scope.launch {
                                aiRepository.deleteConversation(conv)
                                if (activeConvId == conv.id) activeConvId = null
                            }
                        }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete conversation")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: AiMessageEntity,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .background(
                    if (isUser) Brush.linearGradient(listOf(PrimaryPurple, ElectricPurple))
                    else Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                if (!message.attachmentName.isNullOrBlank()) {
                    Text(
                        text = message.attachmentName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) Color.White.copy(alpha = 0.8f) else PrimaryPurple
                    )
                }
                // Simple code-fence aware markdown rendering
                val hasCode = message.content.contains("```")
                Text(
                    text = message.content.replace("**", ""),
                    style = if (hasCode) MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    else MaterialTheme.typography.bodyMedium,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (!isUser && message.id != 0L) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy response", modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onRegenerate, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate", modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
