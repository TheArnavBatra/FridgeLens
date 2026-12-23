package com.cs407.fridgelens.ui.screens.household

import com.cs407.fridgelens.ui.screens.household.ActivityTimeText.Label
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityTimeTextTest {

    private val zone = ZoneId.of("America/Chicago")
    private val now = at(2026, 11, 19, 15, 30)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun label(createdAt: Long) = ActivityTimeText.label(createdAt, now, zone, Locale.US)

    @Test
    fun underAMinute_isJustNow_evenWhenTheClockIsSlightlyAhead() {
        assertEquals(Label.JustNow, label(now - 30_000))
        assertEquals(Label.JustNow, label(now + 20_000))
    }

    @Test
    fun underAnHour_countsMinutes() {
        assertEquals(Label.MinutesAgo(1), label(now - 60_000))
        assertEquals(Label.MinutesAgo(59), label(now - 59 * 60_000))
    }

    @Test
    fun earlierToday_showsTheTime() {
        assertEquals(Label.Today("9:05 AM"), label(at(2026, 11, 19, 9, 5)))
    }

    @Test
    fun yesterday_showsTheTime_evenLateInTheEvening() {
        assertEquals(Label.Yesterday("11:50 PM"), label(at(2026, 11, 18, 23, 50)))
    }

    @Test
    fun olderThisYear_showsMonthAndDay() {
        assertEquals(Label.OnDate("Nov 2"), label(at(2026, 11, 2, 12, 0)))
    }

    @Test
    fun lastYear_addsTheYear() {
        assertEquals(Label.OnDate("Dec 30, 2025"), label(at(2025, 12, 30, 8, 0)))
    }
}
