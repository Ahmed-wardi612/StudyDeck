package com.ahmed.studydeck

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExamModeTest {
    private val now = 1_000_000_000L
    private val day = Scheduler.DAY_MILLIS

    private fun card(id: String, repetitions: Int) =
        Flashcard(id = id, front = "Q", back = "A", repetitions = repetitions)

    @Test
    fun daysUntilRoundsUp() {
        assertEquals(1, daysUntil(now + day / 2, now))
        assertEquals(3, daysUntil(now + 3 * day, now))
        assertEquals(0, daysUntil(now - day, now))
    }

    @Test
    fun intervalIsCappedToHalfTheTimeLeft() {
        assertEquals(5, capIntervalForExam(intervalDays = 15, examAtMillis = now + 10 * day, now = now))
    }

    @Test
    fun shortIntervalsAreNotChanged() {
        assertEquals(2, capIntervalForExam(intervalDays = 2, examAtMillis = now + 10 * day, now = now))
    }

    @Test
    fun noExamMeansNoCap() {
        assertEquals(15, capIntervalForExam(intervalDays = 15, examAtMillis = null, now = now))
    }

    @Test
    fun schedulerRespectsExamDate() {
        var c = card("1", repetitions = 0)
        repeat(3) { c = Scheduler.review(c, Rating.Good, now) } // interval grows to 15 days
        val reviewed = Scheduler.review(c, Rating.Good, now, examAtMillis = now + 8 * day)
        assertEquals(4, reviewed.intervalDays)
    }

    @Test
    fun readinessCountsLearnedSteps() {
        val deck = Deck(
            id = "d",
            name = "Deck",
            cards = listOf(card("1", repetitions = 3), card("2", repetitions = 0)),
            examAtMillis = now + 3 * day,
        )
        val plan = deck.examPlan(now)!!
        assertEquals(0.5f, plan.readiness)
        assertEquals(3, plan.daysLeft)
        assertEquals(1, plan.reviewsPerDay) // 3 steps left over 3 days
    }

    @Test
    fun noPlanAfterExamIsOver() {
        val deck = Deck(id = "d", name = "Deck", examAtMillis = now - 2 * day)
        assertNull(deck.examPlan(now))
    }
}
