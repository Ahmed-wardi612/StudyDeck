package com.ahmed.studydeck

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.Json

/**
 * Holds all decks in memory as Compose state and saves them to a JSON file
 * after every change. Shared by Android and Desktop.
 */
class DeckStore {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    var decks: List<Deck> by mutableStateOf(load())
        private set

    fun deck(id: String): Deck? = decks.find { it.id == id }

    // ---- Decks ----

    fun addDeck(name: String) {
        update(decks + Deck(id = newId(), name = name.trim()))
    }

    fun renameDeck(id: String, name: String) =
        updateDeck(id) { it.copy(name = name.trim()) }

    /**
     * Sets or removes a deck's exam date. Cards scheduled after the exam
     * are pulled forward so they get reviewed before it.
     */
    fun setExamDate(deckId: String, examAtMillis: Long?) = updateDeck(deckId) { deck ->
        val now = currentTimeMillis()
        val cards = if (examAtMillis == null || examAtMillis <= now) {
            deck.cards
        } else {
            val latestDue = now + (examAtMillis - now) / 2
            deck.cards.map { card ->
                if (card.dueAtMillis > latestDue) card.copy(dueAtMillis = latestDue) else card
            }
        }
        deck.copy(examAtMillis = examAtMillis, cards = cards)
    }

    fun deleteDeck(id: String) =
        update(decks.filterNot { it.id == id })

    // ---- Cards ----

    fun addCard(deckId: String, front: String, back: String) = updateDeck(deckId) { deck ->
        deck.copy(
            cards = deck.cards + Flashcard(
                id = newId(),
                front = front.trim(),
                back = back.trim(),
                dueAtMillis = currentTimeMillis(), // new cards are due right away
            )
        )
    }

    fun editCard(deckId: String, cardId: String, front: String, back: String) = updateDeck(deckId) { deck ->
        deck.copy(cards = deck.cards.map {
            if (it.id == cardId) it.copy(front = front.trim(), back = back.trim()) else it
        })
    }

    fun deleteCard(deckId: String, cardId: String) = updateDeck(deckId) { deck ->
        deck.copy(cards = deck.cards.filterNot { it.id == cardId })
    }

    /** Saves a card's new review state (used by the review screen). */
    fun saveCard(deckId: String, card: Flashcard) = updateDeck(deckId) { deck ->
        deck.copy(cards = deck.cards.map { if (it.id == card.id) card else it })
    }

    /** Adds a ready-made deck so new users (and judges) can try the app right away. */
    fun addSampleDeck() {
        val now = currentTimeMillis()
        val samples = listOf(
            "Which keyword declares a read-only variable in Kotlin?" to "val",
            "What does the ?. operator do?" to "Safe call: returns null instead of throwing when the receiver is null.",
            "What is a data class?" to "A class that automatically generates equals(), hashCode(), toString() and copy().",
            "What does KMP stand for?" to "Kotlin Multiplatform",
            "Where does code shared by all platforms live in a KMP project?" to "In the commonMain source set.",
            "What are expect and actual used for?" to "expect declares an API in common code; actual provides each platform's implementation.",
        )
        val deck = Deck(
            id = newId(),
            name = "Kotlin basics (sample)",
            cards = samples.map { (front, back) ->
                Flashcard(id = newId(), front = front, back = back, dueAtMillis = now)
            },
        )
        update(decks + deck)
    }

    // ---- Internals ----

    private fun updateDeck(id: String, transform: (Deck) -> Deck) =
        update(decks.map { if (it.id == id) transform(it) else it })

    private fun update(newDecks: List<Deck>) {
        decks = newDecks
        save()
    }

    private fun load(): List<Deck> = try {
        readAppFile(FILE_NAME)
            ?.let { json.decodeFromString(AppData.serializer(), it).decks }
            ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun save() {
        writeAppFile(FILE_NAME, json.encodeToString(AppData.serializer(), AppData(decks)))
    }

    private companion object {
        const val FILE_NAME = "studydeck.json"
    }
}
