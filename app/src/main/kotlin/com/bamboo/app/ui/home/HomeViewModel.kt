package com.bamboo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.DictionaryState
import com.bamboo.app.data.ScanSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val dictionary: DictionaryState = DictionaryState.Preparing(0f),
    val scans: List<ScanSummary> = emptyList(),
    val recentWords: List<String> = emptyList(),
) {
    val latestScan: ScanSummary? get() = scans.firstOrNull()
}

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    val state = combine(
        container.dictionaryState,
        container.scanStore.scans,
        container.userData.recentWords,
    ) { dictionary, scans, words ->
        HomeUiState(dictionary = dictionary, scans = scans, recentWords = words)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun retryDictionary() = container.retryDictionary()
}
