package com.bamboo.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.DictionaryState
import com.bamboo.app.data.AppSettings
import com.bamboo.app.data.ThemeMode
import com.bamboo.app.speech.SpeechState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val dictionary: DictionaryState = DictionaryState.Preparing(0f),
    val speech: SpeechState = SpeechState.Initializing,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val state = combine(
        container.userData.settings,
        container.dictionaryState,
        container.speech.state,
    ) { settings, dictionary, speech ->
        SettingsUiState(settings = settings, dictionary = dictionary, speech = speech)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        viewModelScope.launch {
            container.userData.settings.collect { settings -> container.speech.setRate(settings.ttsRate) }
        }
    }

    fun setTheme(theme: ThemeMode) {
        viewModelScope.launch { container.userData.setTheme(theme) }
    }

    fun previewSpeechRate(rate: Float) = container.speech.setRate(rate)

    fun saveSpeechRate(rate: Float) {
        viewModelScope.launch { container.userData.setTtsRate(rate) }
    }

    fun setShowPinyin(show: Boolean) {
        viewModelScope.launch { container.userData.setShowPinyin(show) }
    }

    fun testVoice(): Boolean = container.speech.speak("日本語の音声です。")

    fun retryDictionary() = container.retryDictionary()

    fun clearLocalData() {
        viewModelScope.launch {
            container.userData.clearNotes()
            container.userData.clearRecentWords()
            container.userData.clearKnownWords()
            container.scanStore.clearAll()
            container.readerPositions.clearAll()
            container.reviewRepository.clearAll()
        }
    }
}
