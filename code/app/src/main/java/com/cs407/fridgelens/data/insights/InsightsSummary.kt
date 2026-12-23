package com.cs407.fridgelens.data.insights

import java.time.LocalDate
import kotlin.math.roundToInt

/** How a week went: items finished one way or the other (AC-23). */
data class WeekCounts(
    val used: Int = 0,
    val thrownOut: Int = 0,
    /** Used items that were used on or before their date. */
    val usedInTime: Int = 0,
) {
    val finished: Int get() = used + thrownOut

    /** Share of finished items that were thrown out, 0 to 100, or null when nothing was finished. */
    val thrownOutPercent: Int?
        get() = if (finished == 0) null else (thrownOut * 100.0 / finished).roundToInt()

    /** Share of finished items that were used, 0 to 100, or null when nothing was finished. */
    val usedPercent: Int?
        get() = thrownOutPercent?.let { 100 - it }
}

/** One Monday-to-Sunday week and how it went. */
data class WeekSummary(val start: LocalDate, val counts: WeekCounts)

/**
 * An item name, how many times it was thrown out, and about how many days it
 * usually lasted from being added to being thrown out (AC-24).
 */
data class ThrownOutName(val name: String, val times: Int, val typicalDays: Int? = null)

/** Everything the Insights tab shows. */
data class InsightsSummary(
    /** The last four weeks, oldest first; the last one is this week. */
    val weeks: List<WeekSummary> = emptyList(),
    /** Up to three names, most thrown out first, over the last four weeks. */
    val mostThrownOut: List<ThrownOutName> = emptyList(),
    /** Items still in the Fridge list whose date has passed (AC-25). */
    val pastDateInFridge: Int = 0,
    /** Whole days since something was last thrown out, or null if nothing was in the last four weeks. */
    val daysSinceThrownOut: Int? = null,
    /** Whether anything was used or thrown out in the last four weeks (AC-26). */
    val hasHistory: Boolean = false,
) {
    val thisWeek: WeekCounts get() = weeks.lastOrNull()?.counts ?: WeekCounts()
    val lastWeek: WeekCounts get() = weeks.getOrNull(weeks.size - 2)?.counts ?: WeekCounts()
}
