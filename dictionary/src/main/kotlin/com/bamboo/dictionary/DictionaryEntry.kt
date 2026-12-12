package com.bamboo.dictionary

data class DictionaryEntry(
    val id: Long,
    val simplified: String,
    val traditional: String,
    val pinyin: String,
    val senses: List<String>,
    val classifiers: List<String> = emptyList(),
) {
    val primarySense: String get() = senses.firstOrNull().orEmpty()
}

data class DictionaryStats(
    val entries: Int,
    val headwords: Int,
)
