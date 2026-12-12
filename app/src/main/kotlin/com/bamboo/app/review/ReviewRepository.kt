package com.bamboo.app.review

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val Context.reviewDataStore by preferencesDataStore(name = "review")

class ReviewRepository(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val serializer = ListSerializer(ReviewCard.serializer())

    val cards: Flow<List<ReviewCard>> = appContext.reviewDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> decode(preferences[CARDS]) }

    suspend fun add(card: ReviewCard) {
        if (card.word.isBlank()) return
        appContext.reviewDataStore.edit { preferences ->
            val current = decode(preferences[CARDS])
            if (current.none { it.word == card.word }) {
                preferences[CARDS] = json.encodeToString(serializer, current + card)
            }
        }
    }

    suspend fun review(
        word: String,
        rating: RecallRating,
        now: Long = System.currentTimeMillis(),
    ) {
        appContext.reviewDataStore.edit { preferences ->
            val current = decode(preferences[CARDS])
            val index = current.indexOfFirst { it.word == word }
            if (index < 0) return@edit
            val updated = current.toMutableList()
            updated[index] = ReviewScheduler.review(updated[index], rating, now)
            preferences[CARDS] = json.encodeToString(serializer, updated)
        }
    }

    suspend fun remove(word: String) {
        appContext.reviewDataStore.edit { preferences ->
            val current = decode(preferences[CARDS])
            val updated = current.filterNot { it.word == word }
            if (updated.size != current.size) {
                preferences[CARDS] = json.encodeToString(serializer, updated)
            }
        }
    }

    suspend fun clearAll() {
        appContext.reviewDataStore.edit { preferences -> preferences.remove(CARDS) }
    }

    private fun decode(encoded: String?): List<ReviewCard> {
        if (encoded.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString(serializer, encoded) }
            .getOrDefault(emptyList())
    }

    private companion object {
        val CARDS = stringPreferencesKey("review_cards")
    }
}
