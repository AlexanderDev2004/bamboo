package com.bamboo.app.ui.review

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewHskFilterTest {

    @Test
    fun allMatchesEveryLevelAndUnlisted() {
        assertTrue(ReviewHskFilter.All.matches(1))
        assertTrue(ReviewHskFilter.All.matches(7))
        assertTrue(ReviewHskFilter.All.matches(null))
    }

    @Test
    fun eachHskBandMatchesOnlyItsOwnLevel() {
        assertTrue(ReviewHskFilter.Hsk1.matches(1))
        assertFalse(ReviewHskFilter.Hsk1.matches(2))
        assertFalse(ReviewHskFilter.Hsk1.matches(null))

        assertTrue(ReviewHskFilter.Hsk7To9.matches(7))
        assertFalse(ReviewHskFilter.Hsk7To9.matches(6))
        assertFalse(ReviewHskFilter.Hsk7To9.matches(null))
    }

    @Test
    fun unlistedMatchesWordsOutsideTheHskList() {
        assertTrue(ReviewHskFilter.Unlisted.matches(null))
        assertFalse(ReviewHskFilter.Unlisted.matches(1))
    }
}
