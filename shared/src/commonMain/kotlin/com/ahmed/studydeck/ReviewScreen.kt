package com.ahmed.studydeck

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Reviews the cards that are due in one deck.
 * Desktop keyboard shortcuts: Space = show answer, 1–4 = Again / Hard / Good / Easy.
 */
@Composable
fun ReviewScreen(
    store: DeckStore,
    deckId: String,
    onBack: () -> Unit,
) {
    val deck = store.deck(deckId)
    if (deck == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    // The cards due when the session started; "Again" cards go back to the end of the queue
    var queue by remember { mutableStateOf(deck.cards.filter { it.dueAtMillis <= currentTimeMillis() }.map { it.id }) }
    val sessionSize = remember { queue.size }
    var showAnswer by remember { mutableStateOf(false) }
    var reviewedCount by remember { mutableIntStateOf(0) }
    var rememberedCount by remember { mutableIntStateOf(0) }

    val card = queue.firstOrNull()?.let { id -> deck.cards.find { it.id == id } }

    fun rate(rating: Rating) {
        val current = card ?: return
        store.saveCard(deck.id, Scheduler.review(current, rating, currentTimeMillis(), deck.examAtMillis))
        queue = if (rating == Rating.Again) queue.drop(1) + current.id else queue.drop(1)
        reviewedCount++
        if (rating != Rating.Again) rememberedCount++
        showAnswer = false
    }

    val focusRequester = remember { FocusRequester() }
    // Keep keyboard focus on the root so shortcuts work after the "Show answer" button disappears
    LaunchedEffect(card?.id, showAnswer) { focusRequester.requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review · ${deck.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TextButton(onClick = onBack) { Text("←") } },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyUp || card == null) return@onPreviewKeyEvent false
                    val key = event.key
                    when {
                        !showAnswer && key == Key.Spacebar -> showAnswer = true
                        showAnswer && (key == Key.One || key == Key.NumPad1) -> rate(Rating.Again)
                        showAnswer && (key == Key.Two || key == Key.NumPad2) -> rate(Rating.Hard)
                        showAnswer && (key == Key.Three || key == Key.NumPad3) -> rate(Rating.Good)
                        showAnswer && (key == Key.Four || key == Key.NumPad4) -> rate(Rating.Easy)
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                sessionSize == 0 -> EmptyState(
                    title = "All caught up",
                    message = "No cards in this deck are due right now. Come back later!",
                ) {
                    Button(onClick = onBack) { Text("Back to deck") }
                }

                card == null -> EmptyState(
                    title = "Session complete",
                    message = "You reviewed $reviewedCount cards and remembered $rememberedCount of them.",
                ) {
                    Button(onClick = onBack) { Text("Back to deck") }
                }

                else -> ReviewContent(
                    card = card,
                    examAtMillis = deck.examAtMillis,
                    showAnswer = showAnswer,
                    remaining = queue.size,
                    progress = (sessionSize - queue.distinct().size).toFloat() / sessionSize,
                    onShowAnswer = { showAnswer = true },
                    onRate = ::rate,
                )
            }
        }
    }
}

@Composable
private fun ReviewContent(
    card: Flashcard,
    examAtMillis: Long?,
    showAnswer: Boolean,
    remaining: Int,
    progress: Float,
    onShowAnswer: () -> Unit,
    onRate: (Rating) -> Unit,
) {
    val now = currentTimeMillis()
    Column(
        modifier = Modifier.fillMaxSize().widthIn(max = 640.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Text(
            "$remaining left",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(card.front, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                if (showAnswer) {
                    Spacer(Modifier.height(24.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(24.dp))
                    Text(card.back, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
        }

        if (!showAnswer) {
            Button(onClick = onShowAnswer, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Show answer")
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Rating.entries.forEach { rating ->
                    Button(
                        onClick = { onRate(rating) },
                        modifier = Modifier.weight(1f).height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = rating.color()),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(rating.label, maxLines = 1)
                            Text(
                                Scheduler.previewLabel(card, rating, now, examAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Rating.color(): Color = when (this) {
    Rating.Again -> Color(0xFFC62828)
    Rating.Hard -> Color(0xFFEF6C00)
    Rating.Good -> Color(0xFF2E7D32)
    Rating.Easy -> Color(0xFF1565C0)
}
