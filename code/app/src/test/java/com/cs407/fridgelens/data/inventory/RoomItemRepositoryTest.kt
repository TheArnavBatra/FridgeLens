package com.cs407.fridgelens.data.inventory

import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.activity.ActivityRecorder
import com.cs407.fridgelens.data.activity.Actor
import com.cs407.fridgelens.data.local.ActivityDao
import com.cs407.fridgelens.data.local.ActivityEntity
import com.cs407.fridgelens.data.local.ItemDao
import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.model.FridgeItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RoomItemRepositoryTest {

    private val dao = FakeItemDao()
    private val activityDao = FakeActivityDao()
    private val me = Actor("u2", "Tejal")
    private var signedIn: Actor? = me
    private val repository = RoomItemRepository(
        dao,
        ActivityRecorder(activityDao, now = { 1_000L }, newId = { "event-${activityDao.events.size + 1}" }),
        now = { 1_000L },
        currentActor = { signedIn }
    )

    @Test
    fun observeActive_mapsRowsToFridgeItems() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk"), entity("b", "Eggs"))

        val items = repository.observeActive().first()

        assertEquals(listOf("Milk", "Eggs"), items.map { it.name })
    }

    @Test
    fun observeActiveItem_mapsTheRowAndEmitsNullWhenMissing() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk"))

        assertEquals("Milk", repository.observeActiveItem("a").first()?.name)
        assertEquals(null, repository.observeActiveItem("missing").first())
    }

    @Test
    fun add_savesAPendingActiveRow() = runBlocking {
        repository.add(FridgeItem("a", "Milk", LocalDate.of(2026, 11, 20), "Arnav", "Door", addedByUid = "u1"))

        val saved = dao.upserted.single()
        assertEquals("a", saved.id)
        assertEquals(ItemEntity.SYNC_PENDING, saved.syncState)
        assertEquals(1_000L, saved.updatedAt)
    }

    @Test
    fun markUsed_setsTheStatusAndTime() = runBlocking {
        repository.markUsed("a")

        assertEquals(Triple("a", ItemEntity.STATUS_USED, 1_000L), dao.statusUpdates.single())
    }

    @Test
    fun markDiscarded_setsTheStatusAndTime() = runBlocking {
        repository.markDiscarded("a")

        assertEquals(Triple("a", ItemEntity.STATUS_DISCARDED, 1_000L), dao.statusUpdates.single())
    }

    @Test
    fun useOne_takesOneUnitOffWithTheCurrentTime() = runBlocking {
        repository.useOne("a")

        assertEquals(listOf("a" to 1_000L), dao.decrements)
    }

    @Test
    fun update_savesTheEditedFieldsWithTheCurrentTime() = runBlocking {
        repository.update("a", "Skyr", LocalDate.of(2026, 11, 25), DateKind.USE_BY, "Door", 2)

        assertEquals(
            listOf(listOf("a", "Skyr", LocalDate.of(2026, 11, 25).toEpochDay(), "USE_BY", "Door", 2, 1_000L)),
            dao.detailUpdates
        )
    }

    @Test
    fun restore_makesTheItemActiveAgain() = runBlocking {
        repository.restore("a")

        assertEquals(Triple("a", ItemEntity.STATUS_ACTIVE, 1_000L), dao.statusUpdates.single())
    }

    @Test
    fun add_recordsWhoAddedTheItem() = runBlocking {
        repository.add(FridgeItem("a", "Milk", LocalDate.of(2026, 11, 20), "Arnav", "Door", addedByUid = "u1"))

        val event = activityDao.events.single()
        assertEquals(ActivityEntity.ACTION_ADDED, event.action)
        assertEquals("u1", event.actorUid)
        assertEquals("Arnav", event.actorName)
        assertEquals("a", event.itemId)
        assertEquals("Milk", event.itemName)
        assertEquals(1_000L, event.createdAt)
        assertEquals(ActivityEntity.SYNC_PENDING, event.syncState)
    }

    @Test
    fun add_withNoAdderUidRecordsTheSignedInMember() = runBlocking {
        repository.add(FridgeItem("a", "Milk", LocalDate.of(2026, 11, 20), "", "Door"))

        assertEquals("u2", activityDao.events.single().actorUid)
    }

    @Test
    fun add_ofAPrivateItemRecordsNothing() = runBlocking {
        repository.add(FridgeItem("a", "Milk", LocalDate.of(2026, 11, 20), "Arnav", "Door", shared = false, addedByUid = "u1"))

        assertEquals(emptyList<ActivityEntity>(), activityDao.events)
    }

    @Test
    fun markUsed_recordsTheSignedInMemberUsingTheItem() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk"))

        repository.markUsed("a")

        val event = activityDao.events.single()
        assertEquals(ActivityEntity.ACTION_USED, event.action)
        assertEquals("u2", event.actorUid)
        assertEquals("Tejal", event.actorName)
        assertEquals("Milk", event.itemName)
    }

    @Test
    fun markDiscarded_recordsTheSignedInMemberDiscardingTheItem() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk"))

        repository.markDiscarded("a")

        assertEquals(ActivityEntity.ACTION_DISCARDED, activityDao.events.single().action)
    }

    @Test
    fun markUsed_keepsTheItemsHouseholdOnTheEvent() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk").copy(householdId = "h1"))

        repository.markUsed("a")

        assertEquals("h1", activityDao.events.single().householdId)
    }

    @Test
    fun markUsed_ofAPrivateItemRecordsNothing() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk").copy(shared = false))

        repository.markUsed("a")

        assertEquals(emptyList<ActivityEntity>(), activityDao.events)
    }

    @Test
    fun markUsed_ofAnItemAlreadyUsedOrMissingRecordsNothing() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk").copy(status = ItemEntity.STATUS_USED))

        repository.markUsed("a")
        repository.markUsed("missing")

        assertEquals(emptyList<ActivityEntity>(), activityDao.events)
    }

    @Test
    fun markUsed_whenNobodyIsSignedInRecordsNothing() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk"))
        signedIn = null

        repository.markUsed("a")

        assertEquals(emptyList<ActivityEntity>(), activityDao.events)
    }

    @Test
    fun useOne_recordsAUseWhenSeveralUnitsWereLeft() = runBlocking {
        dao.rows.value = listOf(entity("a", "Eggs").copy(quantity = 3))

        repository.useOne("a")

        assertEquals(ActivityEntity.ACTION_USED, activityDao.events.single().action)
    }

    @Test
    fun useOne_onTheLastUnitRecordsNothingBecauseTheWriteDoesNothing() = runBlocking {
        dao.rows.value = listOf(entity("a", "Eggs").copy(quantity = 1))

        repository.useOne("a")

        assertEquals(emptyList<ActivityEntity>(), activityDao.events)
    }

    @Test
    fun restore_recordsNothing() = runBlocking {
        dao.rows.value = listOf(entity("a", "Milk"))

        repository.restore("a")

        assertEquals(emptyList<ActivityEntity>(), activityDao.events)
    }

    private fun entity(id: String, name: String) = ItemEntity(
        id = id,
        name = name,
        expiresOn = LocalDate.of(2026, 11, 20).toEpochDay(),
        addedByName = "Arnav",
        location = "Door",
        createdAt = 1,
        updatedAt = 1
    )
}

