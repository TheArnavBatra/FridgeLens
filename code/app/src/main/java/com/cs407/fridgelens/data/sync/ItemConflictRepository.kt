package com.cs407.fridgelens.data.sync

import android.content.Context
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.cs407.fridgelens.data.local.ItemDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * The conflicts the sync has found and the user has not settled yet. Kept in memory: a conflict
 * costs nothing to find again, because the edit stays PENDING in Room and the next upload attempt
 * (when the app opens, or the phone reconnects) checks it again.
 */
class ItemConflictInbox {
    private val state = MutableStateFlow<Map<String, ItemConflictCase>>(emptyMap())

    val cases: StateFlow<Map<String, ItemConflictCase>> = state.asStateFlow()

    /** Adds [case], or replaces the earlier one for the same item. */
    fun put(case: ItemConflictCase) = state.update { it + (case.local.id to case) }

    /** Drops the conflict for [itemId], whichever version of it is there. */
    fun remove(itemId: String) = state.update { it - itemId }

    /** Drops [case], unless the sync has found a newer conflict for the same item since. */
    fun removeIfSame(case: ItemConflictCase) = state.update {
        if (it[case.local.id] == case) it - case.local.id else it
    }

    /** Forgets everything, for sign-out or leaving the household. */
    fun clear() = state.update { emptyMap() }

    companion object {
        /** The one inbox of the app: the sync fills it and the conflict dialog reads it. */
        val shared = ItemConflictInbox()
    }
}

/** What the conflict dialog reads and does (AC-43). */
interface ItemConflictRepository {
    /** Conflicts waiting for a choice, oldest first. */
    fun observeConflicts(): Flow<List<ItemConflictCase>>

    /** Keep mine: the local edit replaces the roommate's version when it uploads. */
    suspend fun keepMine(case: ItemConflictCase)

    /** Keep theirs: the roommate's version replaces the local edit. */
    suspend fun keepTheirs(case: ItemConflictCase)
}

/** [ItemConflictRepository] backed by Room and the sync's [ItemConflictInbox]. */
class RoomItemConflictRepository(
    private val dao: ItemDao,
    private val inbox: ItemConflictInbox,
) : ItemConflictRepository {

    override fun observeConflicts(): Flow<List<ItemConflictCase>> =
        inbox.cases.map { cases -> cases.values.sortedBy { it.local.updatedAt } }

    override suspend fun keepMine(case: ItemConflictCase) {
        // The edit is still PENDING; starting it from their version lets it upload over theirs.
        // That write also wakes the sync, which then drops the conflict.
        dao.rebase(case.local.id, case.remote.baseVersion)
        inbox.removeIfSame(case)
    }

    override suspend fun keepTheirs(case: ItemConflictCase) {
        val local = dao.getById(case.local.id)
        dao.upsert(case.remote.copy(photoPath = local?.photoPath))
        inbox.removeIfSame(case)
    }

    companion object {
        fun create(context: Context): RoomItemConflictRepository =
            RoomItemConflictRepository(FridgeLensDatabase.get(context).itemDao(), ItemConflictInbox.shared)
    }
}
