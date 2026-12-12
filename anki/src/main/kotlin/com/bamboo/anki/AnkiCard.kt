package com.bamboo.anki

/** A card snapshot with the Bamboo schedule that should carry into Anki. */
data class AnkiCard(
    val word: String,
    val traditional: String,
    val pinyin: String,
    val senses: List<String>,
    val note: String,
    val dueAt: Long,
    val intervalDays: Double,
    val easeFactor: Double,
    val repetitions: Int,
    val lapses: Int,
    val lastReviewedAt: Long?,
)
