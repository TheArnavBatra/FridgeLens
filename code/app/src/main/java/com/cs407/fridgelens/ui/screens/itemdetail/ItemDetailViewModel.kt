package com.cs407.fridgelens.ui.screens.itemdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.inventory.ItemRepository
import com.cs407.fridgelens.data.inventory.RoomItemRepository
import com.cs407.fridgelens.data.model.FridgeItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State for one item's detail screen. */
data class ItemDetailUiState(
    val item: FridgeItem? = null,
    /** False until Room has answered, so a slow first read is not mistaken for a missing item. */
    val isLoaded: Boolean = false,
    /** True from the moment the user taps Mark used or Mark discarded until [outcome] is set. */
    val isUpdating: Boolean = false,
    /** The last Use one, Mark used or Mark discarded was not saved, so the item is unchanged (AC-44). */
    val updateFailed: Boolean = false,
    /** Set once the user's own change is saved. The screen reports it and closes. */
    val outcome: ItemAction? = null
) {
    /** A roommate used or discarded the item while this screen was open. */
    val isGone: Boolean get() = isLoaded && item == null && !isUpdating && outcome == null
}

/** State for one item's detail screen. The item stays live, so a change from a roommate shows up. */
class ItemDetailViewModel(
    private val itemId: String,
    private val repository: ItemRepository
) : ViewModel() {

    private val update = MutableStateFlow(Update())

    val uiState: StateFlow<ItemDetailUiState> =
        combine(repository.observeActiveItem(itemId), update) { item, update ->
            ItemDetailUiState(
                item = item,
                isLoaded = true,
                isUpdating = update.inProgress,
                updateFailed = update.failed,
                outcome = update.outcome
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemDetailUiState())

    fun markUsed() = applyChange(ItemAction.Kind.Used) { repository.markUsed(itemId) }

    fun markDiscarded() = applyChange(ItemAction.Kind.Discarded) { repository.markDiscarded(itemId) }

    /**
     * Uses one unit of an item that has several: the quantity drops and the screen stays open.
     * The screen only offers this while several are left; if a roommate used the others in
     * the meantime, using the last unit is the same as marking the item used.
     */
    fun useOne() {
        val item = uiState.value.item ?: return
        if (item.quantity <= 1) {
            markUsed()
            return
        }
        update.value = Update()
        viewModelScope.launch {
            try {
                repository.useOne(itemId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The quantity on screen is unchanged, so the user can tap again.
                update.value = Update(failed = true)
            }
        }
    }

    /**
     * Runs [change] and then reports it through the outcome. The screen only closes after the
     * change is saved, so leaving it cannot cancel the write.
     */
    private fun applyChange(kind: ItemAction.Kind, change: suspend () -> Unit) {
        val item = uiState.value.item ?: return
        if (update.value.inProgress) return
        update.value = Update(inProgress = true)
        viewModelScope.launch {
            try {
                change()
                update.value = Update(outcome = ItemAction(itemId, item.name, kind))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                update.value = Update(failed = true)
            }
        }
    }

    private data class Update(
        val inProgress: Boolean = false,
        val outcome: ItemAction? = null,
        val failed: Boolean = false
    )

    companion object {
        fun factory(itemId: String) = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                ItemDetailViewModel(
                    itemId = itemId,
                    repository = RoomItemRepository.create(app)
                )
            }
        }
    }
}
