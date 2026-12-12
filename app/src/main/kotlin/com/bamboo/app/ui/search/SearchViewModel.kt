package com.bamboo.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.DictionaryState
import com.bamboo.dictionary.DictionaryEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<DictionaryEntry> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
    val dictionaryReady: Boolean = false,
)

class SearchViewModel(
    private val container: AppContainer,
    initialQuery: String? = null,
) : ViewModel() {

    private val queryFlow = MutableStateFlow(initialQuery.orEmpty())
    private val _state = MutableStateFlow(SearchUiState(query = initialQuery.orEmpty()))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            container.dictionaryState.collect { dictionary ->
                val ready = dictionary is DictionaryState.Ready
                _state.update { current ->
                    current.copy(
                        dictionaryReady = ready,
                        error = when (dictionary) {
                            is DictionaryState.Error -> dictionary.message
                            else -> null
                        },
                    )
                }
                if (ready && queryFlow.value.isNotBlank()) {
                    performSearch(queryFlow.value.trim())
                }
            }
        }
        viewModelScope.launch {
            queryFlow.collectLatest { raw ->
                val query = raw.trim()
                if (query.isEmpty()) {
                    _state.update {
                        it.copy(results = emptyList(), isSearching = false, hasSearched = false)
                    }
                } else {
                    delay(240)
                    performSearch(query)
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        queryFlow.value = value
        _state.update { it.copy(query = value, isSearching = value.isNotBlank()) }
    }

    fun searchNow() {
        viewModelScope.launch { performSearch(queryFlow.value.trim()) }
    }

    private suspend fun performSearch(query: String) {
        if (query.isEmpty()) return
        if (container.dictionary == null) {
            _state.update {
                it.copy(
                    isSearching = false,
                    error = "The dictionary is still preparing. Try again in a moment.",
                )
            }
            return
        }
        _state.update { it.copy(isSearching = true, error = null) }
        val results = runCatching { container.dictionary!!.search(query, 60) }
            .getOrElse { error ->
                _state.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        error = error.message ?: "The search could not be completed.",
                    )
                }
                return
            }
        _state.update { current ->
            if (current.query.trim() == query) {
                current.copy(
                    results = results,
                    isSearching = false,
                    hasSearched = true,
                    error = null,
                )
            } else {
                current
            }
        }
    }
}
