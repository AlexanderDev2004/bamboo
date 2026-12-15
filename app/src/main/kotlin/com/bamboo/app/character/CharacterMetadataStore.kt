package com.bamboo.app.character

import android.content.Context
import java.util.zip.GZIPInputStream

data class CharacterMetadata(
    val strokes: Int,
    val radicalNumber: Int,
    val hskLevel: Int? = null,
)

/**
 * Total stroke and Kangxi radical numbers from Unicode Unihan, plus the HSK 3.0 character
 * recognition level when the character is on that list. The bundled tables stay on the device.
 */
class CharacterMetadataStore(context: Context) {

    private val appContext = context.applicationContext
    private val metadata by lazy { load() }

    fun forCharacter(character: String): CharacterMetadata? {
        if (character.codePointCount(0, character.length) != 1) return null
        return metadata[character.codePointAt(0)]
    }

    private fun load(): Map<Int, CharacterMetadata> {
        val metadata = runCatching {
            readLines(UNIHAN_ASSET) { lines -> parseCharacterMetadata(lines) }.toMutableMap()
        }.getOrDefault(mutableMapOf())
        val hskLevels = runCatching {
            readLines(HSK_ASSET) { lines -> parseHskLevels(lines) }
        }.getOrDefault(emptyMap())
        hskLevels.forEach { (codePoint, level) ->
            metadata[codePoint]?.let { existing ->
                metadata[codePoint] = existing.copy(hskLevel = level)
            }
        }
        return metadata
    }

    private fun <T> readLines(asset: String, parse: (Sequence<String>) -> T): T =
        appContext.assets.open(asset).use { input ->
            GZIPInputStream(input).bufferedReader().useLines(parse)
        }

    private companion object {
        const val UNIHAN_ASSET = "character/unihan.txt.gz.bin"
        const val HSK_ASSET = "character/hsk3.txt.gz.bin"
    }
}

/** Parses `codepoint|strokes|radical` lines from the generated Unihan table. */
internal fun parseCharacterMetadata(lines: Sequence<String>): Map<Int, CharacterMetadata> {
    val parsed = HashMap<Int, CharacterMetadata>(24_000)
    for (line in lines) {
        val fields = line.split('|')
        if (fields.size != 3) continue
        val codePoint = fields[0].toIntOrNull(16) ?: continue
        val strokes = fields[1].toIntOrNull() ?: continue
        val radical = fields[2].toIntOrNull() ?: continue
        parsed[codePoint] = CharacterMetadata(strokes = strokes, radicalNumber = radical)
    }
    return parsed
}

/** Parses `codepoint|level` lines, where level 7 represents the combined HSK 7–9 band. */
internal fun parseHskLevels(lines: Sequence<String>): Map<Int, Int> {
    val parsed = HashMap<Int, Int>(3_200)
    for (line in lines) {
        val fields = line.split('|')
        if (fields.size != 2) continue
        val codePoint = fields[0].toIntOrNull(16) ?: continue
        val level = fields[1].toIntOrNull() ?: continue
        parsed[codePoint] = level
    }
    return parsed
}
