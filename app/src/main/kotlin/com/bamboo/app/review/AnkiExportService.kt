package com.bamboo.app.review

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.bamboo.anki.AnkiCard
import com.bamboo.anki.AnkiPackageBuilder
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Builds and writes the Anki package without adding storage permissions to the app. */
class AnkiExportService(context: Context) {

    private val appContext = context.applicationContext
    private val workDir = File(appContext.cacheDir, "anki-export")

    suspend fun export(
        uri: Uri,
        resolver: ContentResolver,
        cards: List<ReviewCard>,
        notes: Map<String, String>,
        now: Long = System.currentTimeMillis(),
    ): Int {
        require(cards.isNotEmpty()) { "The review deck is empty." }
        val packageBytes = withContext(Dispatchers.IO) {
            val builder = AnkiPackageBuilder(BundledSQLiteDriver(), workDir)
            builder.build(
                cards = cards.map { card ->
                    AnkiCard(
                        word = card.word,
                        traditional = card.traditional,
                        pinyin = card.pinyin,
                        senses = card.senses,
                        note = notes[card.word].orEmpty(),
                        dueAt = card.dueAt,
                        intervalDays = card.intervalDays,
                        easeFactor = card.easeFactor,
                        repetitions = card.repetitions,
                        lapses = card.lapses,
                        lastReviewedAt = card.lastReviewedAt,
                    )
                },
                deckName = "Bamboo",
                now = now,
            )
        }
        withContext(Dispatchers.IO) {
            resolver.openOutputStream(uri)?.use { output ->
                output.write(packageBytes)
            } ?: error("The selected file could not be opened.")
        }
        return cards.size
    }

    fun fileName(now: Long = System.currentTimeMillis()): String = AnkiPackageBuilder.fileName(now)
}
