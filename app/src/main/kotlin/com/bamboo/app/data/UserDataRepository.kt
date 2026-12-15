package com.bamboo.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class UserDataRepository(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    val settings: Flow<AppSettings> = appContext.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences ->
            AppSettings(
                theme = preferences[THEME]?.let { stored ->
                    ThemeMode.entries.firstOrNull { it.name == stored }
                } ?: ThemeMode.System,
                ttsRate = (preferences[TTS_RATE] ?: 0.92f).coerceIn(0.6f, 1.4f),
                showPinyin = preferences[SHOW_PINYIN] ?: true,
                studyMode = preferences[STUDY_MODE] ?: false,
            )
        }

    val recentWords: Flow<List<String>> = appContext.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> decodeWords(preferences[RECENT_WORDS]) }

    val knownWords: Flow<Set<String>> = appContext.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> preferences[KNOWN_WORDS].orEmpty() }

    fun noteFor(word: String): Flow<String> = appContext.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> preferences[noteKey(word)].orEmpty() }

    suspend fun setTheme(theme: ThemeMode) {
        appContext.settingsDataStore.edit { it[THEME] = theme.name }
    }

    suspend fun setTtsRate(rate: Float) {
        appContext.settingsDataStore.edit { it[TTS_RATE] = rate.coerceIn(0.6f, 1.4f) }
    }

    suspend fun setShowPinyin(show: Boolean) {
        appContext.settingsDataStore.edit { it[SHOW_PINYIN] = show }
    }

    suspend fun setStudyMode(enabled: Boolean) {
        appContext.settingsDataStore.edit { it[STUDY_MODE] = enabled }
    }

    suspend fun recordRecentWord(word: String) {
        val value = word.trim()
        if (value.isEmpty()) return
        appContext.settingsDataStore.edit { preferences ->
            val updated = (listOf(value) + decodeWords(preferences[RECENT_WORDS]))
                .distinct()
                .take(12)
            preferences[RECENT_WORDS] = json.encodeToString(ListSerializer(String.serializer()), updated)
        }
    }

    suspend fun clearRecentWords() {
        appContext.settingsDataStore.edit { it.remove(RECENT_WORDS) }
    }

    suspend fun setKnown(word: String, known: Boolean) {
        val value = word.trim()
        if (value.isEmpty()) return
        appContext.settingsDataStore.edit { preferences ->
            val updated = if (known) {
                preferences[KNOWN_WORDS].orEmpty() + value
            } else {
                preferences[KNOWN_WORDS].orEmpty() - value
            }
            if (updated.isEmpty()) {
                preferences.remove(KNOWN_WORDS)
            } else {
                preferences[KNOWN_WORDS] = updated
            }
        }
    }

    suspend fun clearKnownWords() {
        appContext.settingsDataStore.edit { it.remove(KNOWN_WORDS) }
    }

    suspend fun saveNote(word: String, note: String) {
        val key = noteKey(word)
        appContext.settingsDataStore.edit { preferences ->
            val trimmed = note.trim()
            if (trimmed.isEmpty()) {
                preferences.remove(key)
            } else {
                preferences[key] = trimmed
            }
        }
    }

    suspend fun clearNotes() {
        appContext.settingsDataStore.edit { preferences ->
            preferences.asMap().keys
                .filter { it.name.startsWith(NOTE_PREFIX) }
                .forEach { preferences.remove(it) }
        }
    }

    private fun decodeWords(encoded: String?): List<String> {
        if (encoded.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), encoded)
        }.getOrDefault(emptyList())
    }

    private fun noteKey(word: String) = stringPreferencesKey(NOTE_PREFIX + word)

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val SHOW_PINYIN = booleanPreferencesKey("show_pinyin")
        val STUDY_MODE = booleanPreferencesKey("study_mode")
        val RECENT_WORDS = stringPreferencesKey("recent_words")
        val KNOWN_WORDS = stringSetPreferencesKey("known_words")
        const val NOTE_PREFIX = "note:"
    }
}
