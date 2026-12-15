package com.bamboo.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PageCoverageTest {

    @Test
    fun countsUniqueDictionaryWordsAndKnownMatches() {
        val tokens = listOf(
            token("学习", inDictionary = true),
            token("学习", inDictionary = true),
            token("中文", inDictionary = true),
            token("我", inDictionary = false),
            token("，", clickable = false, inDictionary = false),
        )

        val coverage = pageCoverage(tokens, knownWords = setOf("学习"))

        assertEquals(1, coverage.known)
        assertEquals(2, coverage.total)
        assertEquals(50, coverage.percent)
        assertEquals(0.5f, coverage.fraction, 0.0001f)
    }

    @Test
    fun ignoresKnownWordsThatAreNotOnThePage() {
        val coverage = pageCoverage(
            listOf(token("学习", inDictionary = true)),
            knownWords = setOf("中文"),
        )

        assertEquals(0, coverage.known)
        assertEquals(1, coverage.total)
        assertEquals(0, coverage.percent)
    }

    @Test
    fun emptyPageHasNoCoverage() {
        val coverage = pageCoverage(emptyList(), knownWords = setOf("学习"))

        assertEquals(0, coverage.known)
        assertEquals(0, coverage.total)
        assertEquals(0, coverage.percent)
        assertEquals(0f, coverage.fraction, 0.0001f)
    }

    private fun token(
        text: String,
        clickable: Boolean = true,
        inDictionary: Boolean,
    ): WordToken = WordToken(
        text = text,
        start = 0,
        end = text.length,
        clickable = clickable,
        inDictionary = inDictionary,
    )
}
