package com.bamboo.dictionary

import java.io.InputStream
import java.util.zip.GZIPInputStream

internal data class CedictRecord(
    val traditional: String,
    val simplified: String,
    val pinyin: String,
    val senses: List<String>,
    val classifiers: List<String>,
    val spacedHan: String,
    val pinyinSearch: String,
    val definitionSearch: String,
)

/**
 * Parses the CC-CEDICT text format:
 *
 * `傳統 传统 [chuan2 tong3] /tradition/traditional/`
 *
 * Lines beginning with `#` carry metadata, including the total entry count used for progress.
 */
internal object CedictParser {

    private val linePattern = Regex("^(\\S+)\\s+(\\S+)\\s+\\[([^\\]]*)]\\s+/(.*)/\\s*$")
    private val entryCount = Regex("^#!\\s*entries=(\\d+)")
    private val classifierPattern = Regex("^CL:(.+)$")
    private val classifierPinyin = Regex("\\[[^]]*]")

    fun headerEntryCount(line: String): Int? =
        entryCount.find(line)?.groupValues?.get(1)?.toIntOrNull()

    fun parseLine(line: String): CedictRecord? {
        val match = linePattern.matchEntire(line.trimEnd('\r')) ?: return null
        val traditional = match.groupValues[1].trim()
        val simplified = match.groupValues[2].trim()
        if (traditional.isEmpty() || simplified.isEmpty()) return null
        val pinyin = Pinyin.toneMarked(match.groupValues[3])
        val senses = splitDefinitions(match.groupValues[4])
        if (senses.isEmpty()) return null
        val classifiers = senses.mapNotNull { sense ->
            classifierPattern.matchEntire(sense)?.groupValues?.get(1)
                ?.let { classifierPinyin.replace(it, "") }
                ?.split('|')
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
                ?.distinct()
                ?.joinToString(" / ")
        }.distinct()
        val plain = Pinyin.plain(pinyin)
        val compact = plain.replace(" ", "")
        return CedictRecord(
            traditional = traditional,
            simplified = simplified,
            pinyin = pinyin,
            senses = senses,
            classifiers = classifiers,
            spacedHan = "${spacedCharacters(simplified)} ${spacedCharacters(traditional)}",
            pinyinSearch = if (compact == plain) plain else "$plain $compact",
            definitionSearch = senses.joinToString(" "),
        )
    }

    private fun splitDefinitions(raw: String): List<String> {
        val senses = ArrayList<String>()
        val current = StringBuilder()
        var escaped = false
        for (character in raw) {
            when {
                escaped -> {
                    if (character != '/') current.append('\\')
                    current.append(character)
                    escaped = false
                }
                character == '\\' -> escaped = true
                character == '/' -> {
                    current.toString().trim().takeIf(String::isNotEmpty)?.let(senses::add)
                    current.clear()
                }
                else -> current.append(character)
            }
        }
        if (escaped) current.append('\\')
        current.toString().trim().takeIf(String::isNotEmpty)?.let(senses::add)
        return senses
    }

    private fun spacedCharacters(value: String): String =
        value.codePoints()
            .toArray()
            .joinToString(" ") { codePoint -> String(Character.toChars(codePoint)) }
}

internal fun gzipInputStream(stream: InputStream): InputStream =
    GZIPInputStream(stream, 64 * 1024)
