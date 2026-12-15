package com.bamboo.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Serializable
data class ReaderPosition(
    val index: Int,
    val offset: Int,
)

private val Context.readerPositionDataStore by preferencesDataStore(name = "reader_positions")

/** Keeps a small, per-scan scroll position so a page reopens where it was left. */
class ReaderPositionStore(
    private val dataStore: DataStore<Preferences>,
) {

    constructor(context: Context) : this(context.applicationContext.readerPositionDataStore)

    private val json = Json { ignoreUnknownKeys = true }

    fun positionFor(scanId: String): Flow<ReaderPosition?> =
        dataStore.data
            .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
            .map { preferences -> decode(preferences[POSITIONS])[scanId] }

    suspend fun save(scanId: String, position: ReaderPosition) {
        if (scanId.isBlank()) return
        dataStore.edit { preferences ->
            val current = decode(preferences[POSITIONS])
            val updated = LinkedHashMap<String, ReaderPosition>()
            current.forEach { (id, saved) -> if (id != scanId) updated[id] = saved }
            updated[scanId] = ReaderPosition(
                index = position.index.coerceAtLeast(0),
                offset = position.offset.coerceAtLeast(0),
            )
            while (updated.size > MAX_POSITIONS) {
                val oldest = updated.keys.firstOrNull() ?: break
                updated.remove(oldest)
            }
            preferences[POSITIONS] = encode(updated)
        }
    }

    suspend fun clear(scanId: String) {
        dataStore.edit { preferences ->
            val current = decode(preferences[POSITIONS])
            if (!current.containsKey(scanId)) return@edit
            current.remove(scanId)
            if (current.isEmpty()) {
                preferences.remove(POSITIONS)
            } else {
                preferences[POSITIONS] = encode(current)
            }
        }
    }

    suspend fun clearAll() {
        dataStore.edit { it.remove(POSITIONS) }
    }

    private fun decode(encoded: String?): LinkedHashMap<String, ReaderPosition> {
        if (encoded.isNullOrBlank()) return LinkedHashMap()
        return runCatching {
            LinkedHashMap(
                json.decodeFromString(
                    MapSerializer(String.serializer(), ReaderPosition.serializer()),
                    encoded,
                ),
            )
        }.getOrDefault(LinkedHashMap())
    }

    private fun encode(positions: Map<String, ReaderPosition>): String =
        json.encodeToString(
            MapSerializer(String.serializer(), ReaderPosition.serializer()),
            positions,
        )

    private companion object {
        const val MAX_POSITIONS = 40
        val POSITIONS = stringPreferencesKey("positions")
    }
}
