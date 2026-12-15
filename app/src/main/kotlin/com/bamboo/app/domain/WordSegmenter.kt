package com.bamboo.app.domain

data class WordToken(
    val text: String,
    val start: Int,
    val end: Int,
    val clickable: Boolean,
    val inDictionary: Boolean,
)

/**
 * Splits a scanned line into tappable words.
 *
 * Chinese lines use longest-match segmentation against the loaded dictionary, which handles
 * compounds that the IPADIC tokenizer does not know as a unit. Lines containing kana are
 * tokenized by Kuromoji's IPADIC model so Japanese text keeps its word boundaries. Kuromoji
 * also supplies the Japanese reading used by the offline Japanese text-to-speech voice.
 */
class WordSegmenter(private val dictionaryWords: Set<String>) {

    private val maxWordLength: Int =
        dictionaryWords.maxOfOrNull { it.length }?.coerceIn(1, 12) ?: 1

    private val kuromoji by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        com.atilika.kuromoji.ipadic.Tokenizer()
    }

    fun segment(text: String): List<WordToken> {
        if (text.isEmpty()) return emptyList()
        return if (text.any(::isKana)) segmentJapanese(text) else segmentChinese(text)
    }

    /**
     * Japanese reading in katakana for a word IPADIC recognizes as one unit. Chinese compounds
     * that IPADIC does not know return null rather than a misleading per-character reading.
     */
    fun japaneseReading(word: String): String? = runCatching {
        val tokens = kuromoji.tokenize(word)
        if (tokens.size != 1 || tokens.first().surface != word) return@runCatching null
        val value = tokens.first().reading
        if (value.isNullOrBlank() || value == "*") return@runCatching null
        value.takeIf { it != word }
    }.getOrNull()

    private fun segmentChinese(text: String): List<WordToken> {
        val tokens = ArrayList<WordToken>()
        var index = 0
        while (index < text.length) {
            val character = text[index]
            when {
                isHan(character) -> {
                    val longest = minOf(maxWordLength, text.length - index)
                    var length = 1
                    for (candidateLength in longest downTo 2) {
                        val candidate = text.substring(index, index + candidateLength)
                        if (candidate.all(::isHan) && dictionaryWords.contains(candidate)) {
                            length = candidateLength
                            break
                        }
                    }
                    val word = text.substring(index, index + length)
                    tokens += WordToken(
                        text = word,
                        start = index,
                        end = index + length,
                        clickable = true,
                        inDictionary = dictionaryWords.contains(word),
                    )
                    index += length
                }
                isWordCharacter(character) -> {
                    val start = index
                    while (index < text.length && isWordCharacter(text[index])) index++
                    val word = text.substring(start, index)
                    tokens += WordToken(word, start, index, clickable = true, inDictionary = dictionaryWords.contains(word))
                }
                else -> {
                    val start = index
                    while (index < text.length && !isHan(text[index]) && !isWordCharacter(text[index])) index++
                    tokens += WordToken(text.substring(start, index), start, index, clickable = false, inDictionary = false)
                }
            }
        }
        return tokens
    }

    private fun segmentJapanese(text: String): List<WordToken> {
        val japaneseTokens = runCatching { kuromoji.tokenize(text) }.getOrNull()
            ?: return segmentChinese(text)
        val tokens = ArrayList<WordToken>()
        var cursor = 0
        for (token in japaneseTokens) {
            val surface = token.surface
            if (surface.isEmpty()) continue
            val start = text.indexOf(surface, cursor)
            if (start < 0) return segmentChinese(text)
            if (start > cursor) {
                tokens += WordToken(text.substring(cursor, start), cursor, start, clickable = false, inDictionary = false)
            }
            val end = start + surface.length
            if (surface.all(::isHan)) {
                tokens += segmentChinese(surface).map { word ->
                    word.copy(start = word.start + start, end = word.end + start)
                }
            } else {
                tokens += WordToken(
                    text = surface,
                    start = start,
                    end = end,
                    clickable = surface.any { it.isLetterOrDigit() },
                    inDictionary = dictionaryWords.contains(surface),
                )
            }
            cursor = end
        }
        if (cursor < text.length) {
            tokens += WordToken(text.substring(cursor), cursor, text.length, clickable = false, inDictionary = false)
        }
        return tokens
    }

    private fun isHan(character: Char): Boolean =
        Character.UnicodeScript.of(character.code) == Character.UnicodeScript.HAN

    private fun isWordCharacter(character: Char): Boolean =
        character.isLetterOrDigit() || character == '\'' || character == '’' || character == '-'

    private fun isKana(character: Char): Boolean = when (character.code) {
        in 0x3040..0x309F, in 0x30A0..0x30FF, in 0xFF66..0xFF9F -> true
        else -> false
    }
}
