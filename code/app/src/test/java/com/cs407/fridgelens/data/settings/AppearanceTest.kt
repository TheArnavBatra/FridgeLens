package com.cs407.fridgelens.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {

    @Test
    fun system_followsThePhone() {
        assertTrue(Appearance.System.isDark(systemIsDark = true))
        assertFalse(Appearance.System.isDark(systemIsDark = false))
    }

    @Test
    fun lightAndDark_ignoreThePhone() {
        assertFalse(Appearance.Light.isDark(systemIsDark = true))
        assertTrue(Appearance.Dark.isDark(systemIsDark = false))
    }

    @Test
    fun fromName_readsASavedChoice() {
        assertEquals(Appearance.Dark, Appearance.fromName("Dark"))
        assertEquals(Appearance.Light, Appearance.fromName("Light"))
    }

    @Test
    fun fromName_followsThePhoneWhenNothingUsableIsSaved() {
        assertEquals(Appearance.System, Appearance.fromName(null))
        assertEquals(Appearance.System, Appearance.fromName("Sepia"))
    }
}
