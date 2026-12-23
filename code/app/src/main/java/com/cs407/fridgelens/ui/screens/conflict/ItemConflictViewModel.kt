package com.cs407.fridgelens.ui.screens.conflict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.sync.ItemConflictCase
import com.cs407.fridgelens.data.sync.ItemConflictRepository
import com.cs407.fridgelens.data.sync.RoomItemConflictRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The conflict the dialog is asking about, and whether the user's choice is being saved. */
data class ItemConflictUiState(
    val case: ItemConflictCase,
    val isWorking: Boolean = false,
    /** The last choice could not be saved; the dialog stays so the user can try again. */
    val failed: Boolean = false,
)

/**
 * Asks about one conflicting item at a time (AC-43). Keep mine and Keep theirs settle it;
 * Decide later (or dismissing the dialog) hides it for now. The edit stays waiting on the phone,
 * so nothing is lost, and the dialog comes back when the app is opened again.
 */
class ItemConflictViewModel(private val repository: ItemConflictRepository) : ViewModel() {

    private val decideLater = MutableStateFlow<Set<ItemConflictCase>>(emptySet())
    private val working = MutableStateFlow(false)
    private val failed = MutableStateFlow(false)

    /** The first conflict not put off, or null when there is nothing to ask. */
    val uiState: StateFlow<ItemConflictUiState?> =
        combine(repository.observeConflicts(), decideLater, working, failed) { cases, later, busy, error ->
            // A roommate saving again makes a new case, so a put-off item asks again.
            cases.firstOrNull { it !in later }?.let { ItemConflictUiState(it, busy, error) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun keepMine() = settle { repository.keepMine(it) }

    fun keepTheirs() = settle { repository.keepTheirs(it) }

    fun decideLater() {
        val case = uiState.value?.case ?: return
        failed.value = false
        decideLater.update { it + case }
    }

    private fun settle(choice: suspend (ItemConflictCase) -> Unit) {
        val case = uiState.value?.case ?: return
        if (working.value) return
        working.value = true
        failed.value = false
        viewModelScope.launch {
            try {
                choice(case)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed.value = true
            } finally {
                working.value = false
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                ItemConflictViewModel(RoomItemConflictRepository.create(app))
            }
        }
    }
}
