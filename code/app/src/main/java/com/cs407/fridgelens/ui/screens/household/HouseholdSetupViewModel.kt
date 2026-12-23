package com.cs407.fridgelens.ui.screens.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.InviteCode
import com.cs407.fridgelens.data.household.HouseholdError
import com.cs407.fridgelens.data.household.HouseholdRepository
import com.cs407.fridgelens.data.household.HouseholdUser
import com.cs407.fridgelens.data.household.Households
import com.cs407.fridgelens.data.model.Household
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Why creating or joining a household failed, shown as a message on the screen. */
enum class HouseholdSetupError {
    /** The household name is empty. */
    BlankName,

    /** The code is not 6 valid characters. Checked before asking the server. */
    InvalidCode,

    /** No household uses this code. */
    CodeNotFound,

    /** The server could not be reached. */
    Network,

    /** Signed out, or an unexpected failure. */
    Generic,
}

/** State for the create-or-join household screen. */
data class HouseholdSetupUiState(
    val name: String = "",
    val code: String = "",
    val isLoading: Boolean = false,
    val error: HouseholdSetupError? = null,
    /** One-shot result: set when a household is ready, cleared by [HouseholdSetupViewModel.consumeCreated]. */
    val created: Household? = null,
    /** The most recent result, kept so the Invite screen can show it. */
    val household: Household? = null
)

/** Creates a household or joins one by invite code, then hands the result to the Invite screen. */
class HouseholdSetupViewModel(
    private val repository: HouseholdRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HouseholdSetupUiState())
    val uiState: StateFlow<HouseholdSetupUiState> = _uiState.asStateFlow()

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name, error = null) }
    }

    fun onCodeChange(input: String) {
        _uiState.update { it.copy(code = InviteCode.normalize(input), error = null) }
    }

    fun createHousehold() {
        val state = _uiState.value
        if (state.isLoading) return
        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(error = HouseholdSetupError.BlankName) }
            return
        }
        submit { user -> repository.createHousehold(name, user) }
    }

    fun joinHousehold() {
        val state = _uiState.value
        if (state.isLoading) return
        if (!InviteCode.isValid(state.code)) {
            _uiState.update { it.copy(error = HouseholdSetupError.InvalidCode) }
            return
        }
        submit { user -> repository.joinHousehold(state.code, user) }
    }

    /** Call once the Invite screen has been shown so going back doesn't re-trigger it. */
    fun consumeCreated() {
        _uiState.update { it.copy(created = null) }
    }

    private fun submit(action: suspend (HouseholdUser) -> Household) {
        val user = repository.currentUser()
        if (user == null) {
            _uiState.update { it.copy(error = HouseholdSetupError.Generic) }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val household = action(user)
                _uiState.update { it.copy(isLoading = false, created = household, household = household) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.toSetupError()) }
            }
        }
    }

    private fun Exception.toSetupError(): HouseholdSetupError = when (this) {
        HouseholdError.InvalidCode -> HouseholdSetupError.CodeNotFound
        HouseholdError.Network -> HouseholdSetupError.Network
        else -> HouseholdSetupError.Generic
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                HouseholdSetupViewModel(Households.repository(requireNotNull(this[APPLICATION_KEY])))
            }
        }
    }
}
