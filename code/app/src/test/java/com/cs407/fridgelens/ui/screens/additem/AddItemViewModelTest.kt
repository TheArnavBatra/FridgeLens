package com.cs407.fridgelens.ui.screens.additem

import com.cs407.fridgelens.data.inventory.ItemRepository
import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.data.scan.RecognizedLine
import com.cs407.fridgelens.data.scan.RecognizedText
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AddItemViewModelTest {

    private val repository = FakeRepository()
    private val date = LocalDate.of(2026, 11, 20)
    private val other = LocalDate.of(2026, 11, 25)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AddItemViewModel(
        repository,
        currentUser = { Adder("u1", "Arnav") },
        newId = { "new-id" }
    )

    private fun scan(vararg lines: String) = RecognizedText(lines.map { RecognizedLine(it) })

    private fun candidate(on: LocalDate, kind: DateKind = DateKind.BEST_BY, raw: String = "raw") =
        DateCandidate(on, kind, raw)

    @Test
    fun startFromScan_withOneDateFillsTheNameAndTheDate() {
        val viewModel = viewModel()

        viewModel.startFromScan(scan("Whole Milk", "BEST BY"), listOf(candidate(date, DateKind.USE_BY, "BEST BY")))

        val state = viewModel.uiState.value
        assertEquals("Whole Milk", state.name)
        assertEquals(date, state.expiresOn)
        assertEquals(DateKind.USE_BY, state.dateKind)
    }

    @Test
    fun startFromScan_withSeveralDatesLeavesTheDateForTheUserToPick() {
        val viewModel = viewModel()

        viewModel.startFromScan(scan("Whole Milk"), listOf(candidate(date), candidate(other)))

        val state = viewModel.uiState.value
        assertNull(state.expiresOn)
        assertEquals(2, state.dateCandidates.size)
    }

    @Test
    fun selectCandidate_setsTheDateAndItsKind() {
        val viewModel = viewModel()
        viewModel.startFromScan(scan("Milk"), listOf(candidate(date), candidate(other, DateKind.SELL_BY)))

        viewModel.selectCandidate(candidate(other, DateKind.SELL_BY))

        assertEquals(other, viewModel.uiState.value.expiresOn)
        assertEquals(DateKind.SELL_BY, viewModel.uiState.value.dateKind)
    }

    @Test
    fun clearDate_removesTheChosenDate() {
        val viewModel = viewModel()
        viewModel.startFromScan(scan("Milk"), listOf(candidate(date)))

        viewModel.clearDate()

        assertNull(viewModel.uiState.value.expiresOn)
    }

    @Test
    fun startManual_clearsEverything() {
        val viewModel = viewModel()
        viewModel.startFromScan(scan("Milk"), listOf(candidate(date)))

        viewModel.startManual()

        assertEquals(AddItemUiState(), viewModel.uiState.value)
    }

    @Test
    fun save_withAllFieldsAddsTheItemToTheRepository() {
        val viewModel = viewModel()
        viewModel.onNameChange("  Greek yogurt ")
        viewModel.onDateChange(date)
        viewModel.onDateKindChange(DateKind.BEST_BY)
        viewModel.onLocationChange(" Top shelf ")
        viewModel.onQuantityChange(3)
        viewModel.onSharedChange(false)

        viewModel.save()

        assertEquals(
            FridgeItem(
                id = "new-id",
                name = "Greek yogurt",
                expiresOn = date,
                addedBy = "Arnav",
                location = "Top shelf",
                quantity = 3,
                shared = false,
                addedByUid = "u1",
                dateKind = DateKind.BEST_BY
            ),
            repository.added.single()
        )
        assertTrue(viewModel.uiState.value.saved)
    }

    @Test
    fun save_withoutANameFlagsItAndSavesNothing() {
        val viewModel = viewModel()
        viewModel.onNameChange("   ")
        viewModel.onDateChange(date)

        viewModel.save()

        assertTrue(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.dateError)
        assertTrue(repository.added.isEmpty())
        assertFalse(viewModel.uiState.value.saved)
    }

    @Test
    fun save_withoutADateFlagsItAndSavesNothing() {
        val viewModel = viewModel()
        viewModel.onNameChange("Milk")

        viewModel.save()

        assertTrue(viewModel.uiState.value.dateError)
        assertFalse(viewModel.uiState.value.nameError)
        assertTrue(repository.added.isEmpty())
    }

    @Test
    fun editingAFieldClearsItsError() {
        val viewModel = viewModel()
        viewModel.save()

        viewModel.onNameChange("Milk")
        viewModel.onDateChange(date)

        assertFalse(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.dateError)
    }

    @Test
    fun quantity_staysBetweenOneAndNinetyNine() {
        val viewModel = viewModel()

        viewModel.onQuantityChange(0)
        assertEquals(1, viewModel.uiState.value.quantity)

        viewModel.onQuantityChange(500)
        assertEquals(99, viewModel.uiState.value.quantity)
    }

    @Test
    fun onSavedHandled_resetsTheDraft() {
        val viewModel = viewModel()
        viewModel.onNameChange("Milk")
        viewModel.onDateChange(date)
        viewModel.save()

        viewModel.onSavedHandled()

        assertEquals(AddItemUiState(), viewModel.uiState.value)
    }

    private data class Edit(
        val id: String,
        val name: String,
        val expiresOn: LocalDate,
        val dateKind: DateKind,
        val location: String,
        val quantity: Int
    )

    private fun existing() = FridgeItem(
        id = "item-1",
        name = "Greek yogurt",
        expiresOn = date,
        addedBy = "Hriday",
        location = "Top shelf",
        quantity = 4,
        shared = false,
        addedByUid = "u2",
        dateKind = DateKind.USE_BY
    )

    @Test
    fun startEdit_fillsTheFormWithTheItem() {
        val viewModel = viewModel()

        viewModel.startEdit(existing())

        val state = viewModel.uiState.value
        assertEquals("Greek yogurt", state.name)
        assertEquals(date, state.expiresOn)
        assertEquals(DateKind.USE_BY, state.dateKind)
        assertEquals("Top shelf", state.location)
        assertEquals(4, state.quantity)
        assertTrue(state.isEditing)
    }

    @Test
    fun saveWhileEditing_updatesTheItemInsteadOfAddingANewOne() {
        val viewModel = viewModel()
        viewModel.startEdit(existing())

        viewModel.onNameChange("  Skyr ")
        viewModel.onDateChange(other)
        viewModel.onLocationChange("Door")
        viewModel.onQuantityChange(2)
        viewModel.save()

        assertTrue(repository.added.isEmpty())
        assertEquals(
            listOf(Edit("item-1", "Skyr", other, DateKind.USE_BY, "Door", 2)),
            repository.edits
        )
        assertTrue(viewModel.uiState.value.saved)
    }

    @Test
    fun saveWhileEditing_stillNeedsAName() {
        val viewModel = viewModel()
        viewModel.startEdit(existing())

        viewModel.onNameChange("   ")
        viewModel.save()

        assertTrue(repository.edits.isEmpty())
        assertTrue(viewModel.uiState.value.nameError)
    }

    @Test
    fun startingANewItemAfterAnEdit_isNotAnEdit() {
        val viewModel = viewModel()
        viewModel.startEdit(existing())

        viewModel.startManual()

        assertFalse(viewModel.uiState.value.isEditing)
    }

    @Test
    fun save_whenTheWriteFails_saysSoAndKeepsTheForm() {
        repository.failWrites = true
        val viewModel = viewModel()
        viewModel.startManual()
        viewModel.onNameChange("Milk")
        viewModel.onDateChange(date)

        viewModel.save()

        val state = viewModel.uiState.value
        assertTrue(state.saveFailed)
        assertFalse(state.saved)
        assertFalse(state.isSaving)
        assertEquals("Milk", state.name)
        assertEquals(date, state.expiresOn)
    }

    @Test
    fun save_afterAFailure_savesAndClearsTheMessage() {
        repository.failWrites = true
        val viewModel = viewModel()
        viewModel.startManual()
        viewModel.onNameChange("Milk")
        viewModel.onDateChange(date)
        viewModel.save()

        repository.failWrites = false
        viewModel.save()

        assertFalse(viewModel.uiState.value.saveFailed)
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(1, repository.added.size)
    }

    @Test
    fun saveWhileEditing_whenTheWriteFails_saysSo() {
        repository.failWrites = true
        val viewModel = viewModel()
        viewModel.startEdit(FridgeItem("a", "Milk", date, "Arnav", "Door"))

        viewModel.save()

        assertTrue(viewModel.uiState.value.saveFailed)
        assertFalse(viewModel.uiState.value.saved)
    }

    private class FakeRepository : ItemRepository {
        val added = mutableListOf<FridgeItem>()
        val edits = mutableListOf<Edit>()
        override fun observeActive(): Flow<List<FridgeItem>> = flowOf(emptyList())
        override fun observeActiveItem(id: String): Flow<FridgeItem?> = flowOf(null)
        var failWrites = false
        override suspend fun add(item: FridgeItem) {
            if (failWrites) error("write failed")
            added += item
        }
        override suspend fun markUsed(id: String) {}
        override suspend fun markDiscarded(id: String) {}
        override suspend fun restore(id: String) {}
        override suspend fun useOne(id: String) {}
        override suspend fun update(
            id: String,
            name: String,
            expiresOn: LocalDate,
            dateKind: DateKind,
            location: String,
            quantity: Int
        ) {
            if (failWrites) error("write failed")
            edits += Edit(id, name, expiresOn, dateKind, location, quantity)
        }
    }
}
