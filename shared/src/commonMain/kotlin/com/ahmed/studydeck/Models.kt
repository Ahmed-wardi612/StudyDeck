package com.ahmed.studydeck

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class Flashcard(
    val id: String,
    val front: String,
    val back: String,
    // Spaced-repetition (SM-2) state, used by the review screen
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueAtMillis: Long = 0L,
)

@Serializable
data class Deck(
    val id: String,
    val name: String,
    val cards: List<Flashcard> = emptyList(),
    val examAtMillis: Long? = null,
) {
    fun dueCount(now: Long): Int = cards.count { it.dueAtMillis <= now }
}

@Serializable
data class AppData(
    val decks: List<Deck> = emptyList(),
)

fun newId(): String = "${currentTimeMillis()}-${Random.nextInt(0, Int.MAX_VALUE)}"
