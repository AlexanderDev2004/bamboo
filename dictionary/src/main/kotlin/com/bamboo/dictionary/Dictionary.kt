package com.bamboo.dictionary

import java.io.InputStream

/**
 * A read-only local dictionary. All work happens on this device; no network calls are made.
 *
 * The only provided implementation is built on CC-CEDICT and bundled SQLite, behind this
 * interface so other sources can be added without touching the app.
 */
interface Dictionary : AutoCloseable {

    /** True when the database has been imported and matches the expected data version. */
    val isReady: Boolean

    /** Replaces the database contents with the CC-CEDICT data read from [cedictGzip]. */
    suspend fun importCedict(
        cedictGzip: InputStream,
        onProgress: (Float) -> Unit = {},
    ): DictionaryStats

    suspend fun stats(): DictionaryStats

    /** Exact lookup by simplified or traditional headword. */
    suspend fun lookup(word: String, limit: Int = 8): List<DictionaryEntry>

    /** Searches headwords, pinyin and English definitions. */
    suspend fun search(query: String, limit: Int = 60): List<DictionaryEntry>

    /**
     * Every simplified and traditional headword, loaded once. Used to segment scanned text
     * into the longest known words.
     */
    suspend fun headwords(): Set<String>

    override fun close()
}
