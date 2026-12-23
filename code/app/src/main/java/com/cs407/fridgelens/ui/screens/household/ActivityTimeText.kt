package com.cs407.fridgelens.ui.screens.household

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * When an activity event happened, in words relative to now: "Just now",
 * minutes ago, a time today or yesterday, or a date. Pure Kotlin, so the
 * screen only has to turn the result into a string resource.
 */
object ActivityTimeText {

    sealed interface Label {
        data object JustNow : Label
        data class MinutesAgo(val minutes: Int) : Label
        data class Today(val time: String) : Label
        data class Yesterday(val time: String) : Label
        data class OnDate(val date: String) : Label
    }

    fun label(
        createdAt: Long,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): Label {
        // A roommate's clock can run slightly ahead of ours; that still reads as "just now".
        val elapsedMinutes = (now - createdAt) / MILLIS_PER_MINUTE
        if (elapsedMinutes < 1) return Label.JustNow
        if (elapsedMinutes < MINUTES_PER_HOUR) return Label.MinutesAgo(elapsedMinutes.toInt())

        val happened = Instant.ofEpochMilli(createdAt).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val time = happened.format(DateTimeFormatter.ofPattern("h:mm a", locale))
        return when (happened.toLocalDate()) {
            today -> Label.Today(time)
            today.minusDays(1) -> Label.Yesterday(time)
            else -> {
                val pattern = if (happened.year == today.year) "MMM d" else "MMM d, yyyy"
                Label.OnDate(happened.format(DateTimeFormatter.ofPattern(pattern, locale)))
            }
        }
    }

    private const val MILLIS_PER_MINUTE = 60_000L
    private const val MINUTES_PER_HOUR = 60L
}
