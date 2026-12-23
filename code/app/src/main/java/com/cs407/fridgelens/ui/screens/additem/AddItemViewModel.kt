package com.cs407.fridgelens.ui.screens.additem

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.inventory.ItemRepository
import com.cs407.fridgelens.data.inventory.RoomItemRepository
import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.data.scan.ItemNameGuess
import com.cs407.fridgelens.data.scan.RecognizedText
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

/** Who is adding the item. [uid] is null when nobody is signed in. */
data class Adder(val uid: String?, val name: String)

/** State shared by the Confirm, Which date? and Manual entry screens while an item is being added. */
data class AddItemUiState(
    val name: String = "",
    /** Dates found on the label, offered on the Which date? screen. */
    val dateCandidates: List<DateCandidate> = emptyList(),
    val expiresOn: LocalDate? = null,
    val dateKind: DateKind = DateKind.UNKNOWN,
    val location: String = "",
    val quantity: Int = 1,
    val shared: Boolean = true,
    val nameError: Boolean = false,
    val dateError: Boolean = false,
    val isSaving: Boolean = false,
    /** The last save did not reach Room. The form stays as it was so Save can be tapped again (AC-44). */
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
    /** Set while an existing item is being edited; null when a new one is being added. */
    val editingId: String? = null
) {
    val isEditing: Boolean get() = editingId != null
}

/**
 * The item being added, shared by the Which date?, Confirm item and Manual entry
 * screens so a choice on one carries to the next. Starts from a scan or from nothing.
 * The same state also holds an existing item while the Edit item screen changes it.
 */
class AddItemViewModel(
    private val repository: ItemRepository,
    private val currentUser: () -> Adder,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddItemUiState())
    val uiState: StateFlow<AddItemUiState> = _uiState.asStateFlow()

    /** Starts from a scan: a guessed name, and the date too when the label had exactly one. */
    fun startFromScan(recognized: RecognizedText, dates: List<DateCandidate>) {
        val only = dates.singleOrNull()
        _uiState.value = AddItemUiState(
            name = ItemNameGuess.from(recognized, dates),
            dateCandidates = dates,
            expiresOn = only?.date,
            dateKind = only?.kind ?: DateKind.UNKNOWN
        )
    }

    /** Starts from an item that is already in the fridge, for the Edit item screen. */
    fun startEdit(item: FridgeItem) {
        _uiState.value = AddItemUiState(
            name = item.name,
            expiresOn = item.expiresOn,
            dateKind = item.dateKind,
            location = item.location,
            quantity = item.quantity,
            shared = item.shared,
            editingId = item.id
        )
    }

    /** Starts with every field empty. */
    fun startManual() {
        _uiState.value = AddItemUiState()
    }

    /** The user picked one of the scanned dates. */
    fun selectCandidate(candidate: DateCandidate) {
        _uiState.update {
            it.copy(expiresOn = candidate.date, dateKind = candidate.kind, dateError = false)
        }
    }

    /** The user said none of the scanned dates is right. */
    fun clearDate() {
        _uiState.update { it.copy(expiresOn = null, dateKind = DateKind.UNKNOWN) }
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name, nameError = false) }
    }

    fun onDateChange(date: LocalDate) {
        _uiState.update { it.copy(expiresOn = date, dateError = false) }
    }

    fun onDateKindChange(kind: DateKind) {
        _uiState.update { it.copy(dateKind = kind) }
    }

    fun onLocationChange(location: String) {
        _uiState.update { it.copy(location = location) }
    }

    fun onQuantityChange(quantity: Int) {
        _uiState.update { it.copy(quantity = quantity.coerceIn(MIN_QUANTITY, MAX_QUANTITY)) }
    }

    fun onSharedChange(shared: Boolean) {
        _uiState.update { it.copy(shared = shared) }
    }

    /**
     * Saves to Room when the name and date are filled in; otherwise flags what is missing.
     * Adds a new item, or updates the one being edited.
     */
    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val name = state.name.trim()
        val date = state.expiresOn
        if (name.isEmpty() || date == null) {
            _uiState.update { it.copy(nameError = name.isEmpty(), dateError = date == null) }
            return
        }
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }

        viewModelScope.launch {
            try {
                val editingId = state.editingId
                if (editingId != null) {
                    repository.update(editingId, name, date, state.dateKind, state.location.trim(), state.quantity)
                } else {
                    val adder = currentUser()
                    repository.add(
                        FridgeItem(
                            id = newId(),
                            name = name,
                            expiresOn = date,
                            addedBy = adder.name,
                            location = state.location.trim(),
                            quantity = state.quantity,
                            shared = state.shared,
                            addedByUid = adder.uid,
                            dateKind = state.dateKind
                        )
                    )
                }
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    /** Clears everything once the screens have moved on after a save. */
    fun onSavedHandled() {
        _uiState.value = AddItemUiState()
    }

    companion object {
        const val MIN_QUANTITY = 1
        const val MAX_QUANTITY = 99

        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                AddItemViewModel(
                    repository = RoomItemRepository.create(app),
                    currentUser = {
                        val user = FirebaseAuth.getInstance().currentUser
                        Adder(
                            uid = user?.uid,
                            name = user?.displayName?.takeIf { it.isNotBlank() }
                                ?: user?.email?.substringBefore('@')
                                ?: ""
                        )
                    }
                )
            }
        }
    }
}
