package com.cs407.fridgelens.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItemDaoTest {
    private lateinit var db: FridgeLensDatabase
    private lateinit var dao: ItemDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FridgeLensDatabase::class.java).build()
        dao = db.itemDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun item(id: String, name: String, expiresOn: Long) = ItemEntity(
        id = id,
        name = name,
        expiresOn = expiresOn,
        addedByName = "You",
        location = "Fridge",
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )

    @Test
    fun observeActive_emitsItemsSortedByExpiry() = runBlocking {
        dao.upsert(item("b", "Yogurt", expiresOn = 20_000))
        dao.upsert(item("a", "Milk", expiresOn = 19_990))

        val active = dao.observeActive().first()

        assertEquals(listOf("a", "b"), active.map { it.id })
    }

    @Test
    fun observeActiveById_emitsNullOnceTheItemIsUsed() = runBlocking {
        dao.upsert(item("a", "Milk", 19_990))
        assertEquals("a", dao.observeActiveById("a").first()?.id)

        dao.updateStatus("a", ItemEntity.STATUS_USED, updatedAt = 2_000L)

        assertEquals(null, dao.observeActiveById("a").first())
    }

    @Test
    fun decrementQuantity_lowersTheCountAndQueuesTheChange() = runBlocking {
        dao.upsert(item("a", "Yogurt", 19_990).copy(quantity = 3, syncState = ItemEntity.SYNC_SYNCED))

        dao.decrementQuantity("a", updatedAt = 2_000L)

        val saved = dao.getById("a")!!
        assertEquals(2, saved.quantity)
        assertEquals(1, saved.usedUnits)
        assertEquals(2_000L, saved.updatedAt)
        assertEquals(ItemEntity.SYNC_PENDING, saved.syncState)
    }

    @Test
    fun decrementQuantity_neverGoesBelowOneOrTouchesInactiveItems() = runBlocking {
        dao.upsert(item("a", "Milk", 19_990))
        dao.upsert(item("b", "Yogurt", 20_000).copy(quantity = 2, status = ItemEntity.STATUS_USED))

        dao.decrementQuantity("a", updatedAt = 2_000L)
        dao.decrementQuantity("b", updatedAt = 2_000L)

        assertEquals(1, dao.getById("a")!!.quantity)
        assertEquals(2, dao.getById("b")!!.quantity)
    }

    @Test
    fun updateDetails_changesTheEditedFieldsAndKeepsTheRest() = runBlocking {
        dao.upsert(
            item("a", "Yogurt", 19_990).copy(
                quantity = 3,
                usedUnits = 2,
                addedByUid = "u1",
                syncState = ItemEntity.SYNC_SYNCED
            )
        )

        dao.updateDetails("a", "Skyr", 20_000, ItemEntity.DATE_KIND_USE_BY, "Door", 5, updatedAt = 2_000L)

        val saved = dao.getById("a")!!
        assertEquals("Skyr", saved.name)
        assertEquals(20_000L, saved.expiresOn)
        assertEquals(ItemEntity.DATE_KIND_USE_BY, saved.dateKind)
        assertEquals("Door", saved.location)
        assertEquals(5, saved.quantity)
        assertEquals(2, saved.usedUnits)
        assertEquals("u1", saved.addedByUid)
        assertEquals(1_000L, saved.createdAt)
        assertEquals(2_000L, saved.updatedAt)
        assertEquals(ItemEntity.SYNC_PENDING, saved.syncState)
    }

    @Test
    fun updateDetails_ignoresItemsThatAreNoLongerActive() = runBlocking {
        dao.upsert(item("a", "Milk", 19_990).copy(status = ItemEntity.STATUS_USED))

        dao.updateDetails("a", "Changed", 20_000, ItemEntity.DATE_KIND_UNKNOWN, "Door", 2, updatedAt = 2_000L)

        assertEquals("Milk", dao.getById("a")!!.name)
    }

    @Test
    fun observePendingSharedCount_countsOnlySharedItemsThatHaveNotUploaded() = runBlocking {
        dao.upsertAll(
            listOf(
                item("a", "Milk", 19_990),
                item("b", "Yogurt", 20_000),
                item("c", "Leftovers", 20_010).copy(shared = false),
            )
        )
        assertEquals(2, dao.observePendingSharedCount().first())

        dao.markSynced(listOf("a"))

        assertEquals(1, dao.observePendingSharedCount().first())
    }

    @Test
    fun deleteSharedOfOtherHouseholds_keepsTheNewHouseholdsItemsPrivateItemsAndUnassignedOnes() = runBlocking {
        dao.upsertAll(
            listOf(
                item("old", "Old milk", 19_990).copy(householdId = "h1"),
                item("same", "Eggs", 19_991).copy(householdId = "h2"),
                item("private", "Leftovers", 19_992).copy(householdId = "h1", shared = false),
                item("none", "Bread", 19_993),
            )
        )

        dao.deleteSharedOfOtherHouseholds("h2")

        assertEquals(setOf("same", "private", "none"), dao.observeAll().first().map { it.id }.toSet())
    }

    @Test
    fun deleteOfOtherHouseholds_removesTheOldHouseholdsActivity() = runBlocking {
        val activity = db.activityDao()
        fun event(id: String, household: String?) = ActivityEntity(
            id = id,
            householdId = household,
            actorUid = "u1",
            actorName = "You",
            action = ActivityEntity.ACTION_ADDED,
            itemId = "i-$id",
            itemName = "Milk",
            createdAt = 1_000L,
        )
        activity.upsert(event("old", "h1"))
        activity.upsert(event("same", "h2"))
        activity.upsert(event("none", null))

        activity.deleteOfOtherHouseholds("h2")

        assertEquals(setOf("same", "none"), activity.observeRecent(10).first().map { it.id }.toSet())
    }

    @Test
    fun clearAfterLeaving_removesSharedItemsActivityAndTheHousehold_keepsPrivateAndUnassigned() = runBlocking {
        val households = db.householdDao()
        val activity = db.activityDao()
        households.cacheHousehold(
            HouseholdEntity("h1", "Flat 3", "ABC234", "u1"),
            listOf(MemberEntity("u1", "h1", "Tejal")),
        )
        dao.upsertAll(
            listOf(
                item("shared", "Milk", 19_990).copy(householdId = "h1"),
                item("private", "Leftovers", 19_992).copy(householdId = "h1", shared = false),
                item("none", "Bread", 19_993),
            )
        )
        fun event(id: String, household: String?) = ActivityEntity(
            id = id,
            householdId = household,
            actorUid = "u1",
            actorName = "You",
            action = ActivityEntity.ACTION_ADDED,
            itemId = "i-$id",
            itemName = "Milk",
            createdAt = 1_000L,
        )
        activity.upsert(event("theirs", "h1"))
        activity.upsert(event("unassigned", null))

        households.clearAfterLeaving()

        assertEquals(setOf("private", "none"), dao.observeAll().first().map { it.id }.toSet())
        assertEquals(listOf("unassigned"), activity.observeRecent(10).first().map { it.id })
        assertEquals(null, households.observeHousehold().first())
        assertTrue(households.observeMembers("h1").first().isEmpty())
    }

    @Test
    fun updateStatus_usedItemLeavesActiveList() = runBlocking {
        dao.upsertAll(listOf(item("a", "Milk", 19_990), item("b", "Yogurt", 20_000)))

        dao.updateStatus("a", ItemEntity.STATUS_USED, updatedAt = 2_000L)

        assertEquals(listOf("b"), dao.observeActive().first().map { it.id })
        assertEquals(2, dao.observeAll().first().size)
        assertEquals(ItemEntity.STATUS_USED, dao.getById("a")?.status)
    }

    @Test
    fun pendingSync_returnsOnlyUnsyncedItemsUntilMarkedSynced() = runBlocking {
        dao.upsertAll(listOf(item("a", "Milk", 19_990), item("b", "Yogurt", 20_000)))

        dao.markSynced(listOf("a"))

        assertEquals(listOf("b"), dao.pendingSync().map { it.id })
        assertTrue(dao.getById("a")?.syncState == ItemEntity.SYNC_SYNCED)
    }

    @Test
    fun delete_removesItem() = runBlocking {
        dao.upsert(item("a", "Milk", 19_990))

        dao.delete("a")

        assertEquals(null, dao.getById("a"))
    }
}
