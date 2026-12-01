package com.ahmed.studydeck

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncMergeTest {
    private fun card(id: String, front: String = "Q", updatedAt: Long = 100, repetitions: Int = 0) =
        Flashcard(id = id, front = front, back = "A", updatedAt = updatedAt, repetitions = repetitions)

    private fun deck(id: String, vararg cards: Flashcard, name: String = "Deck", updatedAt: Long = 100) =
        Deck(id = id, name = name, cards = cards.toList(), updatedAt = updatedAt)

    @Test
    fun decksFromBothDevicesAreKept() {
        val phone = AppData(decks = listOf(deck("phone-deck")))
        val desktop = AppData(decks = listOf(deck("desktop-deck")))
        val merged = mergeAppData(phone, desktop)
        assertEquals(setOf("phone-deck", "desktop-deck"), merged.decks.map { it.id }.toSet())
    }

    @Test
    fun newestCardVersionWins() {
        val phone = AppData(decks = listOf(deck("d", card("c", front = "old", updatedAt = 100))))
        val desktop = AppData(decks = listOf(deck("d", card("c", front = "new", updatedAt = 200))))
        val merged = mergeAppData(phone, desktop)
        assertEquals("new", merged.decks.single().cards.single().front)
    }

    @Test
    fun cardsAddedOnBothDevicesAreCombined() {
        val phone = AppData(decks = listOf(deck("d", card("from-phone"))))
        val desktop = AppData(decks = listOf(deck("d", card("from-desktop"))))
        val merged = mergeAppData(phone, desktop)
        assertEquals(2, merged.decks.single().cards.size)
    }

    @Test
    fun reviewProgressSyncs() {
        val phone = AppData(decks = listOf(deck("d", card("c", updatedAt = 300, repetitions = 2))))
        val desktop = AppData(decks = listOf(deck("d", card("c", updatedAt = 100, repetitions = 0))))
        val merged = mergeAppData(desktop, phone)
        assertEquals(2, merged.decks.single().cards.single().repetitions)
    }

    @Test
    fun deletedCardStaysDeleted() {
        val phone = AppData(decks = listOf(deck("d", card("c", updatedAt = 100))))
        val desktop = AppData(decks = listOf(deck("d")), deletedIds = mapOf("c" to 200L))
        val merged = mergeAppData(phone, desktop)
        assertTrue(merged.decks.single().cards.isEmpty())
    }

    @Test
    fun deletedDeckStaysDeleted() {
        val phone = AppData(decks = listOf(deck("d", card("c"))))
        val desktop = AppData(deletedIds = mapOf("d" to 200L))
        val merged = mergeAppData(phone, desktop)
        assertTrue(merged.decks.isEmpty())
    }

    @Test
    fun mergingTwiceChangesNothing() {
        val phone = AppData(decks = listOf(deck("a", card("c1")), deck("b")))
        val desktop = AppData(decks = listOf(deck("a", card("c2"))), deletedIds = mapOf("b" to 200L))
        val once = mergeAppData(phone, desktop)
        val twice = mergeAppData(once, desktop)
        assertEquals(once, twice)
    }
}
