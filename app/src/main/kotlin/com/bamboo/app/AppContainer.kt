package com.bamboo.app

import android.app.Application
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.bamboo.app.character.CharacterMetadataStore
import com.bamboo.app.character.HskLevelStore
import com.bamboo.app.data.ReaderPositionStore
import com.bamboo.app.data.ScanRepository
import com.bamboo.app.data.ScanStore
import com.bamboo.app.data.UserDataRepository
import com.bamboo.app.domain.WordSegmenter
import com.bamboo.app.ocr.OcrProcessor
import com.bamboo.app.review.AnkiExportService
import com.bamboo.app.review.ReviewRepository
import com.bamboo.app.speech.SpeechController
import com.bamboo.dictionary.CedictDictionary
import com.bamboo.dictionary.DictionaryStats
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DictionaryState {
    data class Preparing(
        val progress: Float,
        val message: String = "Preparing the offline dictionary",
    ) : DictionaryState

    data class Ready(val stats: DictionaryStats) : DictionaryState
    data class Error(val message: String) : DictionaryState
}

class AppContainer(private val application: Application) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val databaseFile = File(application.filesDir, "dictionary/cedict.db")

    val userData = UserDataRepository(application)
    val scanStore = ScanStore(application)
    val readerPositions = ReaderPositionStore(application)
    val characterMetadata = CharacterMetadataStore(application)
    val hskLevels = HskLevelStore(application)
    val speech = SpeechController(application)
    val scanRepository = ScanRepository(OcrProcessor(application), scanStore)
    val reviewRepository = ReviewRepository(application)
    val ankiExport = AnkiExportService(application)

    private val _dictionaryState = MutableStateFlow<DictionaryState>(
        DictionaryState.Preparing(0f),
    )
    val dictionaryState: StateFlow<DictionaryState> = _dictionaryState.asStateFlow()

    private val _segmenter = MutableStateFlow<WordSegmenter?>(null)
    val segmenter: StateFlow<WordSegmenter?> = _segmenter.asStateFlow()

    @Volatile
    var dictionary: CedictDictionary? = null
        private set

    private var loadJob: Job? = null

    init {
        startDictionaryLoad(reset = false)
    }

    fun retryDictionary() {
        startDictionaryLoad(reset = true)
    }

    private fun startDictionaryLoad(reset: Boolean) {
        loadJob?.cancel()
        loadJob = scope.launch {
            try {
                if (reset) {
                    dictionary?.let { previous -> withContext(Dispatchers.IO) { previous.close() } }
                    dictionary = null
                    _segmenter.value = null
                    _dictionaryState.value = DictionaryState.Preparing(0f, "Resetting the dictionary")
                    withContext(Dispatchers.IO) {
                        databaseFile.delete()
                        File("${databaseFile.path}-wal").delete()
                        File("${databaseFile.path}-shm").delete()
                    }
                }
                openAndPrepare()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _dictionaryState.value = DictionaryState.Error(
                    error.message ?: "The dictionary could not be prepared",
                )
            }
        }
    }

    private suspend fun openAndPrepare() {
        _dictionaryState.value = DictionaryState.Preparing(0.01f, "Opening the local dictionary")
        var database: CedictDictionary? = null
        try {
            database = withContext(Dispatchers.IO) {
                CedictDictionary.open(BundledSQLiteDriver(), databaseFile.path)
            }
            if (!database.isReady) {
                withContext(Dispatchers.IO) {
                    application.assets.open("dictionary/cedict.txt.gz.bin").use { input ->
                        database.importCedict(input) { progress ->
                            _dictionaryState.value = DictionaryState.Preparing(
                                progress = 0.02f + progress * 0.93f,
                                message = "Building the offline index",
                            )
                        }
                    }
                }
            }
            _dictionaryState.value = DictionaryState.Preparing(0.97f, "Loading word index")
            val words = withContext(Dispatchers.IO) { database.headwords() }
            _segmenter.value = WordSegmenter(words)
            val stats = withContext(Dispatchers.IO) { database.stats() }
            this@AppContainer.dictionary = database
            _dictionaryState.value = DictionaryState.Ready(stats)
        } catch (error: Throwable) {
            database?.let { runCatching { it.close() } }
            throw error
        }
    }
}
