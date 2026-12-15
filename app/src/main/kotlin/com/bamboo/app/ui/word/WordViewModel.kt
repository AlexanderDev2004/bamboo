package com.bamboo.app.ui.word

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.DictionaryState
import com.bamboo.app.review.ReviewCard
import com.bamboo.app.speech.SpeechState
import com.bamboo.dictionary.DictionaryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CharacterLookup(
    val character: String,
    val entry: DictionaryEntry?,
)

data class WordUiState(
    val word: String,
    val loading: Boolean = true,
    val entries: List<DictionaryEntry> = emptyList(),
    val characters: List<CharacterLookup> = emptyList(),
    val japaneseReading: String? = null,
    val speech: SpeechState = SpeechState.Initializing,
    val error: String? = null,
) {
    val notFound: Boolean get() = !loading && error == null && entries.isEmpty()
}

class WordViewModel(
    private val container: AppContainer,
    val word: String,
) : ViewModel() {

    private val _state = MutableStateFlow(WordUiState(word = word))
    val state = _state.asStateFlow()

    private val _note = MutableStateFlow("")
    val note = _note.asStateFlow()

    private val _noteSaved = MutableStateFlow(true)
    val noteSaved = _noteSaved.asStateFlow()

    val inReview = container.reviewRepository.cards
        .map { cards -> cards.any { it.word == word } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    val known = container.userData.knownWords
        .map { words -> word in words }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    private var noteEdited = false
    private var noteSaveJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = container.userData.noteFor(word).first()
            if (!noteEdited) _note.value = stored
        }
        viewModelScope.launch {
            container.speech.state.collect { speech ->
                _state.update { it.copy(speech = speech) }
            }
        }
        viewModelScope.launch {
            val dictionaryState = container.dictionaryState.first {
                it is DictionaryState.Ready || it is DictionaryState.Error
            }
            if (dictionaryState is DictionaryState.Error) {
                _state.update { it.copy(loading = false, error = dictionaryState.message) }
                return@launch
            }
            val dictionary = container.dictionary
            if (dictionary == null) {
                _state.update {
                    it.copy(loading = false, error = "The dictionary is not available.")
                }
                return@launch
            }
            val entries = withContext(Dispatchers.IO) { dictionary.lookup(word, 8) }
            val characters = withContext(Dispatchers.IO) {
                word.toCharArray()
                    .filter { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN }
                    .distinct()
                    .take(6)
                    .map { character ->
                        CharacterLookup(
                            character = character.toString(),
                            entry = dictionary.lookup(character.toString(), 1).firstOrNull(),
                        )
                    }
            }
            val reading = withContext(Dispatchers.IO) {
                val segmenter = container.segmenter.value
                val traditional = entries.firstOrNull()?.traditional
                val fromTraditional = traditional
                    ?.takeIf { it.isNotBlank() && it != word }
                    ?.let { segmenter?.japaneseReading(it) }
                fromTraditional?.takeIf { it.isNotBlank() }
                    ?: segmenter?.japaneseReading(word)
            }
            _state.update {
                it.copy(
                    loading = false,
                    entries = entries,
                    characters = characters,
                    japaneseReading = reading,
                    error = null,
                )
            }
            if (entries.isNotEmpty()) {
                container.userData.recordRecentWord(word)
            }
        }
    }

    fun onNoteChange(value: String) {
        noteEdited = true
        _note.value = value
        _noteSaved.value = false
        noteSaveJob?.cancel()
        noteSaveJob = viewModelScope.launch {
            container.userData.saveNote(word, value)
            _noteSaved.value = true
        }
    }

    fun speak(): Boolean {
        val spoken = _state.value.japaneseReading ?: word
        return container.speech.speak(spoken)
    }

    fun toggleKnown() {
        val markKnown = !known.value
        viewModelScope.launch {
            container.userData.setKnown(word, markKnown)
        }
    }

    fun addToReview() {
        val entry = _state.value.entries.firstOrNull() ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            container.reviewRepository.add(
                ReviewCard(
                    word = word,
                    traditional = entry.traditional,
                    pinyin = entry.pinyin,
                    senses = entry.senses.take(6),
                    createdAt = now,
                    dueAt = now,
                ),
            )
        }
    }
}
