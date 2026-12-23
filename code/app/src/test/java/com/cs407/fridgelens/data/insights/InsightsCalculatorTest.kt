package com.cs407.fridgelens.data.insights

import com.cs407.fridgelens.data.local.ItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class InsightsCalculatorTest {

    private val zone: ZoneId = ZoneOffset.UTC
    // A Wednesday, so this week runs Mon Nov 9 to Sun Nov 15.
    private val today = LocalDate.of(2026, 11, 11)
    private var nextId = 0

    private fun item(
        name: String,
        status: String,
        changedOn: LocalDate = today,
        expiresOn: LocalDate = today.plusDays(3),
        addedOn: LocalDate? = null,
        quantity: Int = 1,
        usedUnits: Int = 0,
    ) = ItemEntity(
        id = "item-${nextId++}",
        name = name,
        expiresOn = expiresOn.toEpochDay(),
        addedByName = "You",
        location = "Fridge",
        quantity = quantity,
        usedUnits = usedUnits,
        status = status,
        createdAt = addedOn?.atTime(12, 0)?.toInstant(ZoneOffset.UTC)?.toEpochMilli() ?: 0L,
        // Noon, so the day is the same in any zone a test might use.
        updatedAt = changedOn.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
    )

    private fun used(name: String, on: LocalDate = today, expires: LocalDate = today.plusDays(3)) =
        item(name, ItemEntity.STATUS_USED, on, expires)

    private fun thrownOut(name: String, on: LocalDate = today) = item(name, ItemEntity.STATUS_DISCARDED, on)

    private fun summarize(vararg items: ItemEntity) = InsightsCalculator.summarize(items.toList(), today, zone)

    @Test
    fun weeksRunMondayToSunday() {
        assertEquals(LocalDate.of(2026, 11, 9), InsightsCalculator.startOfWeek(LocalDate.of(2026, 11, 9)))
        assertEquals(LocalDate.of(2026, 11, 9), InsightsCalculator.startOfWeek(LocalDate.of(2026, 11, 15)))
        assertEquals(LocalDate.of(2026, 11, 16), InsightsCalculator.startOfWeek(LocalDate.of(2026, 11, 16)))
    }

    @Test
    fun thisWeek_countsUsedAndThrownOut_fromMondayOnly() {
        val summary = summarize(
            used("Milk", on = LocalDate.of(2026, 11, 9)),   // Monday: this week
            used("Eggs"),
            thrownOut("Spinach"),
            used("Bread", on = LocalDate.of(2026, 11, 8)),  // Sunday: last week
            item("Yogurt", ItemEntity.STATUS_ACTIVE),        // still in the fridge
        )

        assertEquals(WeekCounts(used = 2, thrownOut = 1, usedInTime = 2), summary.thisWeek)
        assertEquals(WeekCounts(used = 1, thrownOut = 0, usedInTime = 1), summary.lastWeek)
    }

    @Test
    fun weeks_areTheLastFour_oldestFirst_endingWithThisWeek() {
        val summary = summarize(used("Milk", on = LocalDate.of(2026, 10, 20)), thrownOut("Eggs"))
        assertEquals(
            listOf(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 26), LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 9)),
            summary.weeks.map { it.start }
        )
        assertEquals(listOf(1, 0, 0, 0), summary.weeks.map { it.counts.used })
        assertEquals(listOf(0, 0, 0, 1), summary.weeks.map { it.counts.thrownOut })
    }

    @Test
    fun usedInTime_meansOnOrBeforeTheDate() {
        val summary = summarize(
            used("On the day", expires = today),
            used("Early", expires = today.plusDays(1)),
            used("Late", expires = today.minusDays(1)),
        )
        assertEquals(3, summary.thisWeek.used)
        assertEquals(2, summary.thisWeek.usedInTime)
    }

    @Test
    fun thrownOutPercent_isRoundedAndNullWhenNothingFinished() {
        assertNull(WeekCounts().thrownOutPercent)
        assertEquals(33, WeekCounts(used = 2, thrownOut = 1).thrownOutPercent)
        assertEquals(67, WeekCounts(used = 1, thrownOut = 2).thrownOutPercent)
        assertEquals(33, WeekCounts(used = 1, thrownOut = 2).usedPercent)
        assertEquals(100, WeekCounts(thrownOut = 1).thrownOutPercent)
    }

    @Test
    fun mostThrownOut_topThreeOverFourWeeks_namesGroupedIgnoringCaseAndSpaces() {
        val threeWeeksAgo = InsightsCalculator.startOfWeek(today).minusWeeks(3)
        val summary = summarize(
            thrownOut("Spinach", on = today.minusDays(2)),
            thrownOut("spinach "), // newest, but "Spinach" is the spelling used most
            thrownOut("Spinach", on = threeWeeksAgo),
            thrownOut("Milk"),
            thrownOut("Whole  milk", on = today.minusDays(1)),
            thrownOut("whole milk"), // the newest spelling is shown
            thrownOut("Bread"),
            thrownOut("Cheese"),
            thrownOut("Old item", on = threeWeeksAgo.minusDays(1)), // older than four weeks
            used("Spinach"), // used, not thrown out
        )

        assertEquals(
            listOf(ThrownOutName("Spinach", 3), ThrownOutName("whole milk", 2), ThrownOutName("Bread", 1)),
            summary.mostThrownOut.map { it.copy(typicalDays = null) }
        )
    }

    @Test
    fun anItemMarkedUsed_countsEveryUnitThatWasLeft() {
        val summary = summarize(item("Yogurt", ItemEntity.STATUS_USED, quantity = 3))

        assertEquals(WeekCounts(used = 3, thrownOut = 0, usedInTime = 3), summary.thisWeek)
    }

    @Test
    fun anItemThrownOut_countsEveryUnitThatWasLeft() {
        val summary = summarize(item("Yogurt", ItemEntity.STATUS_DISCARDED, quantity = 2))

        assertEquals(2, summary.thisWeek.thrownOut)
        assertEquals(0, summary.thisWeek.used)
    }

    @Test
    fun unitsTakenOffWithUseOne_countAsUsedWhileTheItemIsStillInTheFridge() {
        val summary = summarize(item("Yogurt", ItemEntity.STATUS_ACTIVE, quantity = 2, usedUnits = 1))

        assertEquals(1, summary.thisWeek.used)
        assertTrue(summary.hasHistory)
    }

    @Test
    fun usingSomeAndThrowingOutTheRest_countsBothKinds() {
        // Four yogurts: two used with Use one, the last two thrown out.
        val summary = summarize(item("Yogurt", ItemEntity.STATUS_DISCARDED, quantity = 2, usedUnits = 2))

        assertEquals(WeekCounts(used = 2, thrownOut = 2, usedInTime = 2), summary.thisWeek)
    }

    @Test
    fun usedInTime_countsTheUnitsOfAnItemUsedBeforeItsDate() {
        val summary = summarize(
            item("On time", ItemEntity.STATUS_USED, expiresOn = today.plusDays(1), quantity = 3),
            item("Late", ItemEntity.STATUS_USED, expiresOn = today.minusDays(1), quantity = 2),
        )

        assertEquals(5, summary.thisWeek.used)
        assertEquals(3, summary.thisWeek.usedInTime)
    }

    @Test
    fun mostThrownOut_countsUnits() {
        val summary = summarize(
            item("Yogurt", ItemEntity.STATUS_DISCARDED, quantity = 3),
            thrownOut("Bread"),
            thrownOut("Bread"),
        )

        assertEquals(
            listOf(ThrownOutName("Yogurt", 3), ThrownOutName("Bread", 2)),
            summary.mostThrownOut.map { it.copy(typicalDays = null) }
        )
    }

    @Test
    fun pastDateInFridge_countsOnlyActiveItemsWhoseDateHasPassed() {
        val summary = summarize(
            item("Expired", ItemEntity.STATUS_ACTIVE, expiresOn = today.minusDays(1)),
            item("Due today", ItemEntity.STATUS_ACTIVE, expiresOn = today),
            item("Thrown out late", ItemEntity.STATUS_DISCARDED, expiresOn = today.minusDays(2)),
        )
        assertEquals(1, summary.pastDateInFridge)
    }

    @Test
    fun hasHistory_onlyWithSomethingFinishedInTheLastFourWeeks() {
        assertFalse(summarize(item("Milk", ItemEntity.STATUS_ACTIVE)).hasHistory)
        assertFalse(summarize(used("Old", on = today.minusWeeks(5))).hasHistory)
        assertTrue(summarize(used("Milk")).hasHistory)
    }

    @Test
    fun aChangeDatedInTheFuture_isIgnored() {
        // A phone with a wrong clock should not count tomorrow's change in today's numbers.
        val summary = summarize(used("Milk", on = today.plusDays(1)))
        assertEquals(0, summary.thisWeek.used)
    }

    @Test
    fun typicalDays_isTheMiddleOfHowLongEachLasted() {
        val summary = summarize(
            item("Spinach", ItemEntity.STATUS_DISCARDED, changedOn = today, addedOn = today.minusDays(4)),
            item("Spinach", ItemEntity.STATUS_DISCARDED, changedOn = today.minusDays(7), addedOn = today.minusDays(10)),
            item("Spinach", ItemEntity.STATUS_DISCARDED, changedOn = today.minusDays(14), addedOn = today.minusDays(23)),
            thrownOut("Bread"), // no added date, so no typical days
        )
        assertEquals(4, summary.mostThrownOut.first { it.name == "Spinach" }.typicalDays)
        assertNull(summary.mostThrownOut.first { it.name == "Bread" }.typicalDays)
    }

    @Test
    fun daysSinceThrownOut_countsFromTheLatestOne() {
        assertEquals(2, summarize(thrownOut("Milk", on = today.minusDays(5)), thrownOut("Eggs", on = today.minusDays(2))).daysSinceThrownOut)
        assertEquals(0, summarize(thrownOut("Milk")).daysSinceThrownOut)
        assertNull(summarize(used("Milk")).daysSinceThrownOut)
    }
}
