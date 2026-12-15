package com.bamboo.app.ui.review

/** Review deck filters over the HSK 3.0 word levels. */
enum class ReviewHskFilter(val label: String) {
    All("All"),
    Hsk1("HSK 1"),
    Hsk2("HSK 2"),
    Hsk3("HSK 3"),
    Hsk4("HSK 4"),
    Hsk5("HSK 5"),
    Hsk6("HSK 6"),
    Hsk7To9("HSK 7–9"),
    Unlisted("Unlisted"),
    ;

    val level: Int?
        get() = when (this) {
            Hsk1 -> 1
            Hsk2 -> 2
            Hsk3 -> 3
            Hsk4 -> 4
            Hsk5 -> 5
            Hsk6 -> 6
            Hsk7To9 -> 7
            All, Unlisted -> null
        }

    fun matches(level: Int?): Boolean = when (this) {
        All -> true
        Unlisted -> level == null
        else -> level == this.level
    }
}
