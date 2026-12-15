package com.bamboo.app.ui.reader

import com.bamboo.dictionary.DictionaryEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderAnnotationTest {

    @Test
    fun prefersAnOrdinaryReadingOverASurname() {
        val entries = listOf(
            entry("Chūn", "surname Chun"),
            entry("chūn", "spring (season)", "gay", "joyful"),
        )

        assertEquals("chūn", entries.bestStudyEntry()?.pinyin)
    }

    @Test
    fun skipsVariantAndPlaceNameEntries() {
        val entries = listOf(
            entry("lào", "used in place names"),
            entry("yào", "variant of 要"),
            entry("lè", "happy", "cheerful", "to laugh"),
            entry("yuè", "music"),
        )

        assertEquals("lè", entries.bestStudyEntry()?.pinyin)
    }

    @Test
    fun prefersANeutralFinalSyllable() {
        val entries = listOf(
            entry("duō shǎo", "number; amount", "somewhat"),
            entry("duō shao", "how much?; how many?", "what number?"),
        )

        assertEquals("duō shao", entries.bestStudyEntry()?.pinyin)
    }

    @Test
    fun fallsBackWhenEveryEntryIsUnusual() {
        val surname = entry("Chūn", "surname Chun")

        assertEquals("Chūn", listOf(surname).bestStudyEntry()?.pinyin)
    }

    @Test
    fun keepsOnlyTheFirstSemicolonSeparatedSense() {
        val entry = entry("xué xí", "to learn; to study", "to acquire knowledge")

        assertEquals("to learn", entry.studyGloss())
    }

    @Test
    fun removesALeadingGrammaticalLabel() {
        val entry = entry("tí", "(bound form) to cry; to weep loudly")

        assertEquals("to cry", entry.studyGloss())
    }

    private fun entry(pinyin: String, vararg senses: String): DictionaryEntry = DictionaryEntry(
        id = 1,
        simplified = "学",
        traditional = "學",
        pinyin = pinyin,
        senses = senses.toList(),
    )
}
