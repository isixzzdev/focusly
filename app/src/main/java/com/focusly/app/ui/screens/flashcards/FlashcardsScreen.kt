package com.focusly.app.ui.screens.flashcards

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusly.app.data.local.FlashcardDeckEntity
import com.focusly.app.data.local.FlashcardEntity
import com.focusly.app.data.repository.AiRepository
import com.focusly.app.data.repository.AiResponseOutcome
import com.focusly.app.data.repository.StudyRepository
import com.focusly.app.domain.model.AiLearningMode
import com.focusly.app.domain.model.ReviewRating
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.EmptyStateCard
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.FocuslyTopBar
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.GlassPill
import com.focusly.app.ui.components.GradientHeroCard
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.BlueAccentDeep
import com.focusly.app.ui.theme.MintAccentDeep
import com.focusly.app.ui.theme.PinkAccentDeep
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch

@Composable
fun FlashcardsScreen(
    studyRepository: StudyRepository,
    aiRepository: AiRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val decks by studyRepository.decks.collectAsStateWithLifecycle(initialValue = emptyList())
    val allCards by studyRepository.allCards.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedDeck by remember { mutableStateOf<FlashcardDeckEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDeck by remember { mutableStateOf(false) }
    var showAddCard by remember { mutableStateOf(false) }
    var showAiGen by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val now = System.currentTimeMillis()
    val dueCount = allCards.count { it.nextReviewAtMillis <= now }
    val masteredCount = allCards.count { it.status == "MASTERED" }

    AuroraBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            FocuslyTopBar(
                title = selectedDeck?.title ?: "Flashcards",
                subtitle = if (selectedDeck != null) "3D flip · SM-2 Spaced Repetition"
                else "$dueCount due today · $masteredCount mastered",
                onBack = {
                    if (selectedDeck != null) selectedDeck = null else onBack()
                },
                trailing = {
                    if (selectedDeck != null) {
                        IconButton(onClick = {
                            scope.launch {
                                val deck = selectedDeck ?: return@launch
                                val exported = studyRepository.exportDeckAsJson(deck)
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Flashcard Deck JSON", exported))
                                message = "Deck exported to clipboard as JSON."
                            }
                        }) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = "Export deck JSON", tint = PrimaryPurple)
                        }
                    }
                }
            )

            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MintAccentDeep,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            if (selectedDeck == null) {
                // Deck overview + SM-2 stats
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            StatusChip("New", allCards.count { it.status == "NEW" }, PrimaryPurple, Modifier.weight(1f))
                            StatusChip("Learning", allCards.count { it.status == "LEARNING" }, PinkAccentDeep, Modifier.weight(1f))
                            StatusChip("Review", allCards.count { it.status == "REVIEW" }, BlueAccentDeep, Modifier.weight(1f))
                            StatusChip("Mastered", masteredCount, MintAccentDeep, Modifier.weight(1f))
                        }
                    }
                    item {
                        FocuslyTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Search decks or subjects"
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            FocuslyPrimaryButton(
                                text = "New Deck",
                                icon = FocuslyIcons.Plus,
                                modifier = Modifier.weight(1f),
                                onClick = { showCreateDeck = true }
                            )
                            OutlinedButton(
                                onClick = { showAiGen = true },
                                modifier = Modifier.weight(1f).height(52.dp),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text("AI Generate", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val filtered = decks.filter {
                        searchQuery.isBlank() ||
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.subject.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = FocuslyIcons.Cards,
                                title = "No flashcard decks yet",
                                description = "Create a manual deck or use AI Generate when Focus AI is configured.",
                                actionText = "Create First Deck",
                                onAction = { showCreateDeck = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { deck ->
                            val count = allCards.count { it.deckId == deck.id }
                            val deckDue = allCards.count { it.deckId == deck.id && it.nextReviewAtMillis <= now }
                            GlassCard(onClick = {
                                selectedDeck = deck
                                scope.launch { studyRepository.touchDeck(deck) }
                            }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(deck.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${deck.subject} · $count cards · $deckDue due",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { scope.launch { studyRepository.deleteDeck(deck) } }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete deck")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Active deck 3D flip review UI
                val deck = selectedDeck!!
                val deckCards by studyRepository.cardsInDeck(deck.id).collectAsStateWithLifecycle(initialValue = emptyList())
                var cardIndex by remember(deck.id) { mutableIntStateOf(0) }
                var isFlipped by remember(deck.id) { mutableStateOf(false) }
                var shuffled by remember(deck.id) { mutableStateOf(false) }

                val displayCards = remember(deckCards, shuffled) {
                    if (shuffled) deckCards.shuffled() else deckCards
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (displayCards.isEmpty()) "0 cards"
                            else "Card ${(cardIndex % displayCards.size) + 1} of ${displayCards.size}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row {
                            IconButton(onClick = { shuffled = !shuffled; cardIndex = 0; isFlipped = false }) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle", tint = if (shuffled) PrimaryPurple else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { showAddCard = true }) { Text("+ Add Card", fontWeight = FontWeight.Bold) }
                        }
                    }

                    if (displayCards.isEmpty()) {
                        EmptyStateCard(
                            icon = FocuslyIcons.Cards,
                            title = "Deck is empty",
                            description = "Add your first question & answer card to start SM-2 review.",
                            actionText = "Add Card",
                            onAction = { showAddCard = true }
                        )
                    } else {
                        val safeIdx = cardIndex.mod(displayCards.size)
                        val card = displayCards[safeIdx]
                        val rotation by animateFloatAsState(
                            targetValue = if (isFlipped) 180f else 0f,
                            animationSpec = tween(420, easing = FastOutSlowInEasing),
                            label = "cardFlip"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .graphicsLayer {
                                    rotationY = rotation
                                    cameraDistance = 14f * density
                                }
                                .clickable { isFlipped = !isFlipped }
                        ) {
                            if (rotation <= 90f) {
                                GradientHeroCard(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            GlassPill(tint = Color.White) {
                                                Text("QUESTION · ${card.difficulty}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            }
                                            IconButton(onClick = {
                                                scope.launch { studyRepository.updateCard(card.copy(isBookmarked = !card.isBookmarked)) }
                                            }) {
                                                Icon(
                                                    if (card.isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = "Bookmark",
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        Text(
                                            text = card.question,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "Tap card to reveal answer",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            } else {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationY = 180f }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        GlassPill(tint = MintAccentDeep) {
                                            Text("ANSWER · ${card.status}", style = MaterialTheme.typography.labelSmall, color = MintAccentDeep)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = card.answer,
                                                style = MaterialTheme.typography.headlineSmall,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (card.explanation.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = card.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Interval: ${card.intervalDays}d · Ease: ${"%.2f".format(card.easeFactor)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        // SM-2 rating buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple(ReviewRating.HARD, PinkAccentDeep, Modifier.weight(1f)),
                                Triple(ReviewRating.MEDIUM, PrimaryPurple, Modifier.weight(1f)),
                                Triple(ReviewRating.EASY, MintAccentDeep, Modifier.weight(1f))
                            ).forEach { (rating, color, mod) ->
                                Button(
                                    onClick = {
                                        scope.launch {
                                            studyRepository.reviewCard(card, rating)
                                            isFlipped = false
                                            cardIndex = (safeIdx + 1) % displayCards.size
                                        }
                                    },
                                    modifier = mod.height(48.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = color)
                                ) {
                                    Text(rating.label, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(onClick = {
                                isFlipped = false
                                cardIndex = (safeIdx - 1).mod(displayCards.size)
                            }) { Text("Previous") }
                            OutlinedButton(onClick = {
                                scope.launch { studyRepository.deleteCard(card) }
                            }) { Text("Delete Card") }
                            OutlinedButton(onClick = {
                                isFlipped = false
                                cardIndex = (safeIdx + 1) % displayCards.size
                            }) { Text("Next") }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDeck) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDeck = false },
            title = { Text("Create Flashcard Deck") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = title, onValueChange = { title = it }, label = "Deck title")
                    FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        scope.launch {
                            studyRepository.createDeck(title, subject.ifBlank { "General" })
                            showCreateDeck = false
                        }
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDeck = false }) { Text("Cancel") } }
        )
    }

    if (showAddCard && selectedDeck != null) {
        var q by remember { mutableStateOf("") }
        var a by remember { mutableStateOf("") }
        var exp by remember { mutableStateOf("") }
        var diff by remember { mutableStateOf("Medium") }
        AlertDialog(
            onDismissRequest = { showAddCard = false },
            title = { Text("Add Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = q, onValueChange = { q = it }, label = "Question", singleLine = false, maxLines = 3)
                    FocuslyTextField(value = a, onValueChange = { a = it }, label = "Answer", singleLine = false, maxLines = 3)
                    FocuslyTextField(value = exp, onValueChange = { exp = it }, label = "Explanation (optional)", singleLine = false, maxLines = 2)
                    FocuslyTextField(value = diff, onValueChange = { diff = it }, label = "Difficulty (Easy/Medium/Hard)")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (q.isNotBlank() && a.isNotBlank()) {
                        scope.launch {
                            studyRepository.addCard(selectedDeck!!.id, q, a, exp, selectedDeck!!.subject, diff)
                            showAddCard = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddCard = false }) { Text("Cancel") } }
        )
    }

    if (showAiGen) {
        var topic by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("General") }
        var count by remember { mutableStateOf("5") }
        var genStatus by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAiGen = false },
            title = { Text("AI Flashcard Generator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocuslyTextField(value = topic, onValueChange = { topic = it }, label = "Topic or paste study text", singleLine = false, maxLines = 3)
                    FocuslyTextField(value = subject, onValueChange = { subject = it }, label = "Subject")
                    FocuslyTextField(value = count, onValueChange = { count = it.filter(Char::isDigit) }, label = "Number of cards")
                    genStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val n = count.toIntOrNull()?.coerceIn(1, 15) ?: 5
                    scope.launch {
                        genStatus = "Generating via Focus AI..."
                        val prompt = "Create exactly $n flashcards about: $topic. Return each card strictly on its own line formatted as: Q: <question> | A: <answer> | E: <brief explanation>"
                        when (val out = aiRepository.generateResponse(prompt, AiLearningMode.QUICK)) {
                            is AiResponseOutcome.Success -> {
                                val parsed = out.text.lines().mapNotNull { line ->
                                    if (!line.contains("| A:")) return@mapNotNull null
                                    val qPart = line.substringBefore("| A:").removePrefix("Q:").trim()
                                    val rest = line.substringAfter("| A:")
                                    val aPart = rest.substringBefore("| E:").trim()
                                    val ePart = if (rest.contains("| E:")) rest.substringAfter("| E:").trim() else ""
                                    if (qPart.isBlank() || aPart.isBlank()) null else Triple(qPart, aPart, ePart)
                                }
                                if (parsed.isEmpty()) {
                                    genStatus = "AI returned unexpected format. Try a clearer topic."
                                } else {
                                    val deckId = studyRepository.createDeck(topic.take(36).ifBlank { subject }, subject)
                                    studyRepository.addCardsBulk(
                                        parsed.map { (q, a, e) ->
                                            FlashcardEntity(deckId = deckId, question = q, answer = a, explanation = e, subject = subject)
                                        }
                                    )
                                    message = "Generated ${parsed.size} flashcards!"
                                    showAiGen = false
                                }
                            }
                            is AiResponseOutcome.NotConfigured -> genStatus = out.reason
                            is AiResponseOutcome.Error -> genStatus = out.message
                        }
                    }
                }) { Text("Generate") }
            },
            dismissButton = { TextButton(onClick = { showAiGen = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun StatusChip(label: String, count: Int, tint: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
