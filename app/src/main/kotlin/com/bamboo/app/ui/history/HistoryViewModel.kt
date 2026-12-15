package com.bamboo.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.data.ScanSource
import com.bamboo.app.data.ScanSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
    All("All"),
    Camera("Camera"),
    Photos("Photos"),
    Lens("Lens"),
    ;

    fun matches(source: ScanSource): Boolean = when (this) {
        All -> true
        Camera -> source == ScanSource.Camera
        Photos -> source == ScanSource.Gallery
        Lens -> source == ScanSource.Lens || source == ScanSource.Text
    }
}

data class HistoryUiState(
    val scans: List<ScanSummary> = emptyList(),
    val visibleScans: List<ScanSummary> = emptyList(),
    val selectedFilter: HistoryFilter = HistoryFilter.All,
    val query: String = "",
    val loading: Boolean = true,
)

/**
 * Matches every whitespace-separated term somewhere on the page. Case is ignored so Latin
 * words can be found without matching caps exactly.
 */
internal fun matchesHistoryQuery(scan: ScanSummary, query: String): Boolean {
    val terms = query.trim().split(Regex("\\s+")).filter(String::isNotEmpty)
    if (terms.isEmpty()) return true
    return terms.all { term ->
        scan.lines.any { line -> line.contains(term, ignoreCase = true) }
    }
}

class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.All)
    private val query = MutableStateFlow("")

    val state = combine(
        container.scanStore.scans,
        filter,
        query,
    ) { scans, selectedFilter, currentQuery ->
        val fromSelectedSource = scans.filter { selectedFilter.matches(it.source) }
        HistoryUiState(
            scans = scans,
            visibleScans = fromSelectedSource.filter { matchesHistoryQuery(it, currentQuery) },
            selectedFilter = selectedFilter,
            query = currentQuery,
            loading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun selectFilter(selected: HistoryFilter) {
        filter.value = selected
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun delete(scanId: String) {
        viewModelScope.launch {
            runCatching {
                container.scanStore.delete(scanId)
                container.readerPositions.clear(scanId)
            }
        }
    }
}
