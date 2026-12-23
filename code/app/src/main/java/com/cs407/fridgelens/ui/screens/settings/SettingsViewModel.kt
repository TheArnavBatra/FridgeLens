package com.cs407.fridgelens.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.auth.Account
import com.cs407.fridgelens.data.auth.AuthRepository
import com.cs407.fridgelens.data.settings.Appearance
import com.cs407.fridgelens.data.settings.AppearanceRepository
import com.cs407.fridgelens.data.settings.AppearanceStore
import com.cs407.fridgelens.data.settings.ReminderSettings
import com.cs407.fridgelens.data.settings.ReminderSettingsRepository
import com.cs407.fridgelens.data.settings.ReminderStore
import com.cs407.fridgelens.notifications.ExpiryNotifier
import com.cs407.fridgelens.notifications.ExpiryReminders
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Reminder settings for the Settings tab (AC-20), the light or dark appearance,
 * the signed-in account and signing out. Every reminder change is saved and then [recheck] runs the
 * expiry check, so turning reminders off clears the current one and a new
 * number of days takes effect straight away.
 */
class SettingsViewModel(
    private val repository: ReminderSettingsRepository,
    private val recheck: () -> Unit,
    private val signOutAccount: suspend () -> Unit,
    account: Flow<Account?>,
    private val appearanceRepository: AppearanceRepository
) : ViewModel() {

    /** Follow the phone, or always light or dark. MainActivity applies it as soon as it changes. */
    val appearance: StateFlow<Appearance> = appearanceRepository.appearance

    fun setAppearance(appearance: Appearance) {
        appearanceRepository.setAppearance(appearance)
    }

    private var signingOut = false

    val reminders: StateFlow<ReminderSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    /** Name and email of the signed-in account, or null when signed out. */
    val account: StateFlow<Account?> = account
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(enabled)
            recheck()
        }
    }

    fun setDaysAhead(days: Int) {
        viewModelScope.launch {
            repository.setDaysAhead(days)
            recheck()
        }
    }

    /** Signs out. This account's items stay on the phone for when it signs back in. */
    fun signOut() {
        if (signingOut) return
        signingOut = true
        viewModelScope.launch {
            try {
                signOutAccount()
            } finally {
                signingOut = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                val auth = AuthRepository()
                SettingsViewModel(
                    repository = ReminderStore.get(app),
                    recheck = { ExpiryReminders.checkNow(app) },
                    signOutAccount = {
                        auth.signOut(app)
                        // The items stay, but a reminder naming them should not.
                        ExpiryNotifier.notify(app, emptyList())
                    },
                    account = auth.account,
                    appearanceRepository = AppearanceStore.get(app)
                )
            }
        }
    }
}
