package com.bamboo.app.review

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSchedulerTest {

    private val now = 1_800_000_000_000L

    @Test
    fun goodOnANewCardSchedulesTomorrow() {
        val result = ReviewScheduler.review(card(), RecallRating.Good, now)

        assertEquals(1.0, result.intervalDays, 0.0001)
        assertEquals(now + 86_400_000L, result.dueAt)
        assertEquals(1, result.repetitions)
        assertEquals(0, result.lapses)
        assertEquals(2.5, result.easeFactor, 0.0001)
        assertEquals(now, result.lastReviewedAt)
    }

    @Test
    fun easyStartsFurtherOutThanGood() {
        val good = ReviewScheduler.review(card(), RecallRating.Good, now)
        val easy = ReviewScheduler.review(card(), RecallRating.Easy, now)

        assertEquals(4.0, easy.intervalDays, 0.0001)
        assertTrue(easy.dueAt > good.dueAt)
    }

    @Test
    fun successfulReviewsGrowTheInterval() {
        val first = ReviewScheduler.review(card(), RecallRating.Good, now)
        val second = ReviewScheduler.review(first, RecallRating.Good, now)
        val third = ReviewScheduler.review(second, RecallRating.Good, now)

        assertEquals(1.0, first.intervalDays, 0.0001)
        assertEquals(3.0, second.intervalDays, 0.0001)
        assertEquals(7.5, third.intervalDays, 0.0001)
        assertEquals(3, third.repetitions)
    }

    @Test
    fun againStartsARelearningStepAndCountsTheLapse() {
        val reviewed = ReviewScheduler.review(
            card().copy(repetitions = 4, intervalDays = 20.0, easeFactor = 2.5),
            RecallRating.Again,
            now,
        )

        assertEquals(0, reviewed.repetitions)
        assertEquals(1, reviewed.lapses)
        assertEquals(10.0 / (24 * 60), reviewed.intervalDays, 0.00001)
        assertEquals(now + 600_000L, reviewed.dueAt)
        assertEquals(2.3, reviewed.easeFactor, 0.0001)
    }

    @Test
    fun hardIsAnEarlierReviewThanGoodForANewCard() {
        val hard = ReviewScheduler.review(card(), RecallRating.Hard, now)
        val good = ReviewScheduler.review(card(), RecallRating.Good, now)

        assertEquals(0.5, hard.intervalDays, 0.0001)
        assertTrue(hard.dueAt < good.dueAt)
        assertEquals(1, hard.repetitions)
        assertEquals(2.35, hard.easeFactor, 0.0001)
    }

    @Test
    fun easeFactorStaysInsideItsBounds() {
        var difficult = card().copy(easeFactor = 1.3)
        repeat(6) {
            difficult = ReviewScheduler.review(difficult, RecallRating.Again, now)
        }
        assertEquals(ReviewScheduler.MIN_EASE, difficult.easeFactor, 0.0001)

        val easy = ReviewScheduler.review(card().copy(easeFactor = 2.75), RecallRating.Easy, now)
        assertEquals(ReviewScheduler.MAX_EASE, easy.easeFactor, 0.0001)
    }

    @Test
    fun intervalIsCappedAtOneYear() {
        val result = ReviewScheduler.review(
            card().copy(repetitions = 8, intervalDays = 300.0, easeFactor = 2.5),
            RecallRating.Easy,
            now,
        )

        assertEquals(ReviewScheduler.MAX_INTERVAL_DAYS, result.intervalDays, 0.0001)
        assertEquals(now + 365L * 86_400_000L, result.dueAt)
    }

    private fun card(): ReviewCard = ReviewCard(
        word = "学习",
        traditional = "學習",
        pinyin = "xué xí",
        senses = listOf("to learn; to study"),
        createdAt = now,
        dueAt = now,
    )
}
