package com.bamboo.dictionary

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.text.Normalizer
import java.util.Locale

/**
 * CC-CEDICT in a bundled SQLite database.
 *
 * The `entries` table answers exact lookups, and an FTS4 table with the unicode61 tokenizer
 * answers headword, pinyin, and English searches. Han headwords are indexed as individual
 * characters separated by spaces so that a multi-character query can be matched as a phrase
 * and a single character can find every word containing it.
 */
class CedictDictionary private constructor(
    private val connection: SQLiteConnection,
    private val dataVersion: String,
) : Dictionary {

    private val mutex = Mutex()

    @Volatile
    private var ready: Boolean = false

    private var cachedHeadwords: Set<String>? = null

    override val isReady: Boolean get() = ready

    init {
        ensureSchema()
        readMetadata()
    }

    override suspend fun importCedict(
        cedictGzip: InputStream,
        onProgress: (Float) -> Unit,
    ): DictionaryStats = mutex.withLock {
        withContext(Dispatchers.IO) {
            connection.execSQL("BEGIN IMMEDIATE")
            try {
                connection.execSQL("DROP TABLE IF EXISTS entries_fts")
                connection.execSQL("DROP TABLE IF EXISTS entries")
                createEntriesTable()
                createDataTables()
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_entries_simplified ON entries(simplified)")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_entries_traditional ON entries(traditional)")

                val expected = importRows(cedictGzip, onProgress)
                connection.prepare("INSERT OR REPLACE INTO meta(key, value) VALUES(?, ?)").use { statement ->
                    statement.bindText(1, META_READY)
                    statement.bindText(2, "1")
                    statement.step()
                    statement.reset()
                    statement.bindText(1, META_VERSION)
                    statement.bindText(2, dataVersion)
                    statement.step()
                }
                connection.execSQL("COMMIT")
                ready = true
                cachedHeadwords = null
                val words = loadHeadwordsLocked()
                onProgress(1f)
                DictionaryStats(entries = expected, headwords = words.size)
            } catch (error: Throwable) {
                runCatching { connection.execSQL("ROLLBACK") }
                ready = false
                cachedHeadwords = null
                throw error
            }
        }
    }

    override suspend fun stats(): DictionaryStats = mutex.withLock {
        DictionaryStats(
            entries = countEntriesLocked(),
            headwords = loadHeadwordsLocked().size,
        )
    }

    override suspend fun lookup(word: String, limit: Int): List<DictionaryEntry> = mutex.withLock {
        lookupLocked(word, limit)
    }

    override suspend fun search(query: String, limit: Int): List<DictionaryEntry> = mutex.withLock {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withLock emptyList()
        val exact = lookupLocked(trimmed, limit)
        val matchExpression = buildMatchExpression(trimmed) ?: return@withLock exact
        val fetched = searchLocked(matchExpression, (limit * 8).coerceIn(limit, 500))
        val combined = LinkedHashMap<Long, DictionaryEntry>()
        exact.forEach { combined[it.id] = it }
        fetched.forEach { combined.putIfAbsent(it.id, it) }
        val latin = if (containsHan(trimmed)) null else normalizedLatin(trimmed)
        combined.values
            .map { entry -> entry to rank(entry, trimmed, latin) }
            .sortedWith(
                compareBy<Pair<DictionaryEntry, Int>> { it.second }
                    .thenBy { it.first.simplified.length }
                    .thenBy { it.first.id },
            )
            .map { it.first }
            .take(limit)
    }

    override suspend fun headwords(): Set<String> = mutex.withLock {
        loadHeadwordsLocked()
    }

    override fun close() {
        runCatching { connection.close() }
    }

    private fun importRows(cedictGzip: InputStream, onProgress: (Float) -> Unit): Int {
        val insertEntry = connection.prepare(
            "INSERT INTO entries(id, simplified, traditional, pinyin, senses, classifiers) " +
                "VALUES(?, ?, ?, ?, ?, ?)",
        )
        val insertFts = connection.prepare(
            "INSERT INTO entries_fts(rowid, han, pinyin, definitions) VALUES(?, ?, ?, ?)",
        )
        var expectedTotal = 0
        var nextId = 1L
        var lastReportedPercent = -1
        try {
            gzipInputStream(cedictGzip).bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    if (line.startsWith("##")) continue
                    if (line.startsWith("#")) {
                        if (expectedTotal == 0) {
                            expectedTotal = CedictParser.headerEntryCount(line) ?: 0
                        }
                        continue
                    }
                    val record = CedictParser.parseLine(line) ?: continue
                    insertEntry.bindLong(1, nextId)
                    insertEntry.bindText(2, record.simplified)
                    insertEntry.bindText(3, record.traditional)
                    insertEntry.bindText(4, record.pinyin)
                    insertEntry.bindText(5, record.senses.joinToString(SENSE_SEPARATOR))
                    insertEntry.bindText(6, record.classifiers.joinToString(SENSE_SEPARATOR))
                    insertEntry.step()
                    insertEntry.reset()

                    insertFts.bindLong(1, nextId)
                    insertFts.bindText(2, record.spacedHan)
                    insertFts.bindText(3, record.pinyinSearch)
                    insertFts.bindText(4, record.definitionSearch)
                    insertFts.step()
                    insertFts.reset()

                    nextId++
                    if (expectedTotal > 0) {
                        val percent = (((nextId - 1) * 100 / expectedTotal).toInt()).coerceIn(0, 99)
                        if (percent != lastReportedPercent) {
                            lastReportedPercent = percent
                            onProgress(percent / 100f)
                        }
                    }
                }
            }
        } finally {
            insertEntry.close()
            insertFts.close()
        }
        return (nextId - 1).toInt()
    }

    private fun lookupLocked(word: String, limit: Int): List<DictionaryEntry> {
        val trimmed = word.trim()
        if (trimmed.isEmpty() || limit <= 0) return emptyList()
        val statement = connection.prepare(
            "SELECT $ENTRY_COLUMNS FROM entries " +
                "WHERE simplified = ? OR traditional = ? " +
                "ORDER BY length(simplified), id LIMIT ?",
        )
        return statement.use {
            it.bindText(1, trimmed)
            it.bindText(2, trimmed)
            it.bindLong(3, limit.toLong())
            it.readEntries()
        }
    }

    private fun searchLocked(matchExpression: String, limit: Int): List<DictionaryEntry> {
        val statement = connection.prepare(
            "SELECT ${ENTRY_COLUMNS_PREFIXED} FROM entries_fts " +
                "JOIN entries e ON e.id = entries_fts.rowid " +
                "WHERE entries_fts MATCH ? ORDER BY length(e.simplified), e.id LIMIT ?",
        )
        return try {
            statement.use {
                it.bindText(1, matchExpression)
                it.bindLong(2, limit.toLong())
                it.readEntries()
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Builds a safe FTS4 MATCH expression from free text. */
    private fun buildMatchExpression(query: String): String? {
        val han = hanCharacters(query)
        if (han.isNotEmpty()) {
            // FTS4 does not accept a column filter on a phrase, and only the han column can
            // contain these characters, so a bare quoted phrase is both safe and exact.
            return "\"${han.joinToString(" ")}\""
        }

        val tokens = normalizedLatinTokens(query)
        if (tokens.isEmpty()) return null

        val pinyinSpaced = tokens.joinToString(" ") { "pinyin:$it*" }
        val pinyinCompact = "pinyin:${tokens.joinToString("")}*"
        val searchTerms = tokens.filterNot { it in STOP_WORDS }.ifEmpty { tokens }
        val definitions = searchTerms.joinToString(" ") { "definitions:$it*" }
        return "(($pinyinSpaced) OR ($pinyinCompact) OR ($definitions))"
    }

    private fun containsHan(query: String): Boolean = hanCharacters(query).isNotEmpty()

    private fun hanCharacters(query: String): List<String> =
        query.codePoints()
            .filter { codePoint -> Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN }
            .toArray()
            .map { codePoint -> String(Character.toChars(codePoint)) }

    private fun normalizedLatinTokens(query: String): List<String> =
        normalizedLatin(query)
            .split(Regex("[^a-z0-9]+"))
            .filter(String::isNotEmpty)
            .distinct()
            .take(6)

    private fun normalizedLatin(query: String): String =
        Normalizer.normalize(query.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace('ü', 'u')
            .replace(Regex("[0-9]"), "")
            .replace(Regex("[^a-z0-9 ]"), "")
            .trim()

    private fun rank(entry: DictionaryEntry, query: String, latin: String?): Int {
        val value = query.trim()
        if (entry.simplified == value || entry.traditional == value) return 0
        if (entry.simplified.startsWith(value) || entry.traditional.startsWith(value)) return 1
        if (!latin.isNullOrEmpty()) {
            val compact = Pinyin.compact(entry.pinyin).replace(" ", "")
            when {
                compact == latin -> return 2
                compact.startsWith(latin) -> return 3
            }
            val lowerQuery = value.lowercase(Locale.ROOT)
            if (entry.primarySense.lowercase(Locale.ROOT).contains(lowerQuery)) return 4
            if (entry.senses.any { it.lowercase(Locale.ROOT).contains(lowerQuery) }) return 5
        }
        return 6
    }

    private fun countEntriesLocked(): Int {
        val statement = connection.prepare("SELECT COUNT(*) FROM entries")
        return statement.use {
            if (!it.step()) 0 else it.getLong(0).toInt()
        }
    }

    private fun loadHeadwordsLocked(): Set<String> {
        cachedHeadwords?.let { return it }
        val words = HashSet<String>(220_000)
        connection.prepare("SELECT simplified FROM entries UNION SELECT traditional FROM entries").use { statement ->
            while (statement.step()) {
                val word = statement.getText(0)
                if (word.isNotEmpty()) words.add(word)
            }
        }
        cachedHeadwords = words
        return words
    }

    private fun ensureSchema() {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS meta(key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)",
        )
        createEntriesTable()
        createDataTables()
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_entries_simplified ON entries(simplified)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_entries_traditional ON entries(traditional)")
    }

    private fun createEntriesTable() {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS entries(" +
                "id INTEGER PRIMARY KEY, " +
                "simplified TEXT NOT NULL, " +
                "traditional TEXT NOT NULL, " +
                "pinyin TEXT NOT NULL, " +
                "senses TEXT NOT NULL, " +
                "classifiers TEXT NOT NULL)",
        )
    }

    private fun createDataTables() {
        connection.execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS entries_fts USING fts4(" +
                "han, pinyin, definitions, tokenize=unicode61)",
        )
    }

    private fun readMetadata() {
        var version: String? = null
        var isReady = false
        connection.prepare("SELECT key, value FROM meta WHERE key IN (?, ?)").use { statement ->
            statement.bindText(1, META_READY)
            statement.bindText(2, META_VERSION)
            while (statement.step()) {
                when (statement.getText(0)) {
                    META_READY -> isReady = statement.getText(1) == "1"
                    META_VERSION -> version = statement.getText(1)
                }
            }
        }
        ready = isReady && version == dataVersion
    }

    private fun SQLiteStatement.readEntries(): List<DictionaryEntry> {
        val entries = ArrayList<DictionaryEntry>()
        while (step()) {
            val senses = getText(4)
                .split(SENSE_SEPARATOR)
                .filter(String::isNotEmpty)
            val classifiers = getText(5)
                .split(SENSE_SEPARATOR)
                .filter(String::isNotEmpty)
            entries += DictionaryEntry(
                id = getLong(0),
                simplified = getText(1),
                traditional = getText(2),
                pinyin = getText(3),
                senses = senses,
                classifiers = classifiers,
            )
        }
        return entries
    }

    companion object {
        const val DATA_VERSION = "cc-cedict-2026-12-11"

        const val DEFAULT_DATABASE_PATH = "cedict.db"

        private const val META_READY = "ready"
        private const val META_VERSION = "data.version"
        private const val SENSE_SEPARATOR = "\u0001"

        private const val ENTRY_COLUMNS =
            "id, simplified, traditional, pinyin, senses, classifiers"
        private const val ENTRY_COLUMNS_PREFIXED =
            "e.id, e.simplified, e.traditional, e.pinyin, e.senses, e.classifiers"

        private val STOP_WORDS = setOf(
            "the", "a", "an", "to", "of", "in", "on", "for", "and", "or", "with", "by",
        )

        /**
         * Opens (and creates if needed) the database at [path]. The caller supplies the SQLite
         * driver: the app passes Android's bundled driver, host tests pass the JVM one.
         */
        fun open(
            driver: SQLiteDriver,
            path: String,
            dataVersion: String = DATA_VERSION,
        ): CedictDictionary {
            val file = File(path).absoluteFile
            file.parentFile?.mkdirs()
            val connection = driver.open(file.path)
            return try {
                CedictDictionary(connection, dataVersion)
            } catch (error: Throwable) {
                runCatching { connection.close() }
                throw error
            }
        }
    }
}
