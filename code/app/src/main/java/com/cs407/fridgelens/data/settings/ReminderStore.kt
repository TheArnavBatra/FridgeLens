package com.cs407.fridgelens.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.cs407.fridgelens.data.account.CurrentAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Small on-device store for the expiry reminder: one file per account, so
 * each person keeps their own settings on a shared phone. Kept out of Room
 * because it never syncs.
 */
class ReminderStore(private val dataStore: DataStore<Preferences>) : ReminderSettingsRepository {

    override val settings: Flow<ReminderSettings> = dataStore.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[ENABLED] ?: true,
            daysAhead = ReminderSettings.clampDays(prefs[DAYS_AHEAD] ?: ReminderSettings.DEFAULT_DAYS_AHEAD)
        )
    }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[ENABLED] = enabled }
    }

    override suspend fun setDaysAhead(days: Int) {
        dataStore.edit { it[DAYS_AHEAD] = ReminderSettings.clampDays(days) }
    }

    /** The day the last reminder was posted, or null if there has not been one. */
    suspend fun lastRemindedOn(): LocalDate? =
        dataStore.data.first()[LAST_REMINDED_DAY]?.let(LocalDate::ofEpochDay)

    suspend fun setLastRemindedOn(day: LocalDate) {
        dataStore.edit { it[LAST_REMINDED_DAY] = day.toEpochDay() }
    }

    companion object {
        private val ENABLED = booleanPreferencesKey("enabled")
        private val DAYS_AHEAD = intPreferencesKey("days_ahead")
        private val LAST_REMINDED_DAY = longPreferencesKey("last_reminded_day")

        private val stores = mutableMapOf<String, ReminderStore>()

        /** The store of whoever is signed in right now. */
        @Synchronized
        fun get(context: Context): ReminderStore {
            val app = context.applicationContext
            val uid = CurrentAccount.uidOrSignedOut()
            // DataStore allows only one instance per file, so each is created once and kept.
            return stores.getOrPut(uid) {
                ReminderStore(PreferenceDataStoreFactory.create { app.preferencesDataStoreFile("reminders-$uid") })
            }
        }
    }
}
