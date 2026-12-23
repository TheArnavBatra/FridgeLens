package com.cs407.fridgelens.data.insights

import com.cs407.fridgelens.data.local.ItemEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Turns the items on this phone into the Insights summary. Pure, so it can be
 * tested without Android.
 *
 * Counts are in units, so an item with quantity 3 that is marked used counts as 3
 * used, and so does using one of three three times. An item's change is dated by its
 * updatedAt, the last change made to it.
 */
object InsightsCalculator {

    /** How many weeks "most thrown out" and the empty-state check look back, this week included. */
    const val HISTORY_WEEKS = 4L
    private const val TOP_NAMES = 3

    fun summarize(items: List<ItemEntity>, today: LocalDate, zone: ZoneId): InsightsSummary {
        val thisWeekStart = startOfWeek(today)
        val historyStart = thisWeekStart.minusWeeks(HISTORY_WEEKS - 1)

        // Used or thrown out, or still in the fridge with some units already used.
        val finished = items
            .filter { it.usedUnits > 0 || it.status == ItemEntity.STATUS_USED || it.status == ItemEntity.STATUS_DISCARDED }
            .map { it to changedOn(it, zone) }
            .filter { (_, day) -> !day.isBefore(historyStart) && !day.isAfter(today) }

        fun countWeek(start: LocalDate): WeekCounts {
            val inWeek = finished.filter { (_, day) -> !day.isBefore(start) && day.isBefore(start.plusWeeks(1)) }
            return WeekCounts(
                used = inWeek.sumOf { (item, _) -> usedUnits(item) },
                thrownOut = inWeek.sumOf { (item, _) -> thrownOutUnits(item) },
                usedInTime = inWeek
                    .filter { (item, day) -> day.toEpochDay() <= item.expiresOn }
                    .sumOf { (item, _) -> usedUnits(item) },
            )
        }

        return InsightsSummary(
            weeks = (HISTORY_WEEKS - 1 downTo 0).map { back ->
                val start = thisWeekStart.minusWeeks(back)
                WeekSummary(start, countWeek(start))
            },
            mostThrownOut = mostThrownOut(finished.map { it.first }),
            pastDateInFridge = items.count {
                it.status == ItemEntity.STATUS_ACTIVE && it.expiresOn < today.toEpochDay()
            },
            daysSinceThrownOut = finished
                .filter { (item, _) -> item.status == ItemEntity.STATUS_DISCARDED }
                .maxOfOrNull { (_, day) -> day }
                ?.let { (today.toEpochDay() - it.toEpochDay()).toInt() },
            hasHistory = finished.isNotEmpty(),
        )
    }

    /** Units used: the ones taken off with Use one, plus all that were left if it was marked used. */
    private fun usedUnits(item: ItemEntity): Int =
        item.usedUnits + if (item.status == ItemEntity.STATUS_USED) item.quantity else 0

    private fun thrownOutUnits(item: ItemEntity): Int =
        if (item.status == ItemEntity.STATUS_DISCARDED) item.quantity else 0

    /** Weeks run Monday to Sunday. */
    fun startOfWeek(day: LocalDate): LocalDate =
        day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun changedOn(item: ItemEntity, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(item.updatedAt).atZone(zone).toLocalDate()

    /**
     * "Milk", "milk " and "MILK" are one name. The spelling used most is the
     * one shown, and the most recent one breaks a tie.
     */
    private fun mostThrownOut(finished: List<ItemEntity>): List<ThrownOutName> =
        finished
            .filter { it.status == ItemEntity.STATUS_DISCARDED && it.name.isNotBlank() }
            .groupBy { normalize(it.name) }
            .map { (_, group) ->
                val spelling = group
                    .groupBy { tidy(it.name) }
                    .maxWith(compareBy<Map.Entry<String, List<ItemEntity>>> { it.value.size }.thenBy { e -> e.value.maxOf { it.updatedAt } })
                    .key
                ThrownOutName(name = spelling, times = group.sumOf { it.quantity }, typicalDays = typicalDays(group))
            }
            .sortedWith(compareByDescending<ThrownOutName> { it.times }.thenBy { it.name.lowercase() })
            .take(TOP_NAMES)

    /** The middle value of how many days each one lasted from added to thrown out; null without a usable date. */
    private fun typicalDays(group: List<ItemEntity>): Int? {
        val days = group
            .filter { it.createdAt > 0 && it.updatedAt >= it.createdAt }
            .map { ((it.updatedAt - it.createdAt) / DAY_MILLIS).toInt() }
            .sorted()
        return if (days.isEmpty()) null else days[days.size / 2]
    }

    private const val DAY_MILLIS = 24 * 60 * 60 * 1000L

    private fun tidy(name: String): String = name.trim().replace(Regex("\\s+"), " ")

    private fun normalize(name: String): String = tidy(name).lowercase()
}
