package com.bamboo.anki

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipInputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnkiPackageBuilderTest {

    private val now = 1_800_000_000_000L
    private val builder = AnkiPackageBuilder(
        driver = BundledSQLiteDriver(),
        workDir = Files.createTempDirectory("bamboo-anki-test").toFile(),
    )

    @Test
    fun packageContainsACollectionAndSchedulesAreMapped() {
        val packageBytes = builder.build(
            cards = listOf(
                card(
                    word = "新",
                    traditional = "新",
                    pinyin = "xīn",
                    senses = listOf("new"),
                    repetitions = 0,
                    lastReviewedAt = null,
                    dueAt = now,
                ),
                card(
                    word = "复习",
                    traditional = "復習",
                    pinyin = "fù xí",
                    senses = listOf("to review", "revision"),
                    repetitions = 3,
                    lapses = 1,
                    intervalDays = 10.0,
                    easeFactor = 2.5,
                    dueAt = now + 10L * 86_400_000L,
                    lastReviewedAt = now - 2L * 86_400_000L,
                ),
                card(
                    word = "重学",
                    traditional = "重學",
                    pinyin = "chóng xué",
                    senses = listOf("to relearn"),
                    repetitions = 0,
                    lapses = 1,
                    intervalDays = 10.0 / (24 * 60),
                    easeFactor = 2.3,
                    dueAt = now + 600_000L,
                    lastReviewedAt = now - 1_000L,
                ),
            ),
            deckName = "Bamboo",
            now = now,
        )

        val entries = zipEntries(packageBytes)
        assertTrue(entries.containsKey("collection.anki2"))
        assertEquals("{}", entries.getValue("media").toString(Charsets.UTF_8))

        val databaseFile = extractCollection(entries.getValue("collection.anki2"))
        val connection = BundledSQLiteDriver().open(databaseFile.absolutePath)
        try {
            connection.prepare("SELECT ver, models, decks, conf FROM col").use { statement ->
                assertTrue(statement.step())
                assertEquals(11, statement.getLong(0).toInt())
                val models = Json.parseToJsonElement(statement.getText(1)).jsonObject
                val model = models.entries.single().value.jsonObject
                assertEquals("Bamboo Basic", model.getValue("name").jsonPrimitive.content)
                assertEquals(2, model.getValue("flds").jsonArray.size)

                val decks = Json.parseToJsonElement(statement.getText(2)).jsonObject
                assertTrue(decks.values.any { it.jsonObject["name"]?.jsonPrimitive?.content == "Bamboo" })

                val conf = Json.parseToJsonElement(statement.getText(3)).jsonObject
                assertEquals(2, conf.getValue("nextPos").jsonPrimitive.content.toInt())
            }

            connection.prepare("SELECT flds, tags FROM notes ORDER BY id").use { statement ->
                val notes = mutableListOf<Pair<String, String>>()
                while (statement.step()) {
                    notes += statement.getText(0) to statement.getText(1)
                }
                assertEquals(3, notes.size)
                assertTrue(notes[0].first.startsWith("新\u001f"))
                assertTrue(notes[1].first.contains("to review"))
                assertEquals(" bamboo ", notes[0].second)
            }

            connection.prepare(
                "SELECT type, queue, due, ivl, factor, reps, lapses, left FROM cards ORDER BY id",
            ).use { statement ->
                val cards = mutableListOf<List<Long>>()
                while (statement.step()) {
                    cards += (0 until 8).map { index -> statement.getLong(index) }
                }
                assertEquals(3, cards.size)

                assertEquals(listOf(0L, 0L, 1L, 0L, 0L, 0L, 0L, 0L), cards[0])

                val review = cards[1]
                assertEquals(2L, review[0])
                assertEquals(2L, review[1])
                assertEquals(10L, review[2])
                assertEquals(10L, review[3])
                assertEquals(2500L, review[4])
                assertEquals(3L, review[5])
                assertEquals(1L, review[6])

                val learning = cards[2]
                assertEquals(3L, learning[0])
                assertEquals(1L, learning[1])
                assertEquals((now + 600_000L) / 1000L, learning[2])
                assertEquals(0L, learning[3])
                assertEquals(2300L, learning[4])
                assertEquals(1L, learning[7])
            }
        } finally {
            connection.close()
            databaseFile.delete()
        }
    }

    @Test
    fun fieldsAreHtmlEscapedAndNewlinesDoNotBreakTheFieldSeparator() {
        val packageBytes = builder.build(
            cards = listOf(
                card(
                    word = "<学习>",
                    pinyin = "xué <xí> &",
                    senses = listOf("one\ttwo\nthree"),
                    note = "A <note> & more",
                ),
            ),
            now = now,
        )
        val databaseFile = extractCollection(zipEntries(packageBytes).getValue("collection.anki2"))
        val connection = BundledSQLiteDriver().open(databaseFile.absolutePath)
        try {
            connection.prepare("SELECT flds, sfld FROM notes").use { statement ->
                assertTrue(statement.step())
                val fields = statement.getText(0).split('\u001f')
                assertEquals(2, fields.size)
                assertTrue(fields[0].contains("&lt;学习&gt;"))
                assertTrue(fields[1].contains("xué &lt;xí&gt; &amp;"))
                assertTrue(fields[1].contains("one two<br>three"))
                assertTrue(fields[1].contains("A &lt;note&gt; &amp; more"))
                assertEquals("<学习>", statement.getText(1))
            }
        } finally {
            connection.close()
            databaseFile.delete()
        }
    }

    @Test
    fun fileNameIsAnApkg() {
        assertEquals("bamboo-review-1970-01-01.apkg", AnkiPackageBuilder.fileName(0L))
    }

    private fun card(
        word: String,
        traditional: String = word,
        pinyin: String = "pinyin",
        senses: List<String> = listOf("sense"),
        note: String = "",
        repetitions: Int = 0,
        lapses: Int = 0,
        intervalDays: Double = 0.0,
        easeFactor: Double = 2.5,
        dueAt: Long = now,
        lastReviewedAt: Long? = null,
    ) = AnkiCard(
        word = word,
        traditional = traditional,
        pinyin = pinyin,
        senses = senses,
        note = note,
        dueAt = dueAt,
        intervalDays = intervalDays,
        easeFactor = easeFactor,
        repetitions = repetitions,
        lapses = lapses,
        lastReviewedAt = lastReviewedAt,
    )

    private fun zipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes()
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun extractCollection(bytes: ByteArray): File {
        val directory = Files.createTempDirectory("bamboo-anki-db").toFile()
        val file = directory.resolve("collection.anki2")
        file.writeBytes(bytes)
        return file
    }
}