internal class FakeItemDao : ItemDao {
    val rows = MutableStateFlow<List<ItemEntity>>(emptyList())
    val upserted = mutableListOf<ItemEntity>()
    val statusUpdates = mutableListOf<Triple<String, String, Long>>()
    val decrements = mutableListOf<Pair<String, Long>>()
    val detailUpdates = mutableListOf<List<Any>>()
    val rebases = mutableListOf<Pair<String, String?>>()

    override fun observeActive(): Flow<List<ItemEntity>> = rows
    override fun observeActiveById(id: String): Flow<ItemEntity?> = rows.map { list -> list.find { it.id == id } }
    override fun observeAll(): Flow<List<ItemEntity>> = rows
    override suspend fun getById(id: String): ItemEntity? = rows.value.find { it.id == id }
    override suspend fun upsert(item: ItemEntity) { upserted += item }
    override suspend fun upsertAll(items: List<ItemEntity>) { upserted += items }
    override suspend fun updateStatus(id: String, status: String, updatedAt: Long) {
        statusUpdates += Triple(id, status, updatedAt)
    }
    override suspend fun updateDetails(
        id: String,
        name: String,
        expiresOn: Long,
        dateKind: String,
        location: String,
        quantity: Int,
        updatedAt: Long
    ) {
        detailUpdates += listOf(id, name, expiresOn, dateKind, location, quantity, updatedAt)
    }
    override suspend fun decrementQuantity(id: String, updatedAt: Long) { decrements += id to updatedAt }
    override suspend fun delete(id: String) {}
    override suspend fun pendingSync(): List<ItemEntity> = emptyList()
    override suspend fun markSynced(ids: List<String>) {}
    override fun observePendingShared(): Flow<List<ItemEntity>> = rows
    override fun observePendingSharedCount(): Flow<Int> = rows.map { list -> list.count { it.shared && it.syncState == ItemEntity.SYNC_PENDING } }
    override suspend fun assignHousehold(householdId: String) {}
    override suspend fun deleteSharedOfOtherHouseholds(householdId: String) {}
    override suspend fun markUploaded(id: String, version: String?, updatedAt: Long) {}
    override suspend fun rebase(id: String, version: String?) { rebases += id to version }
}

internal class FakeActivityDao : ActivityDao {
    val events = mutableListOf<ActivityEntity>()

    override fun observeRecent(limit: Int): Flow<List<ActivityEntity>> =
        MutableStateFlow(events.sortedByDescending { it.createdAt }.take(limit))
    override suspend fun getById(id: String): ActivityEntity? = events.find { it.id == id }
    override suspend fun upsert(event: ActivityEntity) {
        events.removeAll { it.id == event.id }
        events += event
    }
    override suspend fun delete(id: String) { events.removeAll { it.id == id } }
    override fun observePending(): Flow<List<ActivityEntity>> = MutableStateFlow(events.toList())
    override suspend fun pendingSync(): List<ActivityEntity> = events.filter { it.syncState == ActivityEntity.SYNC_PENDING }
    override suspend fun markSynced(id: String) {}
    override suspend fun assignHousehold(householdId: String) {}
    override suspend fun deleteOfOtherHouseholds(householdId: String) {}
}
