package com.bamboo.dictionary

import java.text.Normalizer

/** Converts CC-CEDICT's numbered pinyin into tone-marked and plain search forms. */
internal object Pinyin {

    private val syllable = Regex("^([A-Za-züÜ:]+)([0-9])?$")
    private val toneMarks = mapOf(
        'a' to listOf('ā', 'á', 'ǎ', 'à'),
        'e' to listOf('ē', 'é', 'ě', 'è'),
        'i' to listOf('ī', 'í', 'ǐ', 'ì'),
        'o' to listOf('ō', 'ó', 'ǒ', 'ò'),
        'u' to listOf('ū', 'ú', 'ǔ', 'ù'),
        'ü' to listOf('ǖ', 'ǘ', 'ǚ', 'ǜ'),
    )

    fun toneMarked(numbered: String): String =
        numbered.trim().split(Regex("\\s+")).joinToString(" ") { formatSyllable(it) }

    /**
     * Lower-case pinyin without tones, separated by spaces. ü is written as u so searches can
     * accept either keyboard form.
     */
    fun plain(toneMarked: String): String =
        Normalizer.normalize(toneMarked, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
            .replace('ü', 'u')
            .replace(Regex("[^a-z0-9 ]"), "")
            .trim()

    fun compact(toneMarked: String): String = plain(toneMarked).replace(" ", "")

    private fun formatSyllable(token: String): String {
        val match = syllable.matchEntire(token) ?: return token.lowercase()
        var letters = match.groupValues[1].lowercase().replace("u:", "ü").replace('v', 'ü')
        val tone = match.groupValues[2].toIntOrNull() ?: 0
        if (tone !in 1..4) return letters
        val index = when {
            'a' in letters -> letters.indexOf('a')
            'o' in letters -> letters.indexOf('o')
            'e' in letters -> letters.indexOf('e')
            letters.contains("iu") -> letters.indexOf('u')
            letters.contains("ui") -> letters.indexOf('i')
            else -> letters.indexOfLast { it in "aeiouü" }
        }
        if (index < 0) return letters
        val marked = toneMarks[letters[index]]?.get(tone - 1)
        if (marked != null) {
            letters = letters.replaceRange(index, index + 1, marked.toString())
        }
        return letters
    }
}
