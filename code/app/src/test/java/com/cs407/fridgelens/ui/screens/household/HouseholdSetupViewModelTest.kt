package com.cs407.fridgelens.ui.screens.household

import com.cs407.fridgelens.data.household.HouseholdError
import com.cs407.fridgelens.data.household.HouseholdRepository
import com.cs407.fridgelens.data.household.HouseholdUser
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.model.Member
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HouseholdSetupViewModelTest {

    private val me = HouseholdUser("u1", "Hriday")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createHousehold_succeedsWithTheRepositoryResult() {
        val repository = FakeRepository()
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onNameChange("  Johnson St  ")

        viewModel.createHousehold()

        val state = viewModel.uiState.value
        assertEquals("Johnson St", repository.createdName)
        assertEquals("Johnson St", state.created?.name)
        assertEquals(state.created, state.household)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun createHousehold_withABlankNameShowsAnErrorAndSkipsTheRepository() {
        val repository = FakeRepository()
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onNameChange("   ")

        viewModel.createHousehold()

        assertEquals(HouseholdSetupError.BlankName, viewModel.uiState.value.error)
        assertNull(repository.createdName)
    }

    @Test
    fun joinHousehold_withAnUnknownCodeShowsCodeNotFound() {
        val repository = FakeRepository(failure = HouseholdError.InvalidCode)
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onCodeChange("kx742p")

        viewModel.joinHousehold()

        val state = viewModel.uiState.value
        assertEquals(HouseholdSetupError.CodeNotFound, state.error)
        assertNull(state.created)
        assertFalse(state.isLoading)
    }

    @Test
    fun joinHousehold_withAShortCodeNeverReachesTheRepository() {
        val repository = FakeRepository()
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onCodeChange("KX7")

        viewModel.joinHousehold()

        assertEquals(HouseholdSetupError.InvalidCode, viewModel.uiState.value.error)
        assertNull(repository.joinedCode)
    }

    @Test
    fun joinHousehold_succeedsWithTheUppercasedCode() {
        val repository = FakeRepository()
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onCodeChange("kx742p")

        viewModel.joinHousehold()

        assertEquals("KX742P", repository.joinedCode)
        assertEquals("KX742P", viewModel.uiState.value.created?.inviteCode)
    }

    @Test
    fun createHousehold_onANetworkErrorShowsItAndStopsLoading() {
        val repository = FakeRepository(failure = HouseholdError.Network)
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onNameChange("Johnson St")

        viewModel.createHousehold()

        val state = viewModel.uiState.value
        assertEquals(HouseholdSetupError.Network, state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun createHousehold_whenSignedOutShowsAGenericError() {
        val repository = FakeRepository(user = null)
        val viewModel = HouseholdSetupViewModel(repository)
        viewModel.onNameChange("Johnson St")

        viewModel.createHousehold()

        assertEquals(HouseholdSetupError.Generic, viewModel.uiState.value.error)
        assertNull(repository.createdName)
    }

    @Test
    fun editingAField_clearsTheError() {
        val viewModel = HouseholdSetupViewModel(FakeRepository())
        viewModel.createHousehold()

        viewModel.onNameChange("J")

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun consumeCreated_clearsTheOneShotResultButKeepsTheHousehold() {
        val viewModel = HouseholdSetupViewModel(FakeRepository())
        viewModel.onNameChange("Johnson St")
        viewModel.createHousehold()

        viewModel.consumeCreated()

        assertNull(viewModel.uiState.value.created)
        assertEquals("Johnson St", viewModel.uiState.value.household?.name)
    }

    private inner class FakeRepository(
        private val failure: HouseholdError? = null,
        private val user: HouseholdUser? = me,
    ) : HouseholdRepository {
        var createdName: String? = null
        var joinedCode: String? = null

        override fun currentUser() = user

        override suspend fun createHousehold(name: String, user: HouseholdUser): Household {
            failure?.let { throw it }
            createdName = name
            return Household("h1", name, "KX742P", listOf(Member(user.uid, user.displayName)))
        }

        override suspend fun joinHousehold(code: String, user: HouseholdUser): Household {
            failure?.let { throw it }
            joinedCode = code
            return Household("h1", "Johnson St", code, listOf(Member(user.uid, user.displayName)))
        }

        override fun currentHousehold(): Flow<Household?> = flowOf(null)

        override suspend fun leaveHousehold() = Unit
    }
}
