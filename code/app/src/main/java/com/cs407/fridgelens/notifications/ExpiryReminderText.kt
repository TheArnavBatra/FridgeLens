package com.cs407.fridgelens.notifications

import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.data.settings.ReminderSettings
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * The words the reminder summary joins item names with. They come from strings.xml, so the
 * summary has no hard-coded text; [more] gives "2 more" for a count.
 */
class SummaryWords(val and: String, val more: (Int) -> String)

/** Pure helpers for the reminder so they can be unit tested without Android. */
object ExpiryReminderText {

    /**
     * Items whose date is today or at most [daysAhead] days away, soonest first.
     * The default of two days matches the Fridge banner. Items already past
     * their date are left out; the Fridge list shows those as expired.
     */
    fun itemsToRemind(
        items: List<FridgeItem>,
        today: LocalDate = LocalDate.now(),
        daysAhead: Int = ReminderSettings.DEFAULT_DAYS_AHEAD
    ): List<FridgeItem> =
        items.filter { it.daysUntilExpiry(today) in 0..daysAhead.toLong() }.sortedBy { it.expiresOn }

    /**
     * Whether to post a reminder for [dueCount] items: never for none, and
     * only once per day unless [force] is set by a check the user started.
     */
    fun shouldPost(dueCount: Int, lastRemindedOn: LocalDate?, today: LocalDate, force: Boolean): Boolean =
        dueCount > 0 && (force || lastRemindedOn != today)

    /** "Greek yogurt, Whole milk and 2 more" style summary for the notification body. */
    fun itemSummary(names: List<String>, words: SummaryWords, maxNames: Int = 3): String {
        if (names.isEmpty()) return ""
        val shown = names.take(maxNames)
        val rest = names.size - shown.size
        val joined = when (shown.size) {
            1 -> shown[0]
            2 -> if (rest == 0) "${shown[0]} ${words.and} ${shown[1]}" else "${shown[0]}, ${shown[1]}"
            else -> if (rest == 0) shown.dropLast(1).joinToString(", ") + " ${words.and} " + shown.last()
            else shown.joinToString(", ")
        }
        return if (rest == 0) joined else "$joined ${words.and} ${words.more(rest)}"
    }

    /** How long to wait so the first reminder lands at [at] on the clock, today if still ahead, else tomorrow. */
    fun delayUntil(at: LocalTime, now: LocalDateTime): Duration {
        var next = now.toLocalDate().atTime(at)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
