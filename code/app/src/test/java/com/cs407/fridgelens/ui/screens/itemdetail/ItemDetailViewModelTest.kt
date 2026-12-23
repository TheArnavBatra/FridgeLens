package com.cs407.fridgelens.ui.screens.itemdetail

import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.inventory.ItemRepository
import com.cs407.fridgelens.data.model.FridgeItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModelTest {

    private val repository = FakeRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(id: String = "a") = ItemDetailViewModel(id, repository).also {
        // The state is only live while something collects it.
        it.uiState.launchIn(CoroutineScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun activeItem_isShown() {
        repository.items.value = listOf(item("a"), item("b"))

        val state = viewModel("a").uiState.value

        assertEquals("Item a", state.item?.name)
        assertFalse(state.isGone)
    }

    @Test
    fun missingItem_isGone() {
        repository.items.value = listOf(item("b"))

        assertTrue(viewModel("a").uiState.value.isGone)
    }

    @Test
    fun itemRemovedElsewhere_becomesGone() {
        repository.items.value = listOf(item("a"))
        val viewModel = viewModel("a")
        assertFalse(viewModel.uiState.value.isGone)

        repository.items.value = emptyList()

        assertTrue(viewModel.uiState.value.isGone)
    }

    @Test
    fun markUsed_savesTheChangeAndReportsIt() {
        repository.items.value = listOf(item("a"))
        val viewModel = viewModel("a")

        viewModel.markUsed()

        assertEquals(listOf("a"), repository.used)
        assertEquals(ItemAction("a", "Item a", ItemAction.Kind.Used), viewModel.uiState.value.outcome)
    }

    @Test
    fun markDiscarded_savesTheChangeAndReportsIt() {
        repository.items.value = listOf(item("a"))
        val viewModel = viewModel("a")

        viewModel.markDiscarded()

        assertEquals(listOf("a"), repository.discarded)
        assertEquals(ItemAction("a", "Item a", ItemAction.Kind.Discarded), viewModel.uiState.value.outcome)
    }

    @Test
    fun ownChange_doesNotLookLikeARoommateRemovingTheItem() {
        repository.items.value = listOf(item("a"))
        val viewModel = viewModel("a")

        viewModel.markUsed()

        assertFalse(viewModel.uiState.value.isGone)
    }

    @Test
    fun failedChange_leavesTheScreenOpenAndTheButtonsUsable() {
        repository.items.value = listOf(item("a"))
        repository.failNext = true
        val viewModel = viewModel("a")

        viewModel.markUsed()

        val state = viewModel.uiState.value
        assertEquals(null, state.outcome)
        assertFalse(state.isUpdating)
        assertEquals("Item a", state.item?.name)
    }

    @Test
    fun useOne_withSeveralLeftLowersTheQuantityAndStaysOpen() {
        repository.items.value = listOf(item("a", quantity = 3))
        val viewModel = viewModel("a")

        viewModel.useOne()

        val state = viewModel.uiState.value
        assertEquals(2, state.item?.quantity)
        assertEquals(null, state.outcome)
        assertFalse(state.isGone)
    }

    @Test
    fun useOne_onTheLastUnitMarksTheItemUsed() {
        repository.items.value = listOf(item("a", quantity = 1))
        val viewModel = viewModel("a")

        viewModel.useOne()

        assertEquals(listOf("a"), repository.used)
        assertEquals(ItemAction("a", "Item a", ItemAction.Kind.Used), viewModel.uiState.value.outcome)
    }

    @Test
    fun useOne_whenTheWriteFailsKeepsTheQuantity() {
        repository.items.value = listOf(item("a", quantity = 3))
        repository.failUseOne = true
        val viewModel = viewModel("a")

        viewModel.useOne()

        assertEquals(3, viewModel.uiState.value.item?.quantity)
        assertTrue(viewModel.uiState.value.updateFailed)
    }

    @Test
    fun markUsed_whenTheWriteFails_saysSoAndStaysOpen() {
        repository.items.value = listOf(item("a"))
        repository.failNext = true
        val viewModel = viewModel("a")

        viewModel.markUsed()

        val state = viewModel.uiState.value
        assertTrue(state.updateFailed)
        assertFalse(state.isUpdating)
        assertEquals(null, state.outcome)
        assertEquals("Item a", state.item?.name)
    }

    @Test
    fun markUsed_afterAFailure_clearsTheMessage() {
        repository.items.value = listOf(item("a"))
        repository.failNext = true
        val viewModel = viewModel("a")
        viewModel.markUsed()

        repository.failNext = false
        viewModel.markUsed()

        assertFalse(viewModel.uiState.value.updateFailed)
        assertEquals(listOf("a"), repository.used)
    }

    private fun item(id: String, quantity: Int = 1) =
        FridgeItem(id, "Item $id", LocalDate.of(2026, 11, 20), "Arnav", "Door", quantity = quantity)

    private class FakeRepository : ItemRepository {
        val items = MutableStateFlow<List<FridgeItem>>(emptyList())
        val used = mutableListOf<String>()
        val discarded = mutableListOf<String>()
        var failNext = false
        var failUseOne = false

        override fun observeActive(): Flow<List<FridgeItem>> = items
        override fun observeActiveItem(id: String): Flow<FridgeItem?> =
            items.map { list -> list.find { it.id == id } }

        override suspend fun add(item: FridgeItem) {}
        override suspend fun restore(id: String) {}

        override suspend fun update(id: String, name: String, expiresOn: LocalDate, dateKind: DateKind, location: String, quantity: Int) {}
        override suspend fun useOne(id: String) {
            if (failUseOne) error("write failed")
            items.value = items.value.map { if (it.id == id && it.quantity > 1) it.copy(quantity = it.quantity - 1) else it }
        }

        override suspend fun markUsed(id: String) {
            if (failNext) error("write failed")
            used += id
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun markDiscarded(id: String) {
            discarded += id
            items.value = items.value.filterNot { it.id == id }
        }
    }
}
