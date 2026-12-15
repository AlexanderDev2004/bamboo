package com.bamboo.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.bamboo.app.DictionaryState
import com.bamboo.app.character.CharacterMetadata
import com.bamboo.app.data.ScanSource
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.data.AppSettings
import com.bamboo.app.data.ThemeMode
import com.bamboo.app.domain.WordSegmenter
import com.bamboo.app.domain.pageCoverage
import com.bamboo.app.radicals.KangxiRadicals
import com.bamboo.app.review.ReviewCard
import com.bamboo.app.speech.SpeechState
import com.bamboo.app.ui.character.CharacterScreen
import com.bamboo.app.ui.character.CharacterUiState
import com.bamboo.app.ui.components.TopDestination
import com.bamboo.app.ui.history.HistoryFilter
import com.bamboo.app.ui.history.HistoryScreen
import com.bamboo.app.ui.history.HistoryUiState
import com.bamboo.app.ui.home.HomeScreen
import com.bamboo.app.ui.home.HomeUiState
import com.bamboo.app.ui.radicals.RadicalsScreen
import com.bamboo.app.ui.radicals.RadicalsUiState
import com.bamboo.app.ui.reader.ReaderLineUi
import com.bamboo.app.ui.reader.ReaderScreen
import com.bamboo.app.ui.reader.ReaderUiState
import com.bamboo.app.ui.reader.WordAnnotation
import com.bamboo.app.ui.review.AnkiExportDialog
import com.bamboo.app.ui.review.ReviewHskFilter
import com.bamboo.app.ui.review.ReviewScreen
import com.bamboo.app.ui.review.ReviewUiState
import com.bamboo.app.ui.search.SearchScreen
import com.bamboo.app.ui.search.SearchUiState
import com.bamboo.app.ui.settings.SettingsScreen
import com.bamboo.app.ui.settings.SettingsUiState
import com.bamboo.app.ui.theme.BambooTheme
import com.bamboo.app.ui.word.CharacterLookup
import com.bamboo.app.ui.word.WordScreen
import com.bamboo.app.ui.word.WordUiState
import com.bamboo.dictionary.DictionaryEntry
import com.bamboo.dictionary.DictionaryStats

private val sampleStats = DictionaryStats(entries = 125_571, headwords = 198_918)

private val sampleScan = ScanSummary(
    id = "preview",
    createdAt = 1_766_000_000_000,
    source = ScanSource.Camera,
    lines = listOf("春眠不觉晓", "处处闻啼鸟", "夜来风雨声", "花落知多少"),
    imagePath = null,
)

private val olderScan = ScanSummary(
    id = "preview-2",
    createdAt = sampleScan.createdAt - 86_400_000,
    source = ScanSource.Gallery,
    lines = listOf("床前明月光", "疑是地上霜"),
    imagePath = null,
)

private val oldestScan = ScanSummary(
    id = "preview-3",
    createdAt = sampleScan.createdAt - 3 * 86_400_000,
    source = ScanSource.Lens,
    lines = listOf("今天天气很好", "我们去公园散步"),
    imagePath = null,
)

private val historyScans = listOf(sampleScan, olderScan, oldestScan)

private val studyEntry = DictionaryEntry(
    id = 1,
    simplified = "学习",
    traditional = "學習",
    pinyin = "xué xí",
    senses = listOf("to learn; to study"),
)

private val learnCharacter = DictionaryEntry(
    id = 10,
    simplified = "学",
    traditional = "學",
    pinyin = "xué",
    senses = listOf("to learn; to study"),
)

private val practiceCharacter = DictionaryEntry(
    id = 11,
    simplified = "习",
    traditional = "習",
    pinyin = "xí",
    senses = listOf("to practice; to study"),
)

private val sampleEntries = listOf(
    studyEntry,
    DictionaryEntry(2, "学校", "學校", "xué xiào", listOf("school")),
    DictionaryEntry(3, "学生", "學生", "xué shēng", listOf("student; pupil")),
    DictionaryEntry(4, "学问", "學問", "xué wèn", listOf("learning; knowledge")),
)

private val reviewCard = ReviewCard(
    word = "学习",
    traditional = "學習",
    pinyin = "xué xí",
    senses = listOf("to learn; to study", "to acquire knowledge"),
    createdAt = 1_766_000_000_000,
    dueAt = 1_766_000_000_000,
)

