package com.bamboo.app.ui.review

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.review.RecallRating
import com.bamboo.app.review.ReviewCard
import com.bamboo.app.speech.SpeechState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReviewUiState(
    val loading: Boolean = true,
    val current: ReviewCard? = null,
    val totalDue: Int = 0,
    val reviewed: Int = 0,
    val totalCards: Int = 0,
    val filteredCards: Int = 0,
    val hskFilter: ReviewHskFilter = ReviewHskFilter.All,
    val revealed: Boolean = false,
    val saving: Boolean = false,
    val note: String = "",
    val nextDueAt: Long? = null,
    val speech: SpeechState = SpeechState.Initializing,
    val exporting: Boolean = false,
    val exportMessage: String? = null,
) {
    val complete: Boolean get() = !loading && totalDue > 0 && current == null
}

class ReviewViewModel(private val container: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(ReviewUiState())
    val state = _state.asStateFlow()

    private val hskFilter = MutableStateFlow(ReviewHskFilter.All)
    private var queue: List<ReviewCard> = emptyList()
    private var levelByWord: Map<String, Int?> = emptyMap()
    private var loadJob: Job? = null
    private var noteJob: Job? = null

    init {
        reload()
        viewModelScope.launch {
            container.speech.state.collect { speech ->
                _state.update { it.copy(speech = speech) }
            }
        }
    }

    fun refreshIfIdle() {
        val current = _state.value
        if (current.loading || current.current != null || current.saving) return
        reload()
    }

    fun setHskFilter(filter: ReviewHskFilter) {
        if (hskFilter.value == filter || _state.value.saving) return
        hskFilter.value = filter
        reload()
    }

    fun reveal() {
        _state.update { state ->
            if (state.current == null) state else state.copy(revealed = true)
        }
    }

    fun rate(rating: RecallRating) {
        val current = _state.value.current ?: return
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                container.reviewRepository.review(current.word, rating)
                val all = container.reviewRepository.cards.first()
                val filter = hskFilter.value
                val filtered = all.filter { card -> filter.matches(levelByWord[card.word]) }
                queue = queue.drop(1)
                _state.update {
                    it.copy(
                        current = queue.firstOrNull(),
                        reviewed = it.reviewed + 1,
                        totalCards = all.size,
                        filteredCards = filtered.size,
                        hskFilter = filter,
                        revealed = false,
                        saving = false,
                        note = "",
                        nextDueAt = filtered.minOfOrNull { card -> card.dueAt },
                    )
                }
                queue.firstOrNull()?.let { next -> loadNote(next.word) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update { it.copy(saving = false) }
            }
        }
    }

    fun speak(): Boolean {
        val word = _state.value.current?.word ?: return false
        return container.speech.speak(word)
    }

    fun exportToAnki(uri: Uri, resolver: ContentResolver) {
        if (_state.value.exporting) return
        _state.update { it.copy(exporting = true, exportMessage = null) }
        viewModelScope.launch {
            try {
                val cards = container.reviewRepository.cards.first()
                if (cards.isEmpty()) {
                    _state.update {
                        it.copy(exporting = false, exportMessage = "There are no cards to export.")
                    }
                    return@launch
                }
                val notes = cards.associate { card ->
                    card.word to container.userData.noteFor(card.word).first()
                }
                val count = container.ankiExport.export(
                    uri = uri,
                    resolver = resolver,
                    cards = cards,
                    notes = notes,
                )
                val noun = if (count == 1) "card" else "cards"
                _state.update {
                    it.copy(
                        exporting = false,
                        exportMessage = "Exported $count $noun with schedules. Turn on Import scheduling in Anki.",
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.update {
                    it.copy(
                        exporting = false,
                        exportMessage = error.message ?: "The deck could not be exported.",
                    )
                }
            }
        }
    }

    fun clearExportMessage() {
        _state.update { it.copy(exportMessage = null) }
    }

    private fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadDue() }
    }

    private suspend fun loadDue() {
        val all = container.reviewRepository.cards.first()
        val filter = hskFilter.value
        val levels = withContext(Dispatchers.IO) {
            all.associate { card -> card.word to container.hskLevels.levelFor(card.word) }
        }
        levelByWord = levels
        val filtered = all.filter { card -> filter.matches(levels[card.word]) }
        val now = System.currentTimeMillis()
        queue = filtered.filter { it.dueAt <= now }.sortedBy { it.dueAt }
        noteJob?.cancel()
        _state.value = ReviewUiState(
            loading = false,
            current = queue.firstOrNull(),
            totalDue = queue.size,
            totalCards = all.size,
            filteredCards = filtered.size,
            hskFilter = filter,
            nextDueAt = filtered.minOfOrNull { card -> card.dueAt },
            speech = container.speech.state.value,
        )
        queue.firstOrNull()?.let { card -> loadNote(card.word) }
    }

    private fun loadNote(word: String) {
        noteJob?.cancel()
        noteJob = viewModelScope.launch {
            val note = container.userData.noteFor(word).first()
            if (_state.value.current?.word == word) {
                _state.update { it.copy(note = note) }
            }
        }
    }
}
