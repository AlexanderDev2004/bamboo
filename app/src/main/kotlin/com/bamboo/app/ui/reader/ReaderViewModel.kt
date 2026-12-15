package com.bamboo.app.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.data.ReaderPosition
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.domain.PageCoverage
import com.bamboo.app.domain.WordSegmenter
import com.bamboo.app.domain.WordToken
import com.bamboo.app.domain.pageCoverage
import com.bamboo.dictionary.DictionaryEntry
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderLineUi(
    val tokens: List<WordToken>,
    val japanese: Boolean = false,
)

/** A short reading and gloss shown over the page while study mode is on. */
data class WordAnnotation(
    val pinyin: String,
    val english: String,
)

data class ReaderUiState(
    val scan: ScanSummary? = null,
    val lines: List<ReaderLineUi> = emptyList(),
    val annotations: Map<String, WordAnnotation> = emptyMap(),
    val coverage: PageCoverage = PageCoverage(0, 0),
    val knownWords: Set<String> = emptySet(),
    val studyMode: Boolean = false,
    val showPinyin: Boolean = true,
    val scrollPosition: ReaderPosition? = null,
    val loading: Boolean = true,
)

class ReaderViewModel(
    private val container: AppContainer,
    private val scanId: String,
) : ViewModel() {

    private data class ScrollRestore(
        val position: ReaderPosition?,
        val loaded: Boolean,
    )

    private val annotationCache = mutableMapOf<String, WordAnnotation?>()
    private var emittedFirstPage = false
    private var deleted = false
    private val initialScroll = MutableStateFlow(ScrollRestore(position = null, loaded = false))

    init {
        viewModelScope.launch {
            val position = try {
                container.readerPositions.positionFor(scanId).first()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }
            initialScroll.value = ScrollRestore(position = position, loaded = true)
        }
    }

    val state = combine(
        container.scanStore.scan(scanId),
        container.segmenter,
        container.userData.knownWords,
        container.userData.settings,
        initialScroll,
    ) { scan, segmenter, knownWords, settings, scroll ->
        if (scan == null) {
            ReaderUiState(
                scan = null,
                knownWords = knownWords,
                studyMode = settings.studyMode,
                showPinyin = settings.showPinyin,
                scrollPosition = scroll.position,
                loading = false,
            )
        } else {
            val lines = scan.lines.map { line ->
                ReaderLineUi(
                    tokens = segmenter?.segment(line) ?: fallbackTokens(line),
                    japanese = line.any { character -> isKana(character) },
                )
            }
            ReaderUiState(
                scan = scan,
                lines = lines,
                coverage = pageCoverage(lines.flatMap { it.tokens }, knownWords),
                knownWords = knownWords,
                studyMode = settings.studyMode,
                showPinyin = settings.showPinyin,
                scrollPosition = scroll.position,
                loading = !scroll.loaded,
            )
        }
    }.transform { state ->
        if (state.lines.isEmpty()) {
            emit(state)
        } else {
            if (!emittedFirstPage) {
                emit(state)
                emittedFirstPage = true
            }
            emit(state.copy(annotations = annotationsFor(state.lines)))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReaderUiState(),
    )

    fun delete(onDeleted: () -> Unit) {
        deleted = true
        viewModelScope.launch {
            container.scanStore.delete(scanId)
            container.readerPositions.clear(scanId)
            onDeleted()
        }
    }

    fun toggleStudyMode() {
        val next = !state.value.studyMode
        viewModelScope.launch { container.userData.setStudyMode(next) }
    }

    fun saveScrollPosition(index: Int, offset: Int) {
        if (deleted) return
        viewModelScope.launch {
            if (deleted) return@launch
            val position = ReaderPosition(index, offset)
            container.readerPositions.save(scanId, position)
            initialScroll.value = ScrollRestore(position = position, loaded = true)
        }
    }

    private suspend fun annotationsFor(lines: List<ReaderLineUi>): Map<String, WordAnnotation> {
        val dictionary = container.dictionary ?: return emptyMap()
        val words = lines.asSequence()
            .filterNot { line -> line.japanese }
            .flatMap { line -> line.tokens.asSequence() }
            .filter { token -> token.inDictionary }
            .map { token -> token.text }
            .distinct()
            .toList()
        if (words.isEmpty()) return emptyMap()

        return withContext(Dispatchers.IO) {
            buildMap {
                for (word in words) {
                    if (word !in annotationCache) {
                        annotationCache[word] = dictionary.lookup(word, 8)
                            .bestStudyEntry()
                            ?.let { entry ->
                                WordAnnotation(
                                    pinyin = entry.pinyin,
                                    english = entry.studyGloss(),
                                )
                            }
                    }
                    annotationCache[word]?.let { annotation -> put(word, annotation) }
                }
            }
        }
    }

    private fun fallbackTokens(line: String): List<WordToken> =
        WordSegmenter(emptySet()).segment(line)

    /** Kana lines are Japanese; CC-CEDICT pinyin would be the wrong reading for them. */
    private fun isKana(character: Char): Boolean = when (character.code) {
        in 0x3040..0x309F, in 0x30A0..0x30FF, in 0xFF66..0xFF9F -> true
        else -> false
    }
}

/**
 * CC-CEDICT can list a surname, a variant, or a rare reading first. Prefer an ordinary
 * lowercase reading, then a neutral final syllable, then the entry with the most senses. The
 * first entry remains the fallback when every candidate is unusual.
 */
internal fun List<DictionaryEntry>.bestStudyEntry(): DictionaryEntry? {
    if (isEmpty()) return null
    val ordinary = filterNot { entry ->
        val sense = entry.primarySense.lowercase(Locale.ROOT).trim()
        sense.startsWith("surname") ||
            sense.startsWith("variant of") ||
            sense.startsWith("old variant of") ||
            sense.startsWith("used in place names") ||
            sense.startsWith("colloquial reading")
    }
    return (ordinary.ifEmpty { this }).maxByOrNull { entry ->
        val lowercaseReading = if (entry.pinyin.firstOrNull()?.isLowerCase() == true) 1 else 0
        val neutralFinal = if (entry.pinyin.hasNeutralFinalSyllable()) 1 else 0
        lowercaseReading * 100 + neutralFinal * 50 + entry.senses.size
    }
}

/** The first semicolon-separated sense, without a leading grammatical label, is enough. */
internal fun DictionaryEntry.studyGloss(): String {
    val first = primarySense
        .replace(LEADING_LABEL, "")
        .substringBefore(';')
        .trim()
    return first.ifBlank { primarySense.trim() }
}

private val LEADING_LABEL = Regex("^(\\([^)]*\\)\\s*)+")
private const val TONE_MARKED_VOWELS = "āáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜĀÁǍÀĒÉĚÈĪÍǏÌŌÓǑÒŪÚǓÙǕǗǙǛ"

private fun String.hasNeutralFinalSyllable(): Boolean {
    val finalSyllable = substringAfterLast(' ').lowercase(Locale.ROOT)
    return finalSyllable.any { it in "aeiouü" } &&
        finalSyllable.none { it in TONE_MARKED_VOWELS }
}
