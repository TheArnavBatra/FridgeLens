package com.cs407.fridgelens.data.settings

import kotlinx.coroutines.flow.Flow

/** What the user chose on the Settings tab for expiry reminders (AC-20). */
data class ReminderSettings(
    val enabled: Boolean = true,
    /** Remind about items whose date is this many days away or fewer. */
    val daysAhead: Int = DEFAULT_DAYS_AHEAD
) {
    companion object {
        const val DEFAULT_DAYS_AHEAD = 2
        val DAYS_AHEAD_CHOICES = listOf(1, 2, 3)

        /** Keeps a stored value inside the choices the screen offers. */
        fun clampDays(days: Int): Int = days.coerceIn(DAYS_AHEAD_CHOICES.first(), DAYS_AHEAD_CHOICES.last())
    }
}

/** Where reminder settings are read and saved. The Settings screen only sees this. */
interface ReminderSettingsRepository {
    val settings: Flow<ReminderSettings>

    suspend fun setEnabled(enabled: Boolean)

    suspend fun setDaysAhead(days: Int)
}