private fun readerState(
    studyMode: Boolean = false,
    showPinyin: Boolean = true,
): ReaderUiState {
    val segmenter = WordSegmenter(
        setOf("春", "眠", "不觉", "晓", "处处", "闻", "啼", "鸟", "夜", "来", "风雨", "声", "花", "落", "知", "多少"),
    )
    val lines = sampleScan.lines.map { ReaderLineUi(segmenter.segment(it)) }
    val knownWords = setOf("春", "夜", "风雨", "花")
    val annotations = mapOf(
        "春" to WordAnnotation("chūn", "spring (season)"),
        "眠" to WordAnnotation("mián", "to sleep"),
        "不觉" to WordAnnotation("bù jué", "unconsciously"),
        "晓" to WordAnnotation("xiǎo", "dawn"),
        "处处" to WordAnnotation("chù chù", "everywhere"),
        "闻" to WordAnnotation("wén", "to hear"),
        "啼" to WordAnnotation("tí", "to cry"),
        "鸟" to WordAnnotation("niǎo", "bird"),
        "夜" to WordAnnotation("yè", "night"),
        "来" to WordAnnotation("lái", "to come"),
        "风雨" to WordAnnotation("fēng yǔ", "wind and rain"),
        "声" to WordAnnotation("shēng", "sound"),
        "花" to WordAnnotation("huā", "flower"),
        "落" to WordAnnotation("luò", "to fall or drop"),
        "知" to WordAnnotation("zhī", "to know"),
        "多少" to WordAnnotation("duō shao", "how much?"),
    )
    return ReaderUiState(
        scan = sampleScan,
        lines = lines,
        annotations = annotations,
        coverage = pageCoverage(lines.flatMap { it.tokens }, knownWords),
        knownWords = knownWords,
        studyMode = studyMode,
        showPinyin = showPinyin,
        loading = false,
    )
}

