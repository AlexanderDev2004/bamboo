package com.bamboo.dictionary

import org.junit.Assert.assertEquals
import org.junit.Test

class PinyinTest {

    @Test
    fun marksTheCorrectVowel() {
        assertEquals("hǎo", Pinyin.toneMarked("hao3"))
        assertEquals("hào", Pinyin.toneMarked("hao4"))
        assertEquals("liú", Pinyin.toneMarked("liu2"))
        assertEquals("guì", Pinyin.toneMarked("gui4"))
        assertEquals("shì", Pinyin.toneMarked("shi4"))
        assertEquals("lüè", Pinyin.toneMarked("lüe4"))
        assertEquals("nǚ", Pinyin.toneMarked("nu:3"))
        assertEquals("xī ān", Pinyin.toneMarked("Xi1 an1"))
        assertEquals("r", Pinyin.toneMarked("r5"))
    }

    @Test
    fun derivesPlainAndCompactSearchForms() {
        assertEquals("xue xi", Pinyin.plain("xué xí"))
        assertEquals("xuexi", Pinyin.compact("xué xí"))
        assertEquals("nu", Pinyin.plain("nǚ"))
        assertEquals("xi an", Pinyin.plain("xī ān"))
        assertEquals("xian", Pinyin.compact("xī ān"))
    }
}
