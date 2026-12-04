package com.ahmed.studydeck

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.Json

/**
 * Holds all app data in memory as Compose state and saves it to a JSON file
 * after every change. Shared by Android and Desktop.
 */
class DeckStore {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    private var data: AppData by mutableStateOf(load())

    val decks: List<Deck> get() = data.decks

    fun deck(id: String): Deck? = decks.find { it.id == id }

    /** The current data, as sent to the other device when syncing. */
    fun snapshot(): AppData = data

    /** Merges data from the other device into this one, saves it and returns the result. */
    fun mergeAndSave(remote: AppData): AppData {
        update(mergeAppData(data, remote))
        return data
    }

    // ---- Decks ----

    fun addDeck(name: String) {
        val deck = Deck(id = newId(), name = name.trim(), updatedAt = currentTimeMillis())
        update(data.copy(decks = decks + deck))
    }

    fun renameDeck(id: String, name: String) =
        updateDeck(id) { it.copy(name = name.trim(), updatedAt = currentTimeMillis()) }

    fun deleteDeck(id: String) {
        update(
            data.copy(
                decks = decks.filterNot { it.id == id },
                deletedIds = data.deletedIds + (id to currentTimeMillis()),
            )
        )
    }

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
                if (card.dueAtMillis > latestDue) card.copy(dueAtMillis = latestDue, updatedAt = now) else card
            }
        }
        deck.copy(examAtMillis = examAtMillis, cards = cards, updatedAt = now)
    }

    // ---- Cards ----

    fun addCard(deckId: String, front: String, back: String) = updateDeck(deckId) { deck ->
        val now = currentTimeMillis()
        val card = Flashcard(
            id = newId(),
            front = front.trim(),
            back = back.trim(),
            dueAtMillis = now, // new cards are due right away
            updatedAt = now,
        )
        deck.copy(cards = deck.cards + card)
    }

    fun editCard(deckId: String, cardId: String, front: String, back: String) = updateDeck(deckId) { deck ->
        val now = currentTimeMillis()
        deck.copy(cards = deck.cards.map {
            if (it.id == cardId) it.copy(front = front.trim(), back = back.trim(), updatedAt = now) else it
        })
    }

    fun deleteCard(deckId: String, cardId: String) {
        update(
            data.copy(
                decks = decks.map { deck ->
                    if (deck.id == deckId) deck.copy(cards = deck.cards.filterNot { it.id == cardId }) else deck
                },
                deletedIds = data.deletedIds + (cardId to currentTimeMillis()),
            )
        )
    }

    /** Saves a card's new review state (used by the review screen). */
    fun saveCard(deckId: String, card: Flashcard) = updateDeck(deckId) { deck ->
        val updated = card.copy(updatedAt = currentTimeMillis())
        deck.copy(cards = deck.cards.map { if (it.id == card.id) updated else it })
    }

    /**
     * Adds a ready-made deck so new users (and judges) can try the app right away.
     * It uses fixed IDs, so the sample deck merges when syncing instead of being duplicated.
     */
    fun addSampleDeck() {
        if (deck(SAMPLE_DECK_ID) != null) return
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
            id = SAMPLE_DECK_ID,
            name = "Kotlin basics (sample)",
            cards = samples.mapIndexed { index, (front, back) ->
                Flashcard(
                    id = "$SAMPLE_CARD_ID_PREFIX${index + 1}",
                    front = front,
                    back = back,
                    dueAtMillis = now,
                    updatedAt = now,
                )
            },
            updatedAt = now,
        )
        update(data.copy(decks = decks + deck))
    }

    // ---- Internals ----

    private fun updateDeck(id: String, transform: (Deck) -> Deck) =
        update(data.copy(decks = decks.map { if (it.id == id) transform(it) else it }))

    private fun update(newData: AppData) {
        data = newData
        save()
    }

    private fun load(): AppData = try {
        readAppFile(FILE_NAME)?.let { json.decodeFromString(AppData.serializer(), it) } ?: AppData()
    } catch (_: Exception) {
        AppData()
    }

    private fun save() {
        writeAppFile(FILE_NAME, json.encodeToString(AppData.serializer(), data))
    }

    private companion object {
        const val FILE_NAME = "studydeck.json"
        const val SAMPLE_DECK_ID = "sample-kotlin-basics"
        const val SAMPLE_CARD_ID_PREFIX = "sample-kotlin-"
    }
}
