package com.cs407.fridgelens.ui.screens.fridge

import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.inventory.ItemRepository
import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.data.model.Urgency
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
class FridgeViewModelTest {

    private val today = LocalDate.now()
    private val repository = FakeRepository()
    private var uid: String? = "me"

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = FridgeViewModel(repository, currentUid = { uid }).also {
        // The state is only live while something collects it.
        it.uiState.launchIn(kotlinx.coroutines.CoroutineScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun emptyInventory_isEmpty() {
        assertTrue(viewModel().uiState.value.isEmpty)
    }

    @Test
    fun items_areGroupedByUrgencyInDisplayOrder() {
        repository.items.value = listOf(
            item("1", daysFromToday = 20),
            item("2", daysFromToday = -1),
            item("3", daysFromToday = 1)
        )

        val sections = viewModel().uiState.value.sections

        assertEquals(listOf(Urgency.Expired, Urgency.UseSoon, Urgency.Later), sections.keys.toList())
        assertEquals(1, viewModel().uiState.value.expiringSoonCount)
    }

    @Test
    fun mineFilter_showsOnlyItemsAddedByTheSignedInUser() {
        repository.items.value = listOf(
            item("1", uid = "me"),
            item("2", uid = "someone-else"),
            item("3", uid = null)
        )
        val viewModel = viewModel()

        viewModel.setFilter(FridgeFilter.Mine)

        assertEquals(listOf("1"), viewModel.uiState.value.sections.values.flatten().map { it.id })
    }

    @Test
    fun mineFilter_isEmptyWhenSignedOut() {
        uid = null
        repository.items.value = listOf(item("1", uid = "me"))
        val viewModel = viewModel()

        viewModel.setFilter(FridgeFilter.Mine)

        assertTrue(viewModel.uiState.value.isEmpty)
    }

    @Test
    fun sharedFilter_hidesPrivateItems() {
        repository.items.value = listOf(item("1", shared = true), item("2", shared = false))
        val viewModel = viewModel()

        viewModel.setFilter(FridgeFilter.Shared)

        assertEquals(listOf("1"), viewModel.uiState.value.sections.values.flatten().map { it.id })
    }

    @Test
    fun newItemsInTheRepositoryAppearWithoutRestarting() {
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.isEmpty)

        repository.items.value = listOf(item("1"))

        assertEquals(1, viewModel.uiState.value.sections.values.flatten().size)
    }

    @Test
    fun beforeRoomAnswers_isLoading_notEmpty() {
        val unanswered = FridgeViewModel(repository, currentUid = { uid })

        assertTrue(unanswered.uiState.value.isLoading)
        assertFalse(viewModel().uiState.value.isLoading)
    }

    @Test
    fun emptyInventory_isNotAFilterMiss() {
        val viewModel = viewModel()

        viewModel.setFilter(FridgeFilter.Mine)

        assertTrue(viewModel.uiState.value.isEmpty)
        assertFalse(viewModel.uiState.value.noMatches)
    }

    @Test
    fun mineFilter_withOnlyRoommatesItems_isAFilterMiss_andAllShowsThemAgain() {
        repository.items.value = listOf(item("1", uid = "someone-else"))
        val viewModel = viewModel()
        assertFalse(viewModel.uiState.value.noMatches)

        viewModel.setFilter(FridgeFilter.Mine)
        assertTrue(viewModel.uiState.value.noMatches)

        viewModel.setFilter(FridgeFilter.All)
        assertFalse(viewModel.uiState.value.noMatches)
        assertEquals(1, viewModel.uiState.value.sections.values.flatten().size)
    }

    @Test
    fun sharedFilter_withOnlyPrivateItems_isAFilterMiss() {
        repository.items.value = listOf(item("1", shared = false))
        val viewModel = viewModel()

        viewModel.setFilter(FridgeFilter.Shared)

        assertTrue(viewModel.uiState.value.noMatches)
    }

    @Test
    fun restore_whenTheWriteFails_reportsItOnce() {
        repository.failRestore = true
        val viewModel = viewModel()

        viewModel.restore("1")
        assertTrue(viewModel.uiState.value.restoreFailed)

        viewModel.onRestoreErrorShown()
        assertFalse(viewModel.uiState.value.restoreFailed)
    }

    @Test
    fun restore_putsTheItemBackThroughTheRepository() {
        viewModel().restore("1")

        assertEquals(listOf("1"), repository.restored)
    }

    private fun item(
        id: String,
        daysFromToday: Long = 5,
        uid: String? = "me",
        shared: Boolean = true
    ) = FridgeItem(id, "Item $id", today.plusDays(daysFromToday), "Someone", "Shelf", shared = shared, addedByUid = uid)

    private class FakeRepository : ItemRepository {
        val items = MutableStateFlow<List<FridgeItem>>(emptyList())
        val restored = mutableListOf<String>()
        override fun observeActive(): Flow<List<FridgeItem>> = items
        override fun observeActiveItem(id: String): Flow<FridgeItem?> = items.map { list -> list.find { it.id == id } }
        override suspend fun add(item: FridgeItem) {}
        override suspend fun markUsed(id: String) {}
        override suspend fun markDiscarded(id: String) {}
        var failRestore = false
        override suspend fun restore(id: String) {
            if (failRestore) error("write failed")
            restored += id
        }
        override suspend fun update(id: String, name: String, expiresOn: LocalDate, dateKind: DateKind, location: String, quantity: Int) {}
        override suspend fun useOne(id: String) {}
    }
}
