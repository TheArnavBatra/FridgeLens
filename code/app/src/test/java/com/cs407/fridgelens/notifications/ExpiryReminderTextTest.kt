package com.cs407.fridgelens.notifications

import com.cs407.fridgelens.data.model.FridgeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ExpiryReminderTextTest {

    @Test
    fun itemsToRemind_keepsOnlyTheNextTwoDays_soonestFirst() {
        val today = LocalDate.of(2026, 10, 24)
        val items = listOf(
            FridgeItem("1", "Milk", today.plusDays(2), "You", "Door"),
            FridgeItem("2", "Hummus", today.minusDays(1), "You", "Door"),
            FridgeItem("3", "Yogurt", today, "You", "Top shelf"),
            FridgeItem("4", "Cheese", today.plusDays(3), "You", "Top shelf")
        )

        assertEquals(listOf("Yogurt", "Milk"), ExpiryReminderText.itemsToRemind(items, today).map { it.name })
    }

    @Test
    fun itemsToRemind_followsTheDaysChosenInSettings() {
        val today = LocalDate.of(2026, 11, 11)
        val items = listOf(
            FridgeItem("1", "Milk", today.plusDays(1), "You", "Door"),
            FridgeItem("2", "Yogurt", today.plusDays(2), "You", "Top shelf"),
            FridgeItem("3", "Cheese", today.plusDays(3), "You", "Top shelf"),
            FridgeItem("4", "Hummus", today.minusDays(1), "You", "Door")
        )

        assertEquals(listOf("Milk"), ExpiryReminderText.itemsToRemind(items, today, daysAhead = 1).map { it.name })
        assertEquals(listOf("Milk", "Yogurt"), ExpiryReminderText.itemsToRemind(items, today, daysAhead = 2).map { it.name })
        assertEquals(
            listOf("Milk", "Yogurt", "Cheese"),
            ExpiryReminderText.itemsToRemind(items, today, daysAhead = 3).map { it.name }
        )
    }

    @Test
    fun shouldPost_nothingDue_neverPosts() {
        val today = LocalDate.of(2026, 11, 11)
        assertFalse(ExpiryReminderText.shouldPost(0, null, today, force = false))
        assertFalse(ExpiryReminderText.shouldPost(0, null, today, force = true))
    }

    @Test
    fun shouldPost_oncePerDay() {
        val today = LocalDate.of(2026, 11, 11)
        assertTrue(ExpiryReminderText.shouldPost(2, null, today, force = false))
        assertTrue(ExpiryReminderText.shouldPost(2, today.minusDays(1), today, force = false))
        assertFalse(ExpiryReminderText.shouldPost(2, today, today, force = false))
    }

    @Test
    fun shouldPost_checkTheUserStarted_ignoresTheDailyLimit() {
        val today = LocalDate.of(2026, 11, 11)
        assertTrue(ExpiryReminderText.shouldPost(1, today, today, force = true))
    }

    private val words = SummaryWords(and = "and", more = { "$it more" })

    @Test
    fun itemSummary_readsNaturally() {
        assertEquals("", ExpiryReminderText.itemSummary(emptyList(), words))
        assertEquals("Hummus", ExpiryReminderText.itemSummary(listOf("Hummus"), words))
        assertEquals("Hummus and Greek yogurt", ExpiryReminderText.itemSummary(listOf("Hummus", "Greek yogurt"), words))
        assertEquals(
            "Hummus, Greek yogurt and Whole milk",
            ExpiryReminderText.itemSummary(listOf("Hummus", "Greek yogurt", "Whole milk"), words)
        )
        assertEquals(
            "Hummus, Greek yogurt, Whole milk and 2 more",
            ExpiryReminderText.itemSummary(listOf("Hummus", "Greek yogurt", "Whole milk", "Spinach", "Pasta"), words)
        )
    }

    @Test
    fun itemSummary_usesTheWordsItIsGiven_notFixedEnglish() {
        val spanish = SummaryWords(and = "y", more = { "$it más" })
        assertEquals("Leche y Queso", ExpiryReminderText.itemSummary(listOf("Leche", "Queso"), spanish))
        assertEquals(
            "Leche, Queso, Pan y 1 más",
            ExpiryReminderText.itemSummary(listOf("Leche", "Queso", "Pan", "Uvas"), spanish)
        )
    }

    @Test
    fun delayUntil_laterToday() {
        val now = LocalDateTime.of(2026, 10, 24, 7, 30)
        assertEquals(Duration.ofMinutes(90), ExpiryReminderText.delayUntil(LocalTime.of(9, 0), now))
    }

    @Test
    fun delayUntil_rollsToTomorrow_whenTimeHasPassed() {
        val now = LocalDateTime.of(2026, 10, 24, 9, 0)
        assertEquals(Duration.ofHours(24), ExpiryReminderText.delayUntil(LocalTime.of(9, 0), now))
        val evening = LocalDateTime.of(2026, 10, 24, 21, 0)
        assertEquals(Duration.ofHours(12), ExpiryReminderText.delayUntil(LocalTime.of(9, 0), evening))
    }
}
