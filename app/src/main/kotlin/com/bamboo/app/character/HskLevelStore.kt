package com.bamboo.app.character

import android.content.Context
import java.util.zip.GZIPInputStream

/**
 * HSK 3.0 word levels. A word listed at several levels keeps its earliest level; HSK 7–9 is
 * stored as 7. Words outside the official 11,000-word list return null.
 */
class HskLevelStore(context: Context) {

    private val appContext = context.applicationContext
    private val levels by lazy { load() }

    fun levelFor(word: String): Int? = levels[word.trim()]

    private fun load(): Map<String, Int> = runCatching {
        appContext.assets.open(ASSET).use { input ->
            GZIPInputStream(input).bufferedReader().useLines { lines ->
                parseHskWordLevels(lines)
            }
        }
    }.getOrDefault(emptyMap())

    private companion object {
        const val ASSET = "character/hsk3_words.txt.gz.bin"
    }
}

/** Parses `word|level` lines from the generated HSK 3.0 word table. */
internal fun parseHskWordLevels(lines: Sequence<String>): Map<String, Int> {
    val parsed = HashMap<String, Int>(11_000)
    for (line in lines) {
        val separator = line.lastIndexOf('|')
        if (separator <= 0) continue
        val word = line.substring(0, separator).trim()
        val level = line.substring(separator + 1).toIntOrNull() ?: continue
        if (word.isNotEmpty()) parsed[word] = level
    }
    return parsed
}
