package com.cs407.fridgelens.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSettingsTest {

    @Test
    fun defaults_areOnAndTwoDays() {
        val settings = ReminderSettings()
        assertTrue(settings.enabled)
        assertEquals(2, settings.daysAhead)
    }

    @Test
    fun clampDays_keepsStoredValuesInsideTheChoices() {
        assertEquals(1, ReminderSettings.clampDays(0))
        assertEquals(1, ReminderSettings.clampDays(1))
        assertEquals(3, ReminderSettings.clampDays(3))
        assertEquals(3, ReminderSettings.clampDays(7))
    }
}
