package com.cs407.fridgelens.data.inventory

import android.content.Context
import com.cs407.fridgelens.data.activity.ActivityRecorder
import com.cs407.fridgelens.data.activity.Actor
import com.cs407.fridgelens.data.activity.signedInActor
import com.cs407.fridgelens.data.local.ActivityEntity
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.cs407.fridgelens.data.local.ItemDao
import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.model.FridgeItem
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The inventory the UI reads and writes. Room is the source of truth; sync uploads later. */
interface ItemRepository {
    /** Active items, soonest expiry first. */
    fun observeActive(): Flow<List<FridgeItem>>

    /** One active item. Emits null when it is not in the fridge any more. */
    fun observeActiveItem(id: String): Flow<FridgeItem?>

    suspend fun add(item: FridgeItem)

    suspend fun markUsed(id: String)

    suspend fun markDiscarded(id: String)

    /** Takes one unit off an item that has several. With one left, use [markUsed] instead. */
    suspend fun useOne(id: String)

    /** Puts a used or discarded item back in the fridge, for Undo. */
    suspend fun restore(id: String)

    /** Saves an edit to an item that is still in the fridge. */
    suspend fun update(
        id: String,
        name: String,
        expiresOn: LocalDate,
        dateKind: DateKind,
        location: String,
        quantity: Int
    )
}

/** [ItemRepository] backed by Room. Every write leaves the row PENDING so the sync uploads it. */
class RoomItemRepository(
    private val dao: ItemDao,
    private val activity: ActivityRecorder,
    private val now: () -> Long = System::currentTimeMillis,
    /** Who is signed in, for changes that are not an item's adder (used, discarded). */
    private val currentActor: () -> Actor? = ::signedInActor
) : ItemRepository {

    override fun observeActive(): Flow<List<FridgeItem>> =
        dao.observeActive().map { rows -> rows.map(ItemEntity::toFridgeItem) }

    override fun observeActiveItem(id: String): Flow<FridgeItem?> =
        dao.observeActiveById(id).map { row -> row?.toFridgeItem() }

    override suspend fun add(item: FridgeItem) {
        dao.upsert(item.toNewEntity(now()))
        if (item.shared) {
            val adder = item.addedByUid?.let { Actor(it, item.addedBy) } ?: currentActor()
            activity.record(ActivityEntity.ACTION_ADDED, item.id, item.name, householdId = null, actor = adder)
        }
    }

    override suspend fun markUsed(id: String) {
        val before = dao.getById(id)
        dao.updateStatus(id, ItemEntity.STATUS_USED, now())
        recordChange(ActivityEntity.ACTION_USED, before)
    }

    override suspend fun markDiscarded(id: String) {
        val before = dao.getById(id)
        dao.updateStatus(id, ItemEntity.STATUS_DISCARDED, now())
        recordChange(ActivityEntity.ACTION_DISCARDED, before)
    }

    override suspend fun useOne(id: String) {
        val before = dao.getById(id)
        dao.decrementQuantity(id, now())
        // The write does nothing unless there was more than one unit left.
        if (before != null && before.quantity > 1) recordChange(ActivityEntity.ACTION_USED, before)
    }

    override suspend fun update(
        id: String,
        name: String,
        expiresOn: LocalDate,
        dateKind: DateKind,
        location: String,
        quantity: Int
    ) {
        dao.updateDetails(id, name, expiresOn.toEpochDay(), dateKind.name, location, quantity, now())
    }

    override suspend fun restore(id: String) {
        dao.updateStatus(id, ItemEntity.STATUS_ACTIVE, now())
    }

    /**
     * Records [action] by the signed-in member on [before], the row as it was
     * just ahead of the change. Skipped for private items, which never leave
     * the phone, and for items that were not active, so a repeated tap or a
     * change that did nothing leaves no event.
     */
    private suspend fun recordChange(action: String, before: ItemEntity?) {
        if (before == null || !before.shared || before.status != ItemEntity.STATUS_ACTIVE) return
        activity.record(action, before.id, before.name, before.householdId, currentActor())
    }

    companion object {
        /** The repository for the signed-in account's database, recording activity as it goes. */
        fun create(context: Context): RoomItemRepository {
            val db = FridgeLensDatabase.get(context)
            return RoomItemRepository(db.itemDao(), ActivityRecorder(db.activityDao()))
        }
    }
}
