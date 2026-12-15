package com.bamboo.app.domain

/** How many unique dictionary words on a page the learner has marked as known. */
data class PageCoverage(
    val known: Int,
    val total: Int,
) {
    val percent: Int get() = if (total == 0) 0 else known * 100 / total
    val fraction: Float get() = if (total == 0) 0f else known.toFloat() / total
}

/**
 * Counts unique dictionary words, not every occurrence. Punctuation, Latin runs, and Han
 * characters that did not resolve to a dictionary headword do not affect coverage.
 */
fun pageCoverage(tokens: Iterable<WordToken>, knownWords: Set<String>): PageCoverage {
    val words = tokens.asSequence()
        .filter { token -> token.clickable && token.inDictionary }
        .map { token -> token.text }
        .toSet()
    return PageCoverage(
        known = words.count { word -> word in knownWords },
        total = words.size,
    )
}
