package com.cs407.fridgelens.ui.screens.fridge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.account.CurrentAccount
import com.cs407.fridgelens.data.inventory.ItemRepository
import com.cs407.fridgelens.data.inventory.RoomItemRepository
import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.data.model.Urgency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Which items the Fridge list shows: everyone's, only mine, or only the shared ones. */
enum class FridgeFilter { All, Mine, Shared }

/** State for the Fridge screen: items grouped by how soon they expire, under the chosen filter. */
data class FridgeUiState(
    val filter: FridgeFilter = FridgeFilter.All,
    val sections: Map<Urgency, List<FridgeItem>> = emptyMap(),
    val expiringSoonCount: Int = 0,
    /** True until Room has answered, so a slow first read is not shown as an empty fridge. */
    val isLoading: Boolean = true,
    /** Whether the fridge holds anything at all, whatever the filter shows. */
    val hasItems: Boolean = false,
    /** Undo could not put the item back. Cleared by [FridgeViewModel.onRestoreErrorShown]. */
    val restoreFailed: Boolean = false
) {
    val isEmpty: Boolean get() = sections.isEmpty()

    /** The fridge has items, but none under Mine or Shared (AC-44). */
    val noMatches: Boolean get() = isEmpty && hasItems
}

/**
 * Keeps the Fridge list live from Room, so a change made here or by a roommate shows up
 * without a refresh. Marking an item used or discarded can be undone through [restore].
 */
class FridgeViewModel(
    private val repository: ItemRepository,
    private val currentUid: () -> String?
) : ViewModel() {

    private val items = repository.observeActive()
    private val filter = MutableStateFlow(FridgeFilter.All)
    private val restoreFailed = MutableStateFlow(false)

    val uiState: StateFlow<FridgeUiState> = combine(items, filter, restoreFailed) { all, current, failed ->
        val visible = when (current) {
            FridgeFilter.All -> all
            FridgeFilter.Mine -> currentUid()?.let { uid -> all.filter { it.addedByUid == uid } }.orEmpty()
            FridgeFilter.Shared -> all.filter { it.shared }
        }
        FridgeUiState(
            filter = current,
            sections = visible
                .sortedBy { it.expiresOn }
                .groupBy { it.urgency() }
                .toSortedMap(),
            expiringSoonCount = visible.count { it.urgency() == Urgency.UseSoon },
            isLoading = false,
            hasItems = all.isNotEmpty(),
            restoreFailed = failed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FridgeUiState())

    fun setFilter(newFilter: FridgeFilter) {
        filter.value = newFilter
    }

    /** Undo for Mark used or Mark discarded: the item returns to the list. */
    fun restore(itemId: String) {
        viewModelScope.launch {
            try {
                repository.restore(itemId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                restoreFailed.value = true
            }
        }
    }

    /** Call once the screen has said that Undo failed, so it is not said twice. */
    fun onRestoreErrorShown() {
        restoreFailed.value = false
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                FridgeViewModel(
                    repository = RoomItemRepository.create(app),
                    currentUid = { CurrentAccount.uid() }
                )
            }
        }
    }
}
