package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.inventory.FakeItemDao
import com.cs407.fridgelens.data.local.ItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemConflictRepositoryTest {

    private val dao = FakeItemDao()
    private val inbox = ItemConflictInbox()
    private val repository = RoomItemConflictRepository(dao, inbox)

    private fun row(id: String, name: String, updatedAt: Long, version: String?, state: String) = ItemEntity(
        id = id,
        name = name,
        expiresOn = 20_400L,
        addedByName = "Arnav",
        location = "Door",
        createdAt = 1L,
        updatedAt = updatedAt,
        syncState = state,
        baseVersion = version,
        photoPath = if (state == ItemEntity.SYNC_PENDING) "/mine.jpg" else null,
    )

    private val mine = row("milk", "Oat milk", 2_000L, "v1", ItemEntity.SYNC_PENDING)
    private val theirs = row("milk", "Soy milk", 3_000L, "v2", ItemEntity.SYNC_SYNCED)
    private val case = ItemConflictCase(mine, theirs)

    @Test
    fun keepMine_startsTheEditFromTheirVersionAndClosesTheConflict() = runBlocking {
        dao.rows.value = listOf(mine)
        inbox.put(case)

        repository.keepMine(case)

        assertEquals(listOf("milk" to "v2"), dao.rebases)
        assertTrue(dao.upserted.isEmpty())
        assertEquals(emptyList<ItemConflictCase>(), repository.observeConflicts().first())
    }

    @Test
    fun keepTheirs_replacesTheEditWithTheirVersionAndKeepsThePhoto() = runBlocking {
        dao.rows.value = listOf(mine)
        inbox.put(case)

        repository.keepTheirs(case)

        assertEquals(listOf(theirs.copy(photoPath = "/mine.jpg")), dao.upserted)
        assertTrue(dao.rebases.isEmpty())
        assertEquals(emptyList<ItemConflictCase>(), repository.observeConflicts().first())
    }

    @Test
    fun aChoiceDoesNotCloseANewerConflictForTheSameItem() = runBlocking {
        dao.rows.value = listOf(mine)
        inbox.put(case)
        val newer = ItemConflictCase(mine, theirs.copy(name = "Cream", baseVersion = "v3"))
        inbox.put(newer)

        repository.keepMine(case)

        assertEquals(listOf(newer), repository.observeConflicts().first())
    }

    @Test
    fun conflictsAreListedOldestEditFirst() = runBlocking {
        val eggsMine = row("eggs", "Eggs", 1_000L, "e1", ItemEntity.SYNC_PENDING)
        val eggsCase = ItemConflictCase(eggsMine, row("eggs", "Large eggs", 3_000L, "e2", ItemEntity.SYNC_SYNCED))
        inbox.put(case)
        inbox.put(eggsCase)

        assertEquals(listOf(eggsCase, case), repository.observeConflicts().first())
    }

    @Test
    fun clearingTheInboxForgetsEveryConflict() = runBlocking {
        inbox.put(case)

        inbox.clear()

        assertEquals(emptyList<ItemConflictCase>(), repository.observeConflicts().first())
    }
}
