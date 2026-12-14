package com.bamboo.app.radicals

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KangxiRadicalsTest {

    @Test
    fun containsEveryKangxiRadicalInOrder() {
        assertEquals(214, KangxiRadicals.all.size)
        assertEquals((1..214).toList(), KangxiRadicals.all.map { it.number })
        assertEquals(214, KangxiRadicals.all.map { it.character }.distinct().size)
        assertTrue(
            KangxiRadicals.all.all {
                it.character.isNotBlank() && it.pinyin.isNotBlank() && it.english.isNotBlank()
            },
        )
    }

    @Test
    fun searchesByCharacterPinyinAndEnglish() {
        assertEquals(85, onlyMatch("水").number)
        assertEquals(85, onlyMatch("shui").number)
        assertEquals(85, onlyMatch("shuǐ").number)
        assertEquals(85, onlyMatch("water").number)
    }

    @Test
    fun ignoresCaseSpacingAndPunctuation() {
        assertEquals(192, onlyMatch("SACRIFICIAL WINE").number)
        assertEquals(172, onlyMatch("short-tailed bird").number)
    }

    @Test
    fun blankQueryReturnsAllAndUnknownQueryReturnsNone() {
        assertEquals(214, KangxiRadicals.search("   ").size)
        assertTrue(KangxiRadicals.search("zzzz").isEmpty())
    }

    private fun onlyMatch(query: String): KangxiRadical {
        val matches = KangxiRadicals.search(query)
        assertEquals("Expected one match for \"$query\", got $matches", 1, matches.size)
        return matches.single()
    }
}
