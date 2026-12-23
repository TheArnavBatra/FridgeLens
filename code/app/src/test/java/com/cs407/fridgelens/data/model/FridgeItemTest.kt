package com.cs407.fridgelens.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FridgeItemTest {

    private val today = LocalDate.of(2026, 10, 23)

    private fun item(expiresOn: LocalDate) =
        FridgeItem("1", "Milk", expiresOn, "You", "Door")

    @Test
    fun daysUntilExpiry_countsWholeDays() {
        assertEquals(0, item(today).daysUntilExpiry(today))
        assertEquals(3, item(today.plusDays(3)).daysUntilExpiry(today))
        assertEquals(-1, item(today.minusDays(1)).daysUntilExpiry(today))
    }

    @Test
    fun urgency_bucketsByDaysLeft() {
        assertEquals(Urgency.Expired, item(today.minusDays(1)).urgency(today))
        assertEquals(Urgency.UseSoon, item(today).urgency(today))
        assertEquals(Urgency.UseSoon, item(today.plusDays(2)).urgency(today))
        assertEquals(Urgency.ThisWeek, item(today.plusDays(3)).urgency(today))
        assertEquals(Urgency.ThisWeek, item(today.plusDays(7)).urgency(today))
        assertEquals(Urgency.Later, item(today.plusDays(8)).urgency(today))
    }
}
