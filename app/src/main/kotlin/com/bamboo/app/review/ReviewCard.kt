package com.bamboo.app.review

import kotlinx.serialization.Serializable

enum class RecallRating {
    Again,
    Hard,
    Good,
    Easy,
}

@Serializable
data class ReviewCard(
    val word: String,
    val traditional: String,
    val pinyin: String,
    val senses: List<String>,
    val createdAt: Long,
    val dueAt: Long,
    val intervalDays: Double = 0.0,
    val easeFactor: Double = 2.5,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val lastReviewedAt: Long? = null,
)

/**
 * A small SM-2-inspired scheduler. Again starts a ten-minute relearning step; the three
 * successful grades grow the interval from one day up to a year, with ease adjusting the pace.
 */
object ReviewScheduler {

    const val MIN_EASE = 1.3
    const val MAX_EASE = 2.8
    const val MAX_INTERVAL_DAYS = 365.0
    private const val DAY_MILLIS = 86_400_000L
    private const val AGAIN_INTERVAL_DAYS = 10.0 / (24 * 60)
    private const val MIN_INTERVAL_DAYS = AGAIN_INTERVAL_DAYS

    fun review(
        card: ReviewCard,
        rating: RecallRating,
        now: Long,
    ): ReviewCard {
        val previousEase = card.easeFactor.coerceIn(MIN_EASE, MAX_EASE)
        val nextEase = when (rating) {
            RecallRating.Again -> (previousEase - 0.20).coerceAtLeast(MIN_EASE)
            RecallRating.Hard -> (previousEase - 0.15).coerceAtLeast(MIN_EASE)
            RecallRating.Good -> previousEase
            RecallRating.Easy -> (previousEase + 0.15).coerceAtMost(MAX_EASE)
        }
        val intervalDays = when (rating) {
            RecallRating.Again -> AGAIN_INTERVAL_DAYS
            RecallRating.Hard -> {
                if (card.repetitions == 0) 0.5 else (card.intervalDays * 1.2).coerceAtLeast(1.0)
            }
            RecallRating.Good -> when (card.repetitions) {
                0 -> 1.0
                1 -> 3.0
                else -> card.intervalDays * nextEase
            }
            RecallRating.Easy -> when (card.repetitions) {
                0 -> 4.0
                1 -> 7.0
                else -> card.intervalDays * nextEase * 1.3
            }
        }.coerceIn(MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS)

        return card.copy(
            dueAt = now + (intervalDays * DAY_MILLIS).toLong(),
            intervalDays = intervalDays,
            easeFactor = nextEase,
            repetitions = if (rating == RecallRating.Again) 0 else card.repetitions + 1,
            lapses = card.lapses + if (rating == RecallRating.Again) 1 else 0,
            lastReviewedAt = now,
        )
    }
}
