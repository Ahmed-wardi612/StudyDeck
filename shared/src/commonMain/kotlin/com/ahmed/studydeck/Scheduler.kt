package com.ahmed.studydeck

import kotlin.math.max
import kotlin.math.roundToInt

/** How well the user remembered a card. [quality] follows the SM-2 scale (0–5). */
enum class Rating(val quality: Int, val label: String) {
    Again(quality = 1, label = "Again"),
    Hard(quality = 3, label = "Hard"),
    Good(quality = 4, label = "Good"),
    Easy(quality = 5, label = "Easy"),
}

/**
 * Spaced-repetition scheduling based on the SM-2 algorithm.
 * Pure Kotlin with no platform code, so the same logic runs on Android and Desktop.
 */
object Scheduler {
    const val MINUTE_MILLIS = 60_000L
    const val DAY_MILLIS = 24 * 60 * MINUTE_MILLIS

    private const val MIN_EASE = 1.3
    private const val EASY_BONUS = 1.3
    private const val RETRY_DELAY_MILLIS = 10 * MINUTE_MILLIS

    /**
     * Returns the card with its schedule updated after being rated at [now].
     * If [examAtMillis] is set, intervals are shortened so the card is reviewed again before the exam.
     */
    fun review(card: Flashcard, rating: Rating, now: Long, examAtMillis: Long? = null): Flashcard {
        val q = rating.quality
        val newEase = max(MIN_EASE, card.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)))

        if (rating == Rating.Again) {
            // Forgotten: start over and show it again soon
            return card.copy(
                easeFactor = newEase,
                repetitions = 0,
                intervalDays = 0,
                dueAtMillis = now + RETRY_DELAY_MILLIS,
            )
        }

        val repetitions = card.repetitions + 1
        val baseInterval = when (repetitions) {
            1 -> 1
            2 -> 6
            else -> (card.intervalDays * newEase).roundToInt()
        }
        val normalInterval = when (rating) {
            Rating.Easy -> (baseInterval * EASY_BONUS).roundToInt()
            else -> baseInterval
        }.coerceAtLeast(1)
        val interval = capIntervalForExam(normalInterval, examAtMillis, now)

        return card.copy(
            easeFactor = newEase,
            repetitions = repetitions,
            intervalDays = interval,
            dueAtMillis = now + interval * DAY_MILLIS,
        )
    }

    /** Short label for when the card would come back, e.g. "10m", "1d", "2w". */
    fun previewLabel(card: Flashcard, rating: Rating, now: Long, examAtMillis: Long? = null): String {
        val delayMillis = review(card, rating, now, examAtMillis).dueAtMillis - now
        val minutes = delayMillis / MINUTE_MILLIS
        val days = delayMillis / DAY_MILLIS
        return when {
            days < 1 -> "${minutes}m"
            days < 14 -> "${days}d"
            days < 60 -> "${days / 7}w"
            else -> "${days / 30}mo"
        }
    }
}
