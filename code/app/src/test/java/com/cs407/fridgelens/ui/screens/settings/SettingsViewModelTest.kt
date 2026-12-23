package com.cs407.fridgelens.ui.screens.settings

import com.cs407.fridgelens.data.settings.Appearance
import com.cs407.fridgelens.data.settings.AppearanceRepository
import com.cs407.fridgelens.data.settings.ReminderSettings
import com.cs407.fridgelens.data.settings.ReminderSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val repository = FakeReminderSettings()
    private val appearance = object : AppearanceRepository {
        override val appearance = MutableStateFlow(Appearance.System)
        override fun setAppearance(appearance: Appearance) {
            this.appearance.value = appearance
        }
    }
    private var rechecks = 0
    private var signOuts = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SettingsViewModel(
        repository,
        recheck = { rechecks++ },
        signOutAccount = { signOuts++ },
        account = flowOf(null),
        appearanceRepository = appearance
    ).also {
        it.reminders.launchIn(CoroutineScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun appearance_startsWithTheSavedChoice_andSavesANewOne() {
        appearance.setAppearance(Appearance.Light)
        val vm = viewModel()
        assertEquals(Appearance.Light, vm.appearance.value)

        vm.setAppearance(Appearance.Dark)

        assertEquals(Appearance.Dark, vm.appearance.value)
        assertEquals(Appearance.Dark, appearance.appearance.value)
    }

    @Test
    fun startsWithTheSavedSettings() {
        repository.state.value = ReminderSettings(enabled = false, daysAhead = 3)
        assertEquals(ReminderSettings(enabled = false, daysAhead = 3), viewModel().reminders.value)
    }

    @Test
    fun turningRemindersOff_savesAndRechecks() {
        val vm = viewModel()
        vm.setRemindersEnabled(false)

        assertFalse(vm.reminders.value.enabled)
        assertEquals(1, rechecks)
    }

    @Test
    fun choosingDays_savesAndRechecks() {
        val vm = viewModel()
        vm.setDaysAhead(1)
        vm.setDaysAhead(3)

        assertEquals(3, vm.reminders.value.daysAhead)
        assertTrue(vm.reminders.value.enabled)
        assertEquals(2, rechecks)
    }

    @Test
    fun signOut_signsOutWithoutAskingOrTouchingSettings() {
        val vm = viewModel()
        vm.signOut()

        assertEquals(1, signOuts)
        assertEquals(0, rechecks)
    }
}

private class FakeReminderSettings : ReminderSettingsRepository {
    val state = MutableStateFlow(ReminderSettings())
    override val settings = state

    override suspend fun setEnabled(enabled: Boolean) {
        state.value = state.value.copy(enabled = enabled)
    }

    override suspend fun setDaysAhead(days: Int) {
        state.value = state.value.copy(daysAhead = ReminderSettings.clampDays(days))
    }
}
