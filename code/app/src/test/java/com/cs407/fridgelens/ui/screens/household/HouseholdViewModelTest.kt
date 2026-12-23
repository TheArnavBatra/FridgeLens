package com.cs407.fridgelens.ui.screens.household

import com.cs407.fridgelens.data.activity.ActivityRepository
import com.cs407.fridgelens.data.household.HouseholdError
import com.cs407.fridgelens.data.household.HouseholdRepository
import com.cs407.fridgelens.data.household.HouseholdUser
import com.cs407.fridgelens.data.model.ActivityAction
import com.cs407.fridgelens.data.model.ActivityEvent
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.model.Member
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
class HouseholdViewModelTest {

    private val household = Household("h1", "Flat 3", "ABC123", listOf(Member("me", "Tejal"), Member("u2", "Arnav")))
    private val households = MutableStateFlow<Household?>(null)
    private val events = MutableStateFlow<List<ActivityEvent>>(emptyList())

    private val householdRepository = object : HouseholdRepository {
        override fun currentUser() = HouseholdUser("me", "Tejal")
        override suspend fun createHousehold(name: String, user: HouseholdUser) = household
        override suspend fun joinHousehold(code: String, user: HouseholdUser) = household
        override fun currentHousehold(): Flow<Household?> = households
        override suspend fun leaveHousehold() {
            leaveCalls++
            leaveFailure?.let { throw it }
            households.value = null
        }
    }
    private var leaveCalls = 0
    private var leaveFailure: Exception? = null
    private val activityRepository = object : ActivityRepository {
        override fun observeRecent(): Flow<List<ActivityEvent>> = events
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = HouseholdViewModel(householdRepository, activityRepository) { "me" }.also {
        it.uiState.launchIn(CoroutineScope(UnconfinedTestDispatcher()))
    }

    private fun event(id: String, householdId: String?, createdAt: Long) =
        ActivityEvent(id, householdId, "u2", "Arnav", ActivityAction.ADDED, "item", "Milk", createdAt)

    @Test
    fun noHousehold_isNone_whateverActivityRoomHolds() {
        events.value = listOf(event("e1", "h1", 100))
        assertEquals(HouseholdUiState.None, viewModel().uiState.value)
    }

    @Test
    fun withHousehold_showsItsActivity_andWhoIsSignedIn() {
        households.value = household
        val mine = listOf(event("e2", "h1", 200), event("e1", "h1", 100))
        events.value = mine

        assertEquals(HouseholdUiState.Present(household, mine, currentUid = "me"), viewModel().uiState.value)
    }

    @Test
    fun activityFromAnotherHousehold_isLeftOut_butUnassignedEventsStay() {
        households.value = household
        events.value = listOf(event("old", "h0", 300), event("new", "h1", 200), event("local", null, 100))

        val state = viewModel().uiState.value as HouseholdUiState.Present
        assertEquals(listOf("new", "local"), state.activity.map { it.id })
    }

    @Test
    fun newEvent_updatesTheFeed_withoutARefresh() {
        households.value = household
        val vm = viewModel()
        events.value = listOf(event("e1", "h1", 100))
        assertEquals(1, (vm.uiState.value as HouseholdUiState.Present).activity.size)

        events.value = listOf(event("e2", "h1", 200), event("e1", "h1", 100))
        assertEquals(listOf("e2", "e1"), (vm.uiState.value as HouseholdUiState.Present).activity.map { it.id })
    }

    @Test
    fun leaveHousehold_leavesAndReportsItOnce() {
        households.value = household
        val vm = viewModel()

        vm.leaveHousehold()

        assertEquals(1, leaveCalls)
        assertEquals(LeaveHouseholdUiState(left = true), vm.leaveState.value)
        assertEquals(HouseholdUiState.None, vm.uiState.value)

        vm.consumeLeft()
        assertEquals(LeaveHouseholdUiState(), vm.leaveState.value)
    }

    @Test
    fun leaveHousehold_offline_showsTheNetworkErrorAndKeepsTheHousehold() {
        households.value = household
        leaveFailure = HouseholdError.Network
        val vm = viewModel()

        vm.leaveHousehold()

        assertEquals(LeaveHouseholdUiState(error = LeaveHouseholdError.Network), vm.leaveState.value)
        assertEquals(household, (vm.uiState.value as HouseholdUiState.Present).household)
    }

    @Test
    fun leaveHousehold_otherFailure_showsTheGenericError_andCanBeDismissed() {
        households.value = household
        leaveFailure = HouseholdError.Unknown(IllegalStateException("denied"))
        val vm = viewModel()

        vm.leaveHousehold()
        assertEquals(LeaveHouseholdError.Generic, vm.leaveState.value.error)

        vm.dismissLeaveError()
        assertEquals(LeaveHouseholdUiState(), vm.leaveState.value)
    }

    @Test
    fun leaveHousehold_afterAFailure_canBeTriedAgain() {
        households.value = household
        leaveFailure = HouseholdError.Network
        val vm = viewModel()
        vm.leaveHousehold()

        leaveFailure = null
        vm.leaveHousehold()

        assertEquals(2, leaveCalls)
        assertEquals(LeaveHouseholdUiState(left = true), vm.leaveState.value)
    }
}
