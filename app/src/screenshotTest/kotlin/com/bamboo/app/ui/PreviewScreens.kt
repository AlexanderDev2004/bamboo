package com.bamboo.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.bamboo.app.DictionaryState
import com.bamboo.app.data.ScanSource
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.data.AppSettings
import com.bamboo.app.data.ThemeMode
import com.bamboo.app.domain.WordSegmenter
import com.bamboo.app.radicals.KangxiRadicals
import com.bamboo.app.review.ReviewCard
import com.bamboo.app.speech.SpeechState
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
import com.bamboo.app.ui.review.AnkiExportDialog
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

private fun readerState(): ReaderUiState {
    val segmenter = WordSegmenter(setOf("春眠", "不觉晓", "处处", "闻啼鸟", "夜来", "风雨声", "花落", "知多少"))
    return ReaderUiState(
        scan = sampleScan,
        lines = sampleScan.lines.map { ReaderLineUi(segmenter.segment(it)) },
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
            onBack = {},
            onSpeak = { true },
            onNoteChange = {},
            onCharacter = {},
            onSearchWord = {},
            onOpenSettings = {},
            onAddToReview = {},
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
            onBack = {},
            onSpeak = { true },
            onNoteChange = {},
            onCharacter = {},
            onSearchWord = {},
            onOpenSettings = {},
            onAddToReview = {},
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
                settings = AppSettings(theme = ThemeMode.System, ttsRate = 0.92f),
                dictionary = DictionaryState.Ready(sampleStats),
                speech = SpeechState.Ready("Japanese (Japan)", "ja-JP"),
            ),
            onThemeChange = {},
            onSpeechRatePreview = {},
            onSpeechRateCommit = {},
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
