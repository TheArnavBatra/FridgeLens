package com.cs407.fridgelens.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTargetTest {

    @Test
    fun forItems_oneItemOpensThatItem() {
        assertEquals(ReminderTarget.Item("a"), ReminderTarget.forItems(listOf("a")))
    }

    @Test
    fun forItems_severalItemsOpenTheFridge() {
        assertEquals(ReminderTarget.Fridge, ReminderTarget.forItems(listOf("a", "b")))
    }

    @Test
    fun forItems_noItemsOpenTheFridge() {
        assertEquals(ReminderTarget.Fridge, ReminderTarget.forItems(emptyList()))
    }

    @Test
    fun fromExtras_readsAnItemId() {
        assertEquals(ReminderTarget.Item("a"), ReminderTarget.fromExtras(itemId = "a", openFridge = false))
    }

    @Test
    fun fromExtras_readsTheFridgeFlag() {
        assertEquals(ReminderTarget.Fridge, ReminderTarget.fromExtras(itemId = null, openFridge = true))
    }

    @Test
    fun fromExtras_anItemWinsOverTheFridgeFlag() {
        assertEquals(ReminderTarget.Item("a"), ReminderTarget.fromExtras(itemId = "a", openFridge = true))
    }

    @Test
    fun fromExtras_isNullForANormalLaunch() {
        assertNull(ReminderTarget.fromExtras(itemId = null, openFridge = false))
    }

    @Test
    fun fromExtras_ignoresABlankItemId() {
        assertNull(ReminderTarget.fromExtras(itemId = "", openFridge = false))
    }
}
