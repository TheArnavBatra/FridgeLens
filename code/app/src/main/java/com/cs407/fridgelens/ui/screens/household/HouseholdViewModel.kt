package com.cs407.fridgelens.ui.screens.household

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.account.CurrentAccount
import com.cs407.fridgelens.data.activity.ActivityRepository
import com.cs407.fridgelens.data.activity.RoomActivityRepository
import com.cs407.fridgelens.data.household.HouseholdRepository
import com.cs407.fridgelens.data.household.Households
import com.cs407.fridgelens.data.model.ActivityEvent
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.data.household.HouseholdError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface HouseholdUiState {
    /** Waiting for the first answer. */
    data object Loading : HouseholdUiState

    /** Signed out, or signed in without a household. */
    data object None : HouseholdUiState

    data class Present(
        val household: Household,
        /** Who added, used or discarded what in this household, newest first (AC-17). */
        val activity: List<ActivityEvent> = emptyList(),
        /** The signed-in member, so the feed can say "You" instead of their name. */
        val currentUid: String? = null
    ) : HouseholdUiState
}

/** Why leaving the household failed, shown as a message on the Household tab. */
enum class LeaveHouseholdError {
    /** The server could not be reached. Leaving needs a connection. */
    Network,

    /** Signed out, or an unexpected failure. */
    Generic,
}

/** Progress of Leave household (AC-41). */
data class LeaveHouseholdUiState(
    val isLeaving: Boolean = false,
    val error: LeaveHouseholdError? = null,
    /** One-shot: set once the user has left, cleared by [HouseholdViewModel.consumeLeft]. */
    val left: Boolean = false
)

/** The user's current household and its activity, for the Household tab, Invite screen and launch routing. */
class HouseholdViewModel(
    private val repository: HouseholdRepository,
    private val activity: ActivityRepository,
    private val currentUid: () -> String?
) : ViewModel() {

    val uiState: StateFlow<HouseholdUiState> =
        combine(repository.currentHousehold(), activity.observeRecent()) { household, events ->
            if (household == null) {
                HouseholdUiState.None
            } else {
                HouseholdUiState.Present(
                    household = household,
                    // Events from a household the user has since left stay in Room; only show this one's.
                    activity = events.filter { it.householdId == null || it.householdId == household.id },
                    currentUid = currentUid()
                )
            }
        }
            // Forget the last value when nobody is watching, so a user who signs in after
            // someone else never starts from the previous user's household.
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS, replayExpirationMillis = 0),
                HouseholdUiState.Loading
            )

    private val _leaveState = MutableStateFlow(LeaveHouseholdUiState())
    val leaveState: StateFlow<LeaveHouseholdUiState> = _leaveState.asStateFlow()

    /** Takes the signed-in member out of the household. On failure nothing changes and an error shows. */
    fun leaveHousehold() {
        if (_leaveState.value.isLeaving) return
        _leaveState.value = LeaveHouseholdUiState(isLeaving = true)
        viewModelScope.launch {
            try {
                repository.leaveHousehold()
                _leaveState.value = LeaveHouseholdUiState(left = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = if (e == HouseholdError.Network) LeaveHouseholdError.Network else LeaveHouseholdError.Generic
                _leaveState.value = LeaveHouseholdUiState(error = error)
            }
        }
    }

    /** Call once the setup screen has been opened, so coming back does not open it again. */
    fun consumeLeft() {
        _leaveState.update { it.copy(left = false) }
    }

    fun dismissLeaveError() {
        _leaveState.update { it.copy(error = null) }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                HouseholdViewModel(
                    repository = Households.repository(app),
                    activity = RoomActivityRepository.create(app),
                    currentUid = { CurrentAccount.uid() }
                )
            }
        }
    }
}
