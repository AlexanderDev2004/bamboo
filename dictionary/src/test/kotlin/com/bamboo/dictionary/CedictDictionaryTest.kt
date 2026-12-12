package com.bamboo.dictionary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.zip.GZIPOutputStream
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.runBlocking

class CedictDictionaryTest {

    @Test
    fun importsLooksUpAndSearches() = runBlocking {
        val directory = Files.createTempDirectory("bamboo-dictionary").toFile()
        val databasePath = directory.resolve("cedict.db").path
        val dictionary = CedictDictionary.open(BundledSQLiteDriver(), databasePath)
        try {
            assertTrue(!dictionary.isReady)
            val progress = ArrayList<Float>()
            val stats = dictionary.importCedict(
                ByteArrayInputStream(sampleCedict().gzip()),
            ) { progress += it }

            assertTrue(dictionary.isReady)
            assertEquals(5, stats.entries)
            assertEquals(7, stats.headwords)
            assertEquals(1f, progress.last())
            assertTrue(progress.size > 1)

            val study = dictionary.lookup("学习").single()
            assertEquals("学习", study.simplified)
            assertEquals("學習", study.traditional)
            assertEquals("xué xí", study.pinyin)
            assertTrue(study.senses.contains("to study"))

            val traditional = dictionary.lookup("學習").single()
            assertEquals(study.id, traditional.id)

            val bird = dictionary.lookup("鸟").single()
            assertEquals("niǎo", bird.pinyin)
            assertEquals(listOf("隻 / 只"), bird.classifiers)

            assertEquals("xī ān", dictionary.lookup("西安").single().pinyin)
            assertEquals("nǚ", dictionary.lookup("女").single().pinyin)

            assertTrue(dictionary.search("学").any { it.simplified == "学习" })
            assertTrue(dictionary.search("xuexi").any { it.simplified == "学习" })
            assertTrue(dictionary.search("xue xi").any { it.simplified == "学习" })
            assertTrue(dictionary.search("xue2xi2").any { it.simplified == "学习" })
            assertTrue(dictionary.search("to study").any { it.simplified == "学习" })
            assertTrue(dictionary.search("hello").any { it.simplified == "你好" })
            assertTrue(dictionary.search("bird").any { it.simplified == "鸟" })
            assertTrue(dictionary.search("nü").any { it.simplified == "女" })
            assertTrue(dictionary.search("\"").isEmpty())

            assertTrue(dictionary.headwords().containsAll(listOf("学习", "學習", "鸟")))
            assertEquals(5, dictionary.stats().entries)
        } finally {
            dictionary.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun reopensAnImportedDatabaseAndRejectsAnotherDataVersion() = runBlocking {
        val directory = Files.createTempDirectory("bamboo-dictionary").toFile()
        val databasePath = directory.resolve("cedict.db").path
        try {
            CedictDictionary.open(BundledSQLiteDriver(), databasePath).use { dictionary ->
                dictionary.importCedict(ByteArrayInputStream(sampleCedict().gzip()))
            }
            CedictDictionary.open(BundledSQLiteDriver(), databasePath).use { reopened ->
                assertTrue(reopened.isReady)
                assertEquals("你好", reopened.lookup("你好").single().simplified)
            }
            CedictDictionary.open(BundledSQLiteDriver(), databasePath, "some-other-version").use { stale ->
                assertTrue(!stale.isReady)
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun parserRejectsMalformedLinesAndKeepsEscapedSlashes() {
        val record = CedictParser.parseLine("龍 龙 [long2] /dragon/one\\/two/")
        assertEquals("龙", record?.simplified)
        assertEquals(listOf("dragon", "one/two"), record?.senses)
        assertEquals(null, CedictParser.parseLine("not a dictionary line"))
        assertEquals(123, CedictParser.headerEntryCount("#! entries=123"))
    }

    private fun sampleCedict(): String = """
        # CC-CEDICT sample
        #! entries=5
        學習 学习 [xue2 xi2] /to study/to learn/
        你好 你好 [ni3 hao3] /hello/hi/
        鳥 鸟 [niao3] /bird/CL:隻|只[zhi1]/
        女 女 [nu:3] /woman/female/
        西安 西安 [Xi1 an1] /Xi'an, capital of Shaanxi/
    """.trimIndent()

    private fun String.gzip(): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(toByteArray(Charsets.UTF_8)) }
        return output.toByteArray()
    }
}
