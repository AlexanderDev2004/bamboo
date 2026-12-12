package com.bamboo.app.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.domain.WordSegmenter
import com.bamboo.app.domain.WordToken
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReaderLineUi(val tokens: List<WordToken>)

data class ReaderUiState(
    val scan: ScanSummary? = null,
    val lines: List<ReaderLineUi> = emptyList(),
    val loading: Boolean = true,
)

class ReaderViewModel(
    private val container: AppContainer,
    private val scanId: String,
) : ViewModel() {

    val state = combine(
        container.scanStore.scan(scanId),
        container.segmenter,
    ) { scan, segmenter ->
        if (scan == null) {
            ReaderUiState(scan = null, loading = false)
        } else {
            ReaderUiState(
                scan = scan,
                lines = scan.lines.map { line ->
                    ReaderLineUi(segmenter?.segment(line) ?: fallbackTokens(line))
                },
                loading = false,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReaderUiState(),
    )

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            container.scanStore.delete(scanId)
            onDeleted()
        }
    }

    private fun fallbackTokens(line: String): List<WordToken> =
        WordSegmenter(emptySet()).segment(line)
}
