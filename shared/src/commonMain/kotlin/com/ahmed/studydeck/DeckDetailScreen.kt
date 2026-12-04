package com.ahmed.studydeck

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun DeckDetailScreen(
    store: DeckStore,
    deckId: String,
    onBack: () -> Unit,
    onStudy: () -> Unit,
) {
    val deck = store.deck(deckId)
    if (deck == null) {
        // Deck was deleted: go back to the list
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var addingCard by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<Flashcard?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickingExamDate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(deck.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { TextButton(onClick = onBack) { Text("←") } },
                actions = {
                    TextButton(onClick = { renaming = true }) { Text("Rename") }
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { addingCard = true }) { Text("+ Add card") }
        },
    ) { padding ->
        if (deck.cards.isEmpty()) {
            EmptyState(
                title = "No cards yet",
                message = "Add your first card with the button below.",
                modifier = Modifier.padding(padding),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "study-header") {
                        StudyHeader(dueCount = deck.dueCount(currentTimeMillis()), onStudy = onStudy)
                    }
                    item(key = "exam-plan") {
                        ExamPlanCard(
                            deck = deck,
                            onSetExam = { pickingExamDate = true },
                            onRemoveExam = { store.setExamDate(deck.id, null) },
                        )
                    }
                    items(deck.cards, key = { it.id }) { card ->
                        Card(
                            onClick = { editingCard = card },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(card.front, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    card.back,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (addingCard) {
        CardEditorDialog(
            isNew = true,
            onDismiss = { addingCard = false },
            onSave = { front, back ->
                store.addCard(deck.id, front, back)
                addingCard = false
            },
        )
    }

    editingCard?.let { card ->
        CardEditorDialog(
            isNew = false,
            initialFront = card.front,
            initialBack = card.back,
            onDismiss = { editingCard = null },
            onSave = { front, back ->
                store.editCard(deck.id, card.id, front, back)
                editingCard = null
            },
            onDelete = {
                store.deleteCard(deck.id, card.id)
                editingCard = null
            },
        )
    }

    if (renaming) {
        TextInputDialog(
            title = "Rename deck",
            label = "Deck name",
            initial = deck.name,
            onDismiss = { renaming = false },
            onConfirm = { name ->
                store.renameDeck(deck.id, name)
                renaming = false
            },
        )
    }

    if (pickingExamDate) {
        ExamDatePickerDialog(
            initialMillis = deck.examAtMillis,
            onDismiss = { pickingExamDate = false },
            onConfirm = { examAt ->
                store.setExamDate(deck.id, examAt)
                pickingExamDate = false
            },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete deck?",
            message = "\"${deck.name}\" and its ${deck.cards.size} cards will be deleted. This can't be undone.",
            confirmText = "Delete",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                store.deleteDeck(deck.id)
            },
        )
    }
}

@Composable
private fun StudyHeader(dueCount: Int, onStudy: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (dueCount == 0) "All caught up" else "$dueCount ${if (dueCount == 1) "card" else "cards"} due",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (dueCount == 0) "Nothing to review right now" else "Ready for a review session",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onStudy, enabled = dueCount > 0) { Text("Study now") }
        }
    }
}
