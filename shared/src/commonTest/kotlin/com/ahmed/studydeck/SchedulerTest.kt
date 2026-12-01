package com.ahmed.studydeck

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SchedulerTest {
    private val now = 1_000_000_000L
    private val newCard = Flashcard(id = "1", front = "Q", back = "A", dueAtMillis = now)

    @Test
    fun firstGoodReviewSchedulesOneDay() {
        val reviewed = Scheduler.review(newCard, Rating.Good, now)
        assertEquals(1, reviewed.repetitions)
        assertEquals(1, reviewed.intervalDays)
        assertEquals(now + Scheduler.DAY_MILLIS, reviewed.dueAtMillis)
    }

    @Test
    fun secondGoodReviewSchedulesSixDays() {
        val first = Scheduler.review(newCard, Rating.Good, now)
        val second = Scheduler.review(first, Rating.Good, now)
        assertEquals(6, second.intervalDays)
    }

    @Test
    fun laterReviewsGrowByEaseFactor() {
        var card = newCard
        repeat(3) { card = Scheduler.review(card, Rating.Good, now) }
        assertEquals(15, card.intervalDays) // 6 * 2.5 = 15
    }

    @Test
    fun againResetsProgressAndRetriesSoon() {
        var card = newCard
        repeat(3) { card = Scheduler.review(card, Rating.Good, now) }
        val forgotten = Scheduler.review(card, Rating.Again, now)
        assertEquals(0, forgotten.repetitions)
        assertEquals(0, forgotten.intervalDays)
        assertTrue(forgotten.dueAtMillis < now + Scheduler.DAY_MILLIS)
        assertTrue(forgotten.easeFactor < card.easeFactor)
    }

    @Test
    fun easeFactorNeverDropsBelowMinimum() {
        var card = newCard
        repeat(20) { card = Scheduler.review(card, Rating.Again, now) }
        assertEquals(1.3, card.easeFactor)
    }

    @Test
    fun easyGivesLongerIntervalThanGood() {
        val good = Scheduler.review(newCard, Rating.Good, now)
        val easy = Scheduler.review(newCard, Rating.Easy, now)
        assertTrue(easy.intervalDays >= good.intervalDays)
    }
}
