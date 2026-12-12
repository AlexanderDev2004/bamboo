package com.bamboo.anki

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.execSQL
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Builds a legacy Anki package (schema 11, `collection.anki2`). Current Anki versions import this
 * format and preserve the note, deck, and card scheduling columns.
 *
 * The caller supplies an [SQLiteDriver], so the app can use Android's bundled SQLite while JVM
 * tests use the desktop driver.
 */
class AnkiPackageBuilder(
    private val driver: SQLiteDriver,
    private val workDir: File,
) {

    fun build(
        cards: List<AnkiCard>,
        deckName: String = "Bamboo",
        now: Long = System.currentTimeMillis(),
    ): ByteArray {
        require(cards.isNotEmpty()) { "The review deck is empty." }
        require(deckName.isNotBlank()) { "The deck name is blank." }
        workDir.mkdirs()
        require(workDir.isDirectory) { "The Anki work directory could not be created." }

        val databaseFile = File.createTempFile("bamboo-", ".anki2", workDir)
        try {
            writeDatabase(databaseFile, cards, deckName, now)
            return zipDatabase(databaseFile)
        } finally {
            databaseFile.delete()
        }
    }

    private fun writeDatabase(
        databaseFile: File,
        cards: List<AnkiCard>,
        deckName: String,
        now: Long,
    ) {
        val nowSeconds = now / 1000
        val connection = driver.open(databaseFile.absolutePath)
        try {
            SCHEMA.split(';')
                .map(String::trim)
                .filter { it.isNotEmpty() }
                .forEach { statement -> connection.execSQL(statement) }
            val newCardCount = cards.count { isNew(it) }
            val models = modelsJson(nowSeconds)
            val decks = decksJson(nowSeconds, deckName)
            val conf = confJson(newCardCount + 1)
            insertCollection(connection, now, nowSeconds, conf, models, decks)

            val insertNote = connection.prepare(
                "INSERT INTO notes " +
                    "(id, guid, mid, mod, usn, tags, flds, sfld, csum, flags, data) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            )
            val insertCard = connection.prepare(
                "INSERT INTO cards " +
                    "(id, nid, did, ord, mod, usn, type, queue, due, ivl, factor, reps, " +
                    "lapses, left, odue, odid, flags, data) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            )
            try {
                var newPosition = 1
                cards.forEachIndexed { index, card ->
                    val noteId = now + 100_000L + index * 2L
                    val cardId = noteId + 1L
                    insertNote.bindLong(1, noteId)
                    insertNote.bindText(2, guid(card.word))
                    insertNote.bindLong(3, MODEL_ID)
                    insertNote.bindLong(4, nowSeconds)
                    insertNote.bindLong(5, -1L)
                    insertNote.bindText(6, " bamboo ")
                    insertNote.bindText(7, fields(card))
                    insertNote.bindText(8, card.word)
                    insertNote.bindLong(9, checksum(card.word))
                    insertNote.bindLong(10, 0L)
                    insertNote.bindText(11, "")
                    insertNote.step()
                    insertNote.reset()

                    val schedule = schedule(card, nowSeconds, newPosition)
                    if (schedule.isNew) newPosition++
                    insertCard.bindLong(1, cardId)
                    insertCard.bindLong(2, noteId)
                    insertCard.bindLong(3, DECK_ID)
                    insertCard.bindLong(4, 0L)
                    insertCard.bindLong(5, nowSeconds)
                    insertCard.bindLong(6, -1L)
                    insertCard.bindLong(7, schedule.type.toLong())
                    insertCard.bindLong(8, schedule.queue.toLong())
                    insertCard.bindLong(9, schedule.due)
                    insertCard.bindLong(10, schedule.interval.toLong())
                    insertCard.bindLong(11, schedule.factor.toLong())
                    insertCard.bindLong(12, schedule.reps.toLong())
                    insertCard.bindLong(13, schedule.lapses.toLong())
                    insertCard.bindLong(14, schedule.left.toLong())
                    insertCard.bindLong(15, 0L)
                    insertCard.bindLong(16, 0L)
                    insertCard.bindLong(17, 0L)
                    insertCard.bindText(18, "")
                    insertCard.step()
                    insertCard.reset()
                }
            } finally {
                insertNote.close()
                insertCard.close()
            }
        } finally {
            connection.close()
        }
    }

    private fun insertCollection(
        connection: androidx.sqlite.SQLiteConnection,
        now: Long,
        nowSeconds: Long,
        conf: String,
        models: String,
        decks: String,
    ) {
        connection.prepare(
            "INSERT INTO col " +
                "(id, crt, mod, scm, ver, dty, usn, ls, conf, models, decks, dconf, tags) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        ).use { statement ->
            statement.bindLong(1, 1L)
            statement.bindLong(2, nowSeconds)
            statement.bindLong(3, now)
            statement.bindLong(4, now)
            statement.bindLong(5, 11L)
            statement.bindLong(6, 0L)
            statement.bindLong(7, -1L)
            statement.bindLong(8, 0L)
            statement.bindText(9, conf)
            statement.bindText(10, models)
            statement.bindText(11, decks)
            statement.bindText(12, DEFAULT_DCONF)
            statement.bindText(13, "{}")
            statement.step()
        }
    }

    private fun modelsJson(nowSeconds: Long): String {
        val model = buildJsonObject {
            put("id", MODEL_ID)
            put("name", "Bamboo Basic")
            put("type", 0)
            put("mod", nowSeconds)
            put("usn", -1)
            put("sortf", 0)
            put("did", DECK_ID)
            putJsonArray("tmpls") {
                addJsonObject {
                    put("name", "Card 1")
                    put("ord", 0)
                    put("qfmt", "<div class=\"bamboo-word\">{{Front}}</div>")
                    put(
                        "afmt",
                        "{{FrontSide}}<hr id=answer><div class=\"bamboo-answer\">{{Back}}</div>",
                    )
                    put("bqfmt", "")
                    put("bafmt", "")
                    put("did", JsonNull)
                    put("bfont", "")
                    put("bsize", 0)
                }
            }
            putJsonArray("flds") {
                addJsonObject {
                    put("name", "Front")
                    put("ord", 0)
                    put("sticky", false)
                    put("rtl", false)
                    put("font", "Arial")
                    put("size", 20)
                    putJsonArray("media") {}
                }
                addJsonObject {
                    put("name", "Back")
                    put("ord", 1)
                    put("sticky", false)
                    put("rtl", false)
                    put("font", "Arial")
                    put("size", 20)
                    putJsonArray("media") {}
                }
            }
            put("css", CARD_CSS)
            put("latexPre", LATEX_PRE)
            put("latexPost", LATEX_POST)
            put("latexsvg", false)
            putJsonArray("req") {
                addJsonArray {
                    add(0)
                    add("any")
                    addJsonArray { add(0) }
                }
            }
        }
        return jsonObjectString(mapOf(MODEL_ID.toString() to model))
    }

    private fun decksJson(nowSeconds: Long, deckName: String): String {
        val defaultDeck = deckObject(
            id = 1L,
            name = "Default",
            description = "",
            nowSeconds = nowSeconds,
        )
        val bambooDeck = deckObject(
            id = DECK_ID,
            name = deckName,
            description = "Exported from Bamboo",
            nowSeconds = nowSeconds,
        )
        return jsonObjectString(
            mapOf(
                "1" to defaultDeck,
                DECK_ID.toString() to bambooDeck,
            ),
        )
    }

    private fun deckObject(
        id: Long,
        name: String,
        description: String,
        nowSeconds: Long,
    ): JsonObject = buildJsonObject {
        put("id", id)
        put("mod", nowSeconds)
        put("name", name)
        put("usn", -1)
        putJsonArray("lrnToday") { add(0); add(0) }
        putJsonArray("revToday") { add(0); add(0) }
        putJsonArray("newToday") { add(0); add(0) }
        putJsonArray("timeToday") { add(0); add(0) }
        put("collapsed", false)
        put("browserCollapsed", false)
        put("desc", description)
        put("dyn", 0)
        put("conf", 1)
        put("extendNew", 10)
        put("extendRev", 50)
    }

    private fun confJson(nextPosition: Int): String = buildJsonObject {
        putJsonArray("activeDecks") { add(DECK_ID) }
        put("curDeck", DECK_ID)
        put("newSpread", 0)
        put("collapseTime", 1200)
        put("timeLim", 0)
        put("estTimes", true)
        put("dueCounts", true)
        put("curModel", MODEL_ID)
        put("nextPos", nextPosition)
        put("sortType", "noteFld")
        put("sortBackwards", false)
        put("addToCur", true)
    }.let { json.encodeToString(JsonObject.serializer(), it) }

    private fun jsonObjectString(values: Map<String, JsonObject>): String {
        val objectValue = buildJsonObject {
            values.forEach { (key, value) -> put(key, value) }
        }
        return json.encodeToString(JsonObject.serializer(), objectValue)
    }

    private fun fields(card: AnkiCard): String {
        val front = html(card.word)
        val back = buildString {
            append("<div class=\"bamboo-pinyin\">")
            append(html(card.pinyin))
            append("</div>")
            if (card.traditional.isNotBlank() && card.traditional != card.word) {
                append("<div class=\"bamboo-traditional\">Traditional: ")
                append(html(card.traditional))
                append("</div>")
            }
            if (card.senses.isNotEmpty()) {
                append("<ol>")
                card.senses.forEach { sense ->
                    append("<li>")
                    append(html(sense))
                    append("</li>")
                }
                append("</ol>")
            }
            if (card.note.isNotBlank()) {
                append("<div class=\"bamboo-note\"><b>Note</b><br>")
                append(html(card.note))
                append("</div>")
            }
        }
        return "$front\u001f$back"
    }

    private fun schedule(card: AnkiCard, collectionSeconds: Long, newPosition: Int): CardSchedule {
        val factor = (card.easeFactor * 1000).roundToInt().coerceIn(1300, 2800)
        if (isNew(card)) {
            return CardSchedule(
                isNew = true,
                type = 0,
                queue = 0,
                due = newPosition.toLong(),
                interval = 0,
                factor = 0,
                reps = 0,
                lapses = card.lapses,
                left = 0,
            )
        }
        if (card.intervalDays < 1.0) {
            return CardSchedule(
                isNew = false,
                type = if (card.lapses > 0 || card.repetitions == 0) 3 else 1,
                queue = 1,
                due = (card.dueAt / 1000L).coerceAtLeast(0L),
                interval = 0,
                factor = factor,
                reps = card.repetitions.coerceAtLeast(1),
                lapses = card.lapses,
                left = 1,
            )
        }
        val dueDays = floor((card.dueAt / 1000.0 - collectionSeconds) / 86_400.0).toLong()
        return CardSchedule(
            isNew = false,
            type = 2,
            queue = 2,
            due = dueDays,
            interval = card.intervalDays.roundToInt().coerceAtLeast(1),
            factor = factor,
            reps = card.repetitions.coerceAtLeast(1),
            lapses = card.lapses,
            left = 0,
        )
    }

    private fun isNew(card: AnkiCard): Boolean =
        card.lastReviewedAt == null && card.repetitions == 0

    private fun guid(word: String): String {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(("bamboo:" + word).toByteArray(Charsets.UTF_8))
        return buildString {
            append("bamboo")
            digest.take(12).forEach { byte -> append("%02x".format(byte)) }
        }
    }

    private fun checksum(text: String): Long {
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(text.toByteArray(Charsets.UTF_8))
        var value = 0L
        for (index in 0 until 4) {
            value = (value shl 8) or (digest[index].toLong() and 0xff)
        }
        return value
    }

    private fun html(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace("\n", "<br>")
        .replace("\t", " ")
        .trim()

    private fun zipDatabase(databaseFile: File): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("collection.anki2"))
            databaseFile.inputStream().use { input -> input.copyTo(zip) }
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("media"))
            zip.write("{}".toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return output.toByteArray()
    }

    private data class CardSchedule(
        val isNew: Boolean,
        val type: Int,
        val queue: Int,
        val due: Long,
        val interval: Int,
        val factor: Int,
        val reps: Int,
        val lapses: Int,
        val left: Int,
    )

    companion object {
        private const val MODEL_ID = 1_784_000_000_000L
        private const val DECK_ID = 1_784_000_000_001L

        private val json = Json { encodeDefaults = true }

        private const val SCHEMA = """
            CREATE TABLE col (
              id integer PRIMARY KEY,
              crt integer NOT NULL,
              mod integer NOT NULL,
              scm integer NOT NULL,
              ver integer NOT NULL,
              dty integer NOT NULL,
              usn integer NOT NULL,
              ls integer NOT NULL,
              conf text NOT NULL,
              models text NOT NULL,
              decks text NOT NULL,
              dconf text NOT NULL,
              tags text NOT NULL
            );
            CREATE TABLE notes (
              id integer PRIMARY KEY,
              guid text NOT NULL,
              mid integer NOT NULL,
              mod integer NOT NULL,
              usn integer NOT NULL,
              tags text NOT NULL,
              flds text NOT NULL,
              sfld integer NOT NULL,
              csum integer NOT NULL,
              flags integer NOT NULL,
              data text NOT NULL
            );
            CREATE TABLE cards (
              id integer PRIMARY KEY,
              nid integer NOT NULL,
              did integer NOT NULL,
              ord integer NOT NULL,
              mod integer NOT NULL,
              usn integer NOT NULL,
              type integer NOT NULL,
              queue integer NOT NULL,
              due integer NOT NULL,
              ivl integer NOT NULL,
              factor integer NOT NULL,
              reps integer NOT NULL,
              lapses integer NOT NULL,
              left integer NOT NULL,
              odue integer NOT NULL,
              odid integer NOT NULL,
              flags integer NOT NULL,
              data text NOT NULL
            );
            CREATE TABLE revlog (
              id integer PRIMARY KEY,
              cid integer NOT NULL,
              usn integer NOT NULL,
              ease integer NOT NULL,
              ivl integer NOT NULL,
              lastIvl integer NOT NULL,
              factor integer NOT NULL,
              time integer NOT NULL,
              type integer NOT NULL
            );
            CREATE TABLE graves (
              usn integer NOT NULL,
              oid integer NOT NULL,
              type integer NOT NULL
            );
            CREATE INDEX ix_notes_usn ON notes (usn);
            CREATE INDEX ix_cards_usn ON cards (usn);
            CREATE INDEX ix_revlog_usn ON revlog (usn);
            CREATE INDEX ix_cards_nid ON cards (nid);
            CREATE INDEX ix_cards_sched ON cards (did, queue, due);
            CREATE INDEX ix_revlog_cid ON revlog (cid);
            CREATE INDEX ix_notes_csum ON notes (csum);
        """

        private val CARD_CSS = """
            .card {
              font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
              font-size: 20px;
              text-align: center;
              color: #1c1c1c;
              background-color: #fbf8f0;
            }
            .bamboo-word {
              font-size: 64px;
              line-height: 1.1;
              font-weight: 500;
            }
            .bamboo-pinyin {
              color: #2c5e3f;
              font-size: 22px;
              margin: 14px 0;
            }
            .bamboo-traditional {
              color: #777777;
              font-size: 14px;
            }
            .bamboo-answer ol {
              max-width: 560px;
              margin: 12px auto;
              text-align: left;
            }
            .bamboo-note {
              max-width: 560px;
              margin: 16px auto;
              padding: 12px 16px;
              border-radius: 8px;
              background-color: #eef4ec;
              color: #333333;
              text-align: left;
            }
        """.trimIndent()

        private const val LATEX_PRE = "\\documentclass[12pt]{article}\n" +
            "\\special{papersize=3in,5in}\n" +
            "\\usepackage{amssymb,amsmath}\n" +
            "\\pagestyle{empty}\n" +
            "\\setlength{\\parindent}{0in}\n" +
            "\\begin{document}\n"
        private const val LATEX_POST = "\\end{document}"

        private val DEFAULT_DCONF = """
            {
              "1": {
                "id": 1,
                "mod": 0,
                "name": "Default",
                "usn": 0,
                "maxTaken": 60,
                "autoplay": true,
                "timer": 0,
                "replayq": true,
                "new": {
                  "bury": true,
                  "delays": [1, 10],
                  "initialFactor": 2500,
                  "ints": [1, 4, 7],
                  "order": 1,
                  "perDay": 20,
                  "separate": true
                },
                "rev": {
                  "bury": true,
                  "ease4": 1.3,
                  "fuzz": 0.05,
                  "ivlFct": 1,
                  "maxIvl": 36500,
                  "perDay": 100,
                  "hardFactor": 1.2
                },
                "lapse": {
                  "delays": [10],
                  "leechAction": 0,
                  "leechFails": 8,
                  "minInt": 1,
                  "mult": 0
                },
                "dyn": false
              }
            }
        """.trimIndent()

        fun fileName(now: Long): String {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(now))
            return "bamboo-review-$date.apkg"
        }
    }
}
