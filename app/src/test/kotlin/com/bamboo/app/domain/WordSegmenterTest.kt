package com.bamboo.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordSegmenterTest {

    @Test
    fun chineseUsesTheLongestKnownWord() {
        val segmenter = WordSegmenter(setOf("学习", "机器", "机器学习", "中文"))
        val tokens = segmenter.segment("我爱机器学习。")

        assertEquals(listOf("我", "爱", "机器学习", "。"), tokens.map { it.text })
        assertTrue(tokens.first { it.text == "机器学习" }.inDictionary)
        assertFalse(tokens.first { it.text == "我" }.inDictionary)
        assertEquals("。", tokens.last().text)
        assertFalse(tokens.last().clickable)
    }

    @Test
    fun punctuationAndLatinRunsKeepTheirPositions() {
        val segmenter = WordSegmenter(setOf("你好", "世界"))
        val text = "hello 你好，世界！"
        val tokens = segmenter.segment(text)

        assertEquals(listOf("hello", " ", "你好", "，", "世界", "！"), tokens.map { it.text })
        assertEquals(text, tokens.joinToString("") { it.text })
        assertTrue(tokens.first { it.text == "hello" }.clickable)
    }

    @Test
    fun japaneseTextIsTokenizedByKuromoji() {
        val segmenter = WordSegmenter(setOf("学生"))
        val tokens = segmenter.segment("私は学生です")

        assertEquals(listOf("私", "は", "学生", "です"), tokens.map { it.text })
    }

    @Test
    fun japaneseReadingOnlyForWordsIpadicKnows() {
        val segmenter = WordSegmenter(emptySet())
        val reading = segmenter.japaneseReading("学生")
        assertTrue("Expected a katakana reading, got $reading", !reading.isNullOrBlank())
        assertEquals(null, segmenter.japaneseReading("学习"))
    }
}
