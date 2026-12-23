package com.cs407.fridgelens.ui.screens.fridge

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncStatusViewModelTest {

    private val pending = MutableStateFlow(0)
    private val online = MutableStateFlow(true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = SyncStatusViewModel(pending, online).also {
        // The state is only live while something collects it.
        it.waitingOffline.launchIn(CoroutineScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun online_reportsNothingEvenWithChangesPending() {
        pending.value = 3

        assertEquals(0, viewModel().waitingOffline.value)
    }

    @Test
    fun offlineWithNothingPending_reportsNothing() {
        online.value = false

        assertEquals(0, viewModel().waitingOffline.value)
    }

    @Test
    fun offline_reportsTheNumberOfChangesWaiting() {
        online.value = false
        pending.value = 2

        assertEquals(2, viewModel().waitingOffline.value)
    }

    @Test
    fun offline_countGrowsAsMoreChangesAreMade() {
        online.value = false
        val viewModel = viewModel()
        assertEquals(0, viewModel.waitingOffline.value)

        pending.value = 1
        assertEquals(1, viewModel.waitingOffline.value)

        pending.value = 4
        assertEquals(4, viewModel.waitingOffline.value)
    }

    @Test
    fun reconnecting_clearsTheMessage() {
        online.value = false
        pending.value = 2
        val viewModel = viewModel()
        assertEquals(2, viewModel.waitingOffline.value)

        online.value = true

        assertEquals(0, viewModel.waitingOffline.value)
    }
}
