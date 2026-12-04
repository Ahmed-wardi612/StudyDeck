package com.ahmed.studydeck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Exam countdown logic (pure Kotlin, shared by Android and Desktop)
// ---------------------------------------------------------------------------

/** A card counts as "learned" after this many successful reviews in a row. */
const val LEARNED_REPETITIONS = 3

/** How prepared the user is for a deck's exam. */
data class ExamPlan(
    val daysLeft: Int,
    val readiness: Float,
    val reviewsPerDay: Int,
)

/** Whole days from [now] until [target], rounded up. */
fun daysUntil(target: Long, now: Long): Int =
    ((target - now + Scheduler.DAY_MILLIS - 1) / Scheduler.DAY_MILLIS).toInt().coerceAtLeast(0)

/** Returns the exam plan, or null if no exam is set or the exam is already over. */
fun Deck.examPlan(now: Long): ExamPlan? {
    val examAt = examAtMillis ?: return null
    if (now >= examAt + Scheduler.DAY_MILLIS) return null

    val totalSteps = cards.size * LEARNED_REPETITIONS
    val doneSteps = cards.sumOf { minOf(it.repetitions, LEARNED_REPETITIONS) }
    val remainingSteps = totalSteps - doneSteps
    val daysLeft = daysUntil(examAt, now)

    return ExamPlan(
        daysLeft = daysLeft,
        readiness = if (totalSteps == 0) 0f else doneSteps.toFloat() / totalSteps,
        reviewsPerDay = if (remainingSteps == 0) 0 else ceil(remainingSteps.toDouble() / maxOf(daysLeft, 1)).toInt(),
    )
}

/**
 * Limits an interval so the card comes back at least once more before the exam:
 * it may be scheduled at most halfway between now and the exam.
 */
fun capIntervalForExam(intervalDays: Int, examAtMillis: Long?, now: Long): Int {
    if (examAtMillis == null || examAtMillis <= now) return intervalDays
    val daysLeft = daysUntil(examAtMillis, now)
    return minOf(intervalDays, maxOf(1, daysLeft / 2))
}

fun countdownText(daysLeft: Int): String = when (daysLeft) {
    0 -> "Exam today"
    1 -> "Exam tomorrow"
    else -> "Exam in $daysLeft days"
}

/** One-line summary for the deck list, e.g. "Exam in 5 days · 40% ready". */
fun Deck.examSummary(now: Long): String? =
    examPlan(now)?.let { "${countdownText(it.daysLeft)} · ${(it.readiness * 100).roundToInt()}% ready" }

// ---------------------------------------------------------------------------
// UI
// ---------------------------------------------------------------------------

@Composable
fun ExamPlanCard(
    deck: Deck,
    onSetExam: () -> Unit,
    onRemoveExam: () -> Unit,
) {
    val plan = deck.examPlan(currentTimeMillis())
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (plan == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Exam countdown", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Set an exam date and StudyDeck will plan your reviews so every card is ready in time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onSetExam) { Text("Set date") }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        countdownText(plan.daysLeft),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${(plan.readiness * 100).roundToInt()}% ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(progress = { plan.readiness }, modifier = Modifier.fillMaxWidth())
                Text(
                    if (plan.readiness >= 1f) {
                        "Every card is learned. Keep reviewing what's due to stay sharp."
                    } else {
                        "Review about ${plan.reviewsPerDay} ${if (plan.reviewsPerDay == 1) "card" else "cards"} a day to be ready in time."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    TextButton(onClick = onSetExam) { Text("Change date") }
                    TextButton(onClick = onRemoveExam) { Text("Remove") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDatePickerDialog(
    initialMillis: Long?,
    onDismiss: () -> Unit,
    onConfirm: (examAtMillis: Long) -> Unit,
) {
    val now = currentTimeMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = object : SelectableDates {
            // Only today and future dates
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= now - Scheduler.DAY_MILLIS
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let(onConfirm) },
                enabled = state.selectedDateMillis != null,
            ) { Text("Set exam") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    ) {
        DatePicker(state = state)
    }
}
