package com.ahmed.studydeck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DeckListScreen(
    store: DeckStore,
    onOpenDeck: (deckId: String) -> Unit,
    onOpenSync: () -> Unit,
) {
    var showAddDeck by remember { mutableStateOf(false) }
    val now = currentTimeMillis()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("StudyDeck") },
                actions = { TextButton(onClick = onOpenSync) { Text("Sync") } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAddDeck = true }) { Text("+ New deck") }
        },
    ) { padding ->
        if (store.decks.isEmpty()) {
            EmptyState(
                title = "No decks yet",
                message = "Create your first deck, or try a sample deck to see how it works.",
                modifier = Modifier.padding(padding),
            ) {
                OutlinedButton(onClick = { store.addSampleDeck() }) { Text("Add sample deck") }
            }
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
                    items(store.decks, key = { it.id }) { deck ->
                        Card(
                            onClick = { onOpenDeck(deck.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(deck.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${deck.cards.size} ${if (deck.cards.size == 1) "card" else "cards"} · ${deck.dueCount(now)} due",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                deck.examSummary(now)?.let { summary ->
                                    Text(
                                        summary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDeck) {
        TextInputDialog(
            title = "New deck",
            label = "Deck name",
            confirmText = "Create",
            onDismiss = { showAddDeck = false },
            onConfirm = { name ->
                store.addDeck(name)
                showAddDeck = false
            },
        )
    }
}
