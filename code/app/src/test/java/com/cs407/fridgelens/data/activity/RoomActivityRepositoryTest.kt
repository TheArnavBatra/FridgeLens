package com.cs407.fridgelens.data.activity

import com.cs407.fridgelens.data.local.ActivityDao
import com.cs407.fridgelens.data.local.ActivityEntity
import com.cs407.fridgelens.data.model.ActivityAction
import com.cs407.fridgelens.data.model.ActivityEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomActivityRepositoryTest {

    private val rows = MutableStateFlow<List<ActivityEntity>>(emptyList())
    private var requestedLimit = -1

    private val dao = object : ActivityDao {
        override fun observeRecent(limit: Int): Flow<List<ActivityEntity>> {
            requestedLimit = limit
            return rows
        }
        override suspend fun getById(id: String): ActivityEntity? = rows.value.firstOrNull { it.id == id }
        override suspend fun upsert(event: ActivityEntity) = Unit
        override suspend fun delete(id: String) = Unit
        override fun observePending(): Flow<List<ActivityEntity>> = rows
        override suspend fun pendingSync(): List<ActivityEntity> = emptyList()
        override suspend fun markSynced(id: String) = Unit
        override suspend fun assignHousehold(householdId: String) = Unit
        override suspend fun deleteOfOtherHouseholds(householdId: String) = Unit
    }

    private fun row(id: String, action: String, createdAt: Long) = ActivityEntity(
        id = id,
        householdId = "h1",
        actorUid = "u1",
        actorName = "Tejal",
        action = action,
        itemId = "item-$id",
        itemName = "Milk",
        createdAt = createdAt
    )

    @Test
    fun mapsRowsToEvents_inTheOrderRoomGives() = runTest {
        rows.value = listOf(row("b", ActivityEntity.ACTION_USED, 200), row("a", ActivityEntity.ACTION_ADDED, 100))

        val events = RoomActivityRepository(dao).observeRecent().first()

        assertEquals(
            listOf(
                ActivityEvent("b", "h1", "u1", "Tejal", ActivityAction.USED, "item-b", "Milk", 200),
                ActivityEvent("a", "h1", "u1", "Tejal", ActivityAction.ADDED, "item-a", "Milk", 100)
            ),
            events
        )
    }

    @Test
    fun dropsRowsWithAnActionTheAppDoesNotKnow() = runTest {
        rows.value = listOf(row("x", "RENAMED", 300), row("d", ActivityEntity.ACTION_DISCARDED, 200))

        val events = RoomActivityRepository(dao).observeRecent().first()

        assertEquals(listOf("d"), events.map { it.id })
        assertEquals(ActivityAction.DISCARDED, events.single().action)
    }

    @Test
    fun asksRoomForTheFeedLimit() = runTest {
        RoomActivityRepository(dao, limit = 7).observeRecent().first()
        assertEquals(7, requestedLimit)
    }
}
