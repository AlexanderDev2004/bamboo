package com.bamboo.app.ui.history

import com.bamboo.app.data.ScanSource
import com.bamboo.app.data.ScanSummary
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySearchTest {

    private fun scan(vararg lines: String) = ScanSummary(
        id = "scan",
        createdAt = 0,
        source = ScanSource.Camera,
        lines = lines.toList(),
    )

    @Test
    fun blankSearchMatchesEverything() {
        val page = scan("春眠不觉晓")
        assertTrue(matchesHistoryQuery(page, ""))
        assertTrue(matchesHistoryQuery(page, "   "))
    }

    @Test
    fun hanziFindsAPhraseAcrossRecognizedLines() {
        val page = scan("春眠不觉晓", "处处闻啼鸟")
        assertTrue(matchesHistoryQuery(page, "春眠"))
        assertTrue(matchesHistoryQuery(page, "啼鸟"))
        assertFalse(matchesHistoryQuery(page, "夜来"))
    }

    @Test
    fun latinIsCaseInsensitive() {
        val page = scan("Hello world")
        assertTrue(matchesHistoryQuery(page, "HELLO"))
        assertTrue(matchesHistoryQuery(page, "world"))
        assertFalse(matchesHistoryQuery(page, "goodbye"))
    }

    @Test
    fun everyTermMustAppearSomewhereOnThePage() {
        val page = scan("春眠不觉晓", "处处闻啼鸟")
        assertTrue(matchesHistoryQuery(page, "春眠 啼鸟"))
        assertFalse(matchesHistoryQuery(page, "春眠 夜来"))
    }
}
