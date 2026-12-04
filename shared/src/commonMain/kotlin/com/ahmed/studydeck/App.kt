package com.ahmed.studydeck

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** The screens of the app. Simple state-based navigation, no extra library needed. */
sealed interface Screen {
    data object Decks : Screen
    data class DeckDetail(val deckId: String) : Screen
    data class Review(val deckId: String) : Screen
    data object Sync : Screen
}

@Composable
fun App() {
    val store = remember { DeckStore() }
    var screen by remember { mutableStateOf<Screen>(Screen.Decks) }

    StudyDeckTheme {
        PlatformBackHandler(enabled = screen != Screen.Decks) {
            screen = when (val current = screen) {
                is Screen.Review -> Screen.DeckDetail(current.deckId)
                else -> Screen.Decks
            }
        }

        when (val current = screen) {
            Screen.Decks -> DeckListScreen(
                store = store,
                onOpenDeck = { screen = Screen.DeckDetail(it) },
                onOpenSync = { screen = Screen.Sync },
            )
            is Screen.DeckDetail -> DeckDetailScreen(
                store = store,
                deckId = current.deckId,
                onBack = { screen = Screen.Decks },
                onStudy = { screen = Screen.Review(current.deckId) },
            )
            is Screen.Review -> ReviewScreen(
                store = store,
                deckId = current.deckId,
                onBack = { screen = Screen.DeckDetail(current.deckId) },
            )
            Screen.Sync -> SyncScreen(store = store, onBack = { screen = Screen.Decks })
        }
    }
}
