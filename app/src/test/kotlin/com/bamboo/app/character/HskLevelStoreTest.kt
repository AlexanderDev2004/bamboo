package com.bamboo.app.character

import org.junit.Assert.assertEquals
import org.junit.Test

class HskLevelStoreTest {

    @Test
    fun parsesWordLevelsIncludingTheCombinedBand() {
        val levels = parseHskWordLevels(
            sequenceOf(
                "学习|1",
                "丁|7",
                "malformed",
                "|2",
                "学|x",
            ),
        )

        assertEquals(1, levels["学习"])
        assertEquals(7, levels["丁"])
        assertEquals(2, levels.size)
    }
}
