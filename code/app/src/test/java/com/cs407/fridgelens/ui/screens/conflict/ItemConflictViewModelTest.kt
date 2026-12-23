package com.cs407.fridgelens.ui.screens.conflict

import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.sync.ItemConflictCase
import com.cs407.fridgelens.data.sync.ItemConflictRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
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

@OptIn(ExperimentalCoroutinesApi::class)
class ItemConflictViewModelTest {

    private val conflicts = MutableStateFlow<List<ItemConflictCase>>(emptyList())
    private val calls = mutableListOf<String>()
    private var failure: Exception? = null

    private val repository = object : ItemConflictRepository {
        override fun observeConflicts(): Flow<List<ItemConflictCase>> = conflicts

        override suspend fun keepMine(case: ItemConflictCase) = settle("mine", case)

        override suspend fun keepTheirs(case: ItemConflictCase) = settle("theirs", case)

        private fun settle(choice: String, case: ItemConflictCase) {
            failure?.let { throw it }
            calls += "$choice ${case.local.id}"
            conflicts.value = conflicts.value - case
        }
    }

    private fun row(id: String, name: String, state: String = ItemEntity.SYNC_PENDING) = ItemEntity(
        id = id,
        name = name,
        expiresOn = 20_400L,
        addedByName = "Arnav",
        location = "Door",
        createdAt = 1L,
        updatedAt = 2L,
        syncState = state,
    )

    private val milk = ItemConflictCase(row("milk", "Oat milk"), row("milk", "Soy milk", ItemEntity.SYNC_SYNCED))
    private val eggs = ItemConflictCase(row("eggs", "Eggs"), row("eggs", "Large eggs", ItemEntity.SYNC_SYNCED))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = ItemConflictViewModel(repository).also {
        it.uiState.launchIn(CoroutineScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun asksNothingWhileThereIsNoConflict() {
        assertNull(viewModel().uiState.value)
    }

    @Test
    fun asksAboutTheFirstConflict() {
        conflicts.value = listOf(milk, eggs)

        assertEquals(milk, viewModel().uiState.value?.case)
    }

    @Test
    fun keepMineSettlesTheConflictAndMovesToTheNext() {
        conflicts.value = listOf(milk, eggs)
        val viewModel = viewModel()

        viewModel.keepMine()

        assertEquals(listOf("mine milk"), calls)
        assertEquals(eggs, viewModel.uiState.value?.case)
        assertFalse(viewModel.uiState.value!!.isWorking)
    }

    @Test
    fun keepTheirsSettlesTheConflict() {
        conflicts.value = listOf(milk)
        val viewModel = viewModel()

        viewModel.keepTheirs()

        assertEquals(listOf("theirs milk"), calls)
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun decideLaterHidesTheConflictWithoutChoosing() {
        conflicts.value = listOf(milk, eggs)
        val viewModel = viewModel()

        viewModel.decideLater()

        assertTrue(calls.isEmpty())
        assertEquals(eggs, viewModel.uiState.value?.case)
        assertEquals(listOf(milk, eggs), conflicts.value)
    }

    @Test
    fun aPutOffConflictAsksAgainWhenARoommateSavesAgain() {
        conflicts.value = listOf(milk)
        val viewModel = viewModel()
        viewModel.decideLater()
        assertNull(viewModel.uiState.value)

        val changed = ItemConflictCase(milk.local, milk.remote.copy(name = "Cream"))
        conflicts.value = listOf(changed)

        assertEquals(changed, viewModel.uiState.value?.case)
    }

    @Test
    fun aFailedChoiceKeepsTheDialogAndSaysSo() {
        conflicts.value = listOf(milk)
        val viewModel = viewModel()
        failure = IllegalStateException("disk full")

        viewModel.keepMine()

        val state = viewModel.uiState.value!!
        assertEquals(milk, state.case)
        assertTrue(state.failed)
        assertFalse(state.isWorking)

        failure = null
        viewModel.keepMine()
        assertNull(viewModel.uiState.value)
    }
}
