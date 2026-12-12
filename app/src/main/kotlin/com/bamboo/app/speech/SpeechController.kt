package com.bamboo.app.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SpeechState {
    data object Initializing : SpeechState
    data class Ready(
        val voiceName: String,
        val locale: String,
    ) : SpeechState

    data object MissingJapaneseVoice : SpeechState
    data class Unavailable(val reason: String?) : SpeechState
}

/**
 * Japanese text-to-speech through the voice the user installed on the device. The engine is
 * never asked for a network voice: only an installed offline Japanese voice is selected.
 */
class SpeechController(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow<SpeechState>(SpeechState.Initializing)
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    @Volatile
    private var speechRate: Float = 0.92f

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            mainHandler.post { handleInitialization(status) }
        }
    }

    fun setRate(rate: Float) {
        speechRate = rate.coerceIn(0.6f, 1.4f)
        tts?.setSpeechRate(speechRate)
    }

    fun speak(text: String): Boolean {
        val engine = tts ?: return false
        if (_state.value !is SpeechState.Ready) return false
        if (text.isBlank()) return false
        engine.setSpeechRate(speechRate)
        return engine.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "bamboo-${System.nanoTime()}",
        ) == TextToSpeech.SUCCESS
    }

    fun stop() {
        tts?.stop()
    }

    fun close() {
        tts?.shutdown()
        tts = null
    }

    private fun handleInitialization(status: Int) {
        val engine = tts ?: run {
            _state.value = SpeechState.Unavailable("The speech engine did not start")
            return
        }
        if (status != TextToSpeech.SUCCESS) {
            _state.value = SpeechState.Unavailable("The device speech engine could not start")
            return
        }
        engine.setSpeechRate(speechRate)
        val languageResult = engine.setLanguage(Locale.JAPANESE)
        if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
            languageResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            _state.value = SpeechState.MissingJapaneseVoice
            return
        }
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val japanese = voices.filter { it.locale.language == Locale.JAPANESE.language }
        val offline = japanese.filter { !it.isNetworkConnectionRequired }
        if (japanese.isNotEmpty() && offline.isEmpty()) {
            _state.value = SpeechState.MissingJapaneseVoice
            return
        }
        val best = offline
            .sortedWith(
                compareByDescending<Voice> { it.locale.country == Locale.JAPAN.country }
                    .thenByDescending { it.quality },
            )
            .firstOrNull()
        if (best != null) {
            engine.voice = best
            _state.value = SpeechState.Ready(best.name, best.locale.toLanguageTag())
        } else {
            _state.value = SpeechState.Ready(
                voiceName = "Installed Japanese voice",
                locale = Locale.JAPANESE.toLanguageTag(),
            )
        }
    }
}
