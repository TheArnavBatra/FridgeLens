package com.cs407.fridgelens.data.model

import java.time.LocalDate

/** What kind of date was printed on the label. Only a hint; the user can change it. */
enum class DateKind {
    BEST_BY,
    USE_BY,
    SELL_BY,
    UNKNOWN
}

/** A date the scanner found on the label, with the text it came from so the user can check it. */
data class DateCandidate(
    val date: LocalDate,
    val kind: DateKind,
    val rawText: String
)
