package com.bamboo.app.data

import android.content.Context
import android.graphics.Bitmap
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
enum class ScanSource { Camera, Gallery, Lens, Text }

@Serializable
data class ScanSummary(
    val id: String,
    val createdAt: Long,
    val source: ScanSource,
    val lines: List<String>,
    val imagePath: String? = null,
) {
    val title: String
        get() = lines.firstOrNull { it.isNotBlank() }?.trim()?.take(32).orEmpty()
            .ifBlank { "Scanned page" }

    val preview: String
        get() = lines.joinToString(" ") { it.trim() }.take(120)
}

private val Context.scanDataStore by preferencesDataStore(name = "scans")

class ScanStore(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scanDirectory = File(appContext.filesDir, "scans")

    val scans: Flow<List<ScanSummary>> = appContext.scanDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> decode(preferences[SCANS]) }

    fun scan(id: String): Flow<ScanSummary?> = scans.map { all -> all.firstOrNull { it.id == id } }

    suspend fun save(
        bitmap: Bitmap?,
        lines: List<String>,
        source: ScanSource,
    ): ScanSummary {
        val id = UUID.randomUUID().toString()
        val imagePath = if (bitmap != null) withContext(Dispatchers.IO) { writeImage(id, bitmap) } else null
        val summary = ScanSummary(
            id = id,
            createdAt = System.currentTimeMillis(),
            source = source,
            lines = lines.map { it.trim() }.filter { it.isNotEmpty() },
            imagePath = imagePath,
        )
        var dropped: List<ScanSummary> = emptyList()
        try {
            appContext.scanDataStore.edit { preferences ->
                val current = decode(preferences[SCANS])
                val combined = listOf(summary) + current
                val updated = combined.take(MAX_SCANS)
                dropped = combined.drop(MAX_SCANS)
                preferences[SCANS] = json.encodeToString(ListSerializer(ScanSummary.serializer()), updated)
            }
        } catch (error: Throwable) {
            imagePath?.let { runCatching { File(it).delete() } }
            throw error
        }
        withContext(Dispatchers.IO) {
            dropped.forEach { old -> old.imagePath?.let { runCatching { File(it).delete() } } }
        }
        return summary
    }

    suspend fun delete(id: String) {
        var removed: ScanSummary? = null
        appContext.scanDataStore.edit { preferences ->
            val current = decode(preferences[SCANS])
            removed = current.firstOrNull { it.id == id }
            val updated = current.filterNot { it.id == id }
            preferences[SCANS] = json.encodeToString(ListSerializer(ScanSummary.serializer()), updated)
        }
        withContext(Dispatchers.IO) {
            removed?.imagePath?.let { runCatching { File(it).delete() } }
        }
    }

    suspend fun clearAll() {
        appContext.scanDataStore.edit { it.remove(SCANS) }
        withContext(Dispatchers.IO) {
            scanDirectory.listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    private fun writeImage(id: String, bitmap: Bitmap): String? {
        scanDirectory.mkdirs()
        val file = File(scanDirectory, "scan-$id.jpg")
        val written = runCatching {
            file.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)
            }
        }.getOrDefault(false)
        if (!written) {
            runCatching { file.delete() }
            return null
        }
        return file.absolutePath
    }

    private fun decode(encoded: String?): List<ScanSummary> {
        if (encoded.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(ScanSummary.serializer()), encoded)
        }.getOrDefault(emptyList())
    }

    companion object {
        const val MAX_SCANS = 20
        private val SCANS = stringPreferencesKey("scans")
    }
}