@PreviewTest
@Preview(name = "Home", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HomePreview() {
    BambooTheme(ThemeMode.Light) {
        HomeScreen(
            state = HomeUiState(
                dictionary = DictionaryState.Ready(sampleStats),
                scans = listOf(sampleScan, olderScan),
                recentWords = listOf("学习", "你好", "中国", "朋友"),
            ),
            onScan = {},
            onSearch = {},
            onOpenSettings = {},
            onOpenScan = {},
            onHistory = {},
            onWord = {},
            onRetryDictionary = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Reader", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReaderPreview() {
    BambooTheme(ThemeMode.Light) {
        ReaderScreen(
            state = readerState(),
            onBack = {},
            onWord = {},
            onSearch = {},
            onDelete = {},
            onToggleStudyMode = {},
            onSaveScrollPosition = { _, _ -> },
        )
    }
}

@PreviewTest
@Preview(name = "Reader study", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReaderStudyPreview() {
    BambooTheme(ThemeMode.Light) {
        ReaderScreen(
            state = readerState(studyMode = true),
            onBack = {},
            onWord = {},
            onSearch = {},
            onDelete = {},
            onToggleStudyMode = {},
            onSaveScrollPosition = { _, _ -> },
        )
    }
}

@PreviewTest
@Preview(name = "Reader no pinyin", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReaderNoPinyinPreview() {
    BambooTheme(ThemeMode.Light) {
        ReaderScreen(
            state = readerState(showPinyin = false),
            onBack = {},
            onWord = {},
            onSearch = {},
            onDelete = {},
            onToggleStudyMode = {},
            onSaveScrollPosition = { _, _ -> },
        )
    }
}

@PreviewTest
@Preview(name = "Word", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun WordPreview() {
    BambooTheme(ThemeMode.Light) {
        WordScreen(
            state = WordUiState(
                word = "学习",
                loading = false,
                entries = listOf(studyEntry),
                characters = listOf(
                    CharacterLookup("学", learnCharacter),
                    CharacterLookup("习", practiceCharacter),
                ),
                japaneseReading = null,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            note = "Saw this in the first paragraph.",
            noteSaved = true,
            inReview = false,
            known = false,
            onBack = {},
            onSpeak = { true },
            onNoteChange = {},
            onCharacter = {},
            onSearchWord = {},
            onOpenSettings = {},
            onAddToReview = {},
            onToggleKnown = {},
        )
    }
}

@PreviewTest
@Preview(name = "Word dark", widthDp = 390, heightDp = 844, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WordDarkPreview() {
    BambooTheme(ThemeMode.Dark) {
        WordScreen(
            state = WordUiState(
                word = "学习",
                loading = false,
                entries = listOf(studyEntry),
                characters = emptyList(),
                japaneseReading = null,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            note = "",
            noteSaved = true,
            inReview = true,
            known = true,
            onBack = {},
            onSpeak = { true },
            onNoteChange = {},
            onCharacter = {},
            onSearchWord = {},
            onOpenSettings = {},
            onAddToReview = {},
            onToggleKnown = {},
        )
    }
}

@PreviewTest
@Preview(name = "Character", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun CharacterPreview() {
    BambooTheme(ThemeMode.Light) {
        CharacterScreen(
            state = CharacterUiState(
                character = "学",
                loading = false,
                entries = listOf(learnCharacter),
                metadata = CharacterMetadata(strokes = 8, radicalNumber = 39, hskLevel = 1),
                radical = KangxiRadicals.all.first { it.number == 39 },
                words = sampleEntries.drop(1),
            ),
            onBack = {},
            onWord = {},
        )
    }
}

@PreviewTest
@Preview(name = "Review", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReviewPreview() {
    BambooTheme(ThemeMode.Light) {
        ReviewScreen(
            state = ReviewUiState(
                loading = false,
                current = reviewCard,
                totalDue = 4,
                reviewed = 1,
                totalCards = 12,
                nextDueAt = 1_766_200_000_000,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            onRefresh = {},
            onReveal = {},
            onRate = {},
            onSpeak = { true },
            onBrowse = {},
            onExport = {},
            onExportMessageShown = {},
            onHskFilterChange = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Review HSK filter", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReviewHskFilterPreview() {
    BambooTheme(ThemeMode.Light) {
        ReviewScreen(
            state = ReviewUiState(
                loading = false,
                current = reviewCard,
                totalDue = 2,
                reviewed = 0,
                totalCards = 12,
                filteredCards = 3,
                hskFilter = ReviewHskFilter.Hsk1,
                nextDueAt = 1_766_200_000_000,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            onRefresh = {},
            onReveal = {},
            onRate = {},
            onSpeak = { true },
            onBrowse = {},
            onExport = {},
            onExportMessageShown = {},
            onHskFilterChange = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Review answer", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReviewAnswerPreview() {
    BambooTheme(ThemeMode.Light) {
        ReviewScreen(
            state = ReviewUiState(
                loading = false,
                current = reviewCard,
                totalDue = 4,
                reviewed = 1,
                totalCards = 12,
                revealed = true,
                note = "Used in the first line of the poem.",
                nextDueAt = 1_766_200_000_000,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            onRefresh = {},
            onReveal = {},
            onRate = {},
            onSpeak = { true },
            onBrowse = {},
            onExport = {},
            onExportMessageShown = {},
            onHskFilterChange = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Review answer dark", widthDp = 390, heightDp = 844, showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReviewAnswerDarkPreview() {
    BambooTheme(ThemeMode.Dark) {
        ReviewScreen(
            state = ReviewUiState(
                loading = false,
                current = reviewCard,
                totalDue = 4,
                reviewed = 1,
                totalCards = 12,
                revealed = true,
                note = "Used in the first line of the poem.",
                nextDueAt = 1_766_200_000_000,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            onRefresh = {},
            onReveal = {},
            onRate = {},
            onSpeak = { true },
            onBrowse = {},
            onExport = {},
            onExportMessageShown = {},
            onHskFilterChange = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Review caught up", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun ReviewCaughtUpPreview() {
    BambooTheme(ThemeMode.Light) {
        ReviewScreen(
            state = ReviewUiState(
                loading = false,
                totalCards = 12,
                nextDueAt = 1_766_200_000_000,
                speech = SpeechState.Ready("Japanese voice", "ja-JP"),
            ),
            onRefresh = {},
            onReveal = {},
            onRate = {},
            onSpeak = { true },
            onBrowse = {},
            onExport = {},
            onExportMessageShown = {},
            onHskFilterChange = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Anki export dialog", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AnkiExportDialogPreview() {
    BambooTheme(ThemeMode.Light) {
        AnkiExportDialog(onDismiss = {}, onConfirm = {})
    }
}

@PreviewTest
@Preview(name = "Browse", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun BrowsePreview() {
    BambooTheme(ThemeMode.Light) {
        SearchScreen(
            state = SearchUiState(
                query = "学",
                results = sampleEntries,
                hasSearched = true,
                dictionaryReady = true,
            ),
            onQueryChange = {},
            onSearchNow = {},
            onQuickQuery = {},
            onWord = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Settings", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun SettingsPreview() {
    BambooTheme(ThemeMode.Light) {
        SettingsScreen(
            state = SettingsUiState(
                settings = AppSettings(theme = ThemeMode.System, ttsRate = 0.92f, showPinyin = true),
                dictionary = DictionaryState.Ready(sampleStats),
                speech = SpeechState.Ready("Japanese (Japan)", "ja-JP"),
            ),
            onThemeChange = {},
            onSpeechRatePreview = {},
            onSpeechRateCommit = {},
            onShowPinyinChange = {},
            onTestVoice = {},
            onRetryDictionary = {},
            onClearLocalData = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "History", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HistoryPreview() {
    BambooTheme(ThemeMode.Light) {
        HistoryScreen(
            state = HistoryUiState(
                scans = historyScans,
                visibleScans = historyScans,
                selectedFilter = HistoryFilter.All,
                loading = false,
            ),
            onBack = {},
            onOpenScan = {},
            onDeleteScan = {},
            onScan = {},
            onFilterChange = {},
            onQueryChange = {},
        )
    }
}

@PreviewTest
@Preview(name = "History camera", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HistoryCameraPreview() {
    BambooTheme(ThemeMode.Light) {
        HistoryScreen(
            state = HistoryUiState(
                scans = historyScans,
                visibleScans = historyScans.filter { it.source == ScanSource.Camera },
                selectedFilter = HistoryFilter.Camera,
                loading = false,
            ),
            onBack = {},
            onOpenScan = {},
            onDeleteScan = {},
            onScan = {},
            onFilterChange = {},
            onQueryChange = {},
        )
    }
}

@PreviewTest
@Preview(name = "History filtered empty", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HistoryFilteredEmptyPreview() {
    BambooTheme(ThemeMode.Light) {
        HistoryScreen(
            state = HistoryUiState(
                scans = historyScans,
                visibleScans = emptyList(),
                selectedFilter = HistoryFilter.Photos,
                loading = false,
            ),
            onBack = {},
            onOpenScan = {},
            onDeleteScan = {},
            onScan = {},
            onFilterChange = {},
            onQueryChange = {},
        )
    }
}

@PreviewTest
@Preview(name = "History search", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HistorySearchPreview() {
    BambooTheme(ThemeMode.Light) {
        HistoryScreen(
            state = HistoryUiState(
                scans = historyScans,
                visibleScans = listOf(sampleScan),
                selectedFilter = HistoryFilter.All,
                query = "春眠",
                loading = false,
            ),
            onBack = {},
            onOpenScan = {},
            onDeleteScan = {},
            onScan = {},
            onFilterChange = {},
            onQueryChange = {},
        )
    }
}

@PreviewTest
@Preview(name = "History search empty", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HistorySearchEmptyPreview() {
    BambooTheme(ThemeMode.Light) {
        HistoryScreen(
            state = HistoryUiState(
                scans = historyScans,
                visibleScans = emptyList(),
                selectedFilter = HistoryFilter.All,
                query = "winter",
                loading = false,
            ),
            onBack = {},
            onOpenScan = {},
            onDeleteScan = {},
            onScan = {},
            onFilterChange = {},
            onQueryChange = {},
        )
    }
}

@PreviewTest
@Preview(name = "History empty", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HistoryEmptyPreview() {
    BambooTheme(ThemeMode.Light) {
        HistoryScreen(
            state = HistoryUiState(scans = emptyList(), visibleScans = emptyList(), loading = false),
            onBack = {},
            onOpenScan = {},
            onDeleteScan = {},
            onScan = {},
            onFilterChange = {},
            onQueryChange = {},
        )
    }
}

@PreviewTest
@Preview(name = "Radicals", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun RadicalsPreview() {
    BambooTheme(ThemeMode.Light) {
        RadicalsScreen(
            state = RadicalsUiState(),
            onQueryChange = {},
            onCharacter = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Radicals search", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun RadicalsSearchPreview() {
    BambooTheme(ThemeMode.Light) {
        RadicalsScreen(
            state = RadicalsUiState(
                query = "water",
                results = KangxiRadicals.search("water"),
            ),
            onQueryChange = {},
            onCharacter = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Radicals search empty", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun RadicalsSearchEmptyPreview() {
    BambooTheme(ThemeMode.Light) {
        RadicalsScreen(
            state = RadicalsUiState(
                query = "dragonfruit",
                results = KangxiRadicals.search("dragonfruit"),
            ),
            onQueryChange = {},
            onCharacter = {},
            onDestinationSelected = {},
        )
    }
}

@PreviewTest
@Preview(name = "Home preparing", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun HomePreparingPreview() {
    BambooTheme(ThemeMode.Light) {
        HomeScreen(
            state = HomeUiState(
                dictionary = DictionaryState.Preparing(0.42f, "Building the offline index"),
                scans = emptyList(),
                recentWords = emptyList(),
            ),
            onScan = {},
            onSearch = {},
            onOpenSettings = {},
            onOpenScan = {},
            onHistory = {},
            onWord = {},
            onRetryDictionary = {},
            onDestinationSelected = {},
        )
    }
}
