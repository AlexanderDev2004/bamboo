package com.bamboo.app.ui.character

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.DictionaryState
import com.bamboo.app.character.CharacterMetadata
import com.bamboo.app.radicals.KangxiRadical
import com.bamboo.app.radicals.KangxiRadicals
import com.bamboo.dictionary.DictionaryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CharacterUiState(
    val character: String,
    val loading: Boolean = true,
    val entries: List<DictionaryEntry> = emptyList(),
    val metadata: CharacterMetadata? = null,
    val radical: KangxiRadical? = null,
    val words: List<DictionaryEntry> = emptyList(),
    val error: String? = null,
) {
    val notFound: Boolean
        get() = !loading && error == null && entries.isEmpty() && metadata == null && words.isEmpty()
}

class CharacterViewModel(
    private val container: AppContainer,
    val character: String,
) : ViewModel() {

    private val _state = MutableStateFlow(CharacterUiState(character = character))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val dictionaryState = container.dictionaryState.first {
                it is DictionaryState.Ready || it is DictionaryState.Error
            }
            if (dictionaryState is DictionaryState.Error) {
                _state.value = CharacterUiState(
                    character = character,
                    loading = false,
                    error = dictionaryState.message,
                )
                return@launch
            }
            val dictionary = container.dictionary
            if (dictionary == null) {
                _state.value = CharacterUiState(
                    character = character,
                    loading = false,
                    error = "The dictionary is not available.",
                )
                return@launch
            }

            val entries = withContext(Dispatchers.IO) { dictionary.lookup(character, 8) }
            val metadata = withContext(Dispatchers.IO) {
                container.characterMetadata.forCharacter(character)
            }
            val words = withContext(Dispatchers.IO) {
                dictionary.search(character, 80)
                    .filter { entry ->
                        entry.simplified != character &&
                            (entry.simplified.contains(character) || entry.traditional.contains(character))
                    }
                    .distinctBy { it.simplified }
                    .take(12)
            }
            val radical = metadata?.radicalNumber?.let { number ->
                KangxiRadicals.all.firstOrNull { it.number == number }
            }

            _state.value = CharacterUiState(
                character = character,
                loading = false,
                entries = entries,
                metadata = metadata,
                radical = radical,
                words = words,
            )
        }
    }
}
