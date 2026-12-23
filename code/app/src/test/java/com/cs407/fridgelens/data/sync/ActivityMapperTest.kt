package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.local.ActivityEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityMapperTest {

    private val event = ActivityEntity(
        id = "e1",
        householdId = null,
        actorUid = "u1",
        actorName = "Hriday",
        action = ActivityEntity.ACTION_DISCARDED,
        itemId = "i1",
        itemName = "Greek yogurt",
        createdAt = 5_000L,
        syncState = ActivityEntity.SYNC_PENDING,
    )

    @Test
    fun toData_usesTheTargetHouseholdAndLeavesOutTheSyncState() {
        val data = ActivityMapper.toData(event, "h1")

        assertEquals("h1", data["householdId"])
        assertEquals("u1", data["actorUid"])
        assertEquals("Hriday", data["actorName"])
        assertEquals("DISCARDED", data["action"])
        assertEquals("i1", data["itemId"])
        assertEquals("Greek yogurt", data["itemName"])
        assertEquals(5_000L, data["createdAt"])
        assertFalse(data.containsKey("syncState"))
    }

    @Test
    fun fromData_roundTripsAnUploadedEventAsSynced() {
        val data = ActivityMapper.toData(event, "h1")

        val back = ActivityMapper.fromData("e1", data)

        assertEquals(event.copy(householdId = "h1", syncState = ActivityEntity.SYNC_SYNCED), back)
    }

    @Test
    fun fromData_acceptsEveryAction() {
        listOf(ActivityEntity.ACTION_ADDED, ActivityEntity.ACTION_USED, ActivityEntity.ACTION_DISCARDED)
            .forEach { action ->
                val data = ActivityMapper.toData(event.copy(action = action), "h1")
                assertEquals(action, ActivityMapper.fromData("e1", data)?.action)
            }
    }

    @Test
    fun fromData_readsATimeStoredAsAnyNumberType() {
        val data = ActivityMapper.toData(event, "h1") + (ActivityMapper.CREATED_AT to 5_000)

        assertEquals(5_000L, ActivityMapper.fromData("e1", data)?.createdAt)
    }

    @Test
    fun fromData_skipsAnActionTheAppDoesNotKnow() {
        val data = ActivityMapper.toData(event, "h1") + (ActivityMapper.ACTION to "FROZEN")

        assertNull(ActivityMapper.fromData("e1", data))
    }

    @Test
    fun fromData_skipsADocumentMissingARequiredField() {
        val full = ActivityMapper.toData(event, "h1")

        listOf(
            ActivityMapper.ACTOR_UID,
            ActivityMapper.ACTION,
            ActivityMapper.ITEM_ID,
            ActivityMapper.ITEM_NAME,
            ActivityMapper.CREATED_AT
        ).forEach { field ->
            assertNull("without $field", ActivityMapper.fromData("e1", full - field))
        }
    }

    @Test
    fun fromData_fillsInAMissingActorNameAndHousehold() {
        val data = ActivityMapper.toData(event, "h1") - ActivityMapper.ACTOR_NAME - ActivityMapper.HOUSEHOLD_ID

        val back = ActivityMapper.fromData("e1", data)

        assertEquals("", back?.actorName)
        assertNull(back?.householdId)
    }
}
