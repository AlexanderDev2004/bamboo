package com.bamboo.ocr

import java.io.InputStream

/**
 * The PP-OCRv5 character table. The exported model has one blank class followed by every
 * dictionary line and one trailing space class.
 */
class OcrCharset private constructor(private val characters: List<String>) {

    val size: Int get() = characters.size

    /** Returns null for the CTC blank class. */
    fun characterAt(classIndex: Int): String? = when {
        classIndex <= 0 -> null
        classIndex <= characters.size -> characters[classIndex - 1]
        classIndex == characters.size + 1 -> " "
        else -> null
    }

    companion object {
        fun parse(text: String): OcrCharset {
            val lines = text.split('\n')
                .map { it.removeSuffix("\r") }
                .toMutableList()
            // Keep a potential ideographic space at the start, but drop the final empty line.
            if (lines.isNotEmpty() && lines.last().isEmpty()) lines.removeAt(lines.lastIndex)
            require(lines.isNotEmpty()) { "The OCR character table is empty" }
            return OcrCharset(lines)
        }

        fun read(input: InputStream): OcrCharset =
            input.bufferedReader(Charsets.UTF_8).use { parse(it.readText()) }
    }
}
