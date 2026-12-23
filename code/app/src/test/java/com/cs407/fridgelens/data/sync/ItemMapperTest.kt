package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.local.ItemEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemMapperTest {

    private val item = ItemEntity(
        id = "i1",
        householdId = null,
        name = "Greek yogurt",
        expiresOn = 20_400L,
        dateKind = ItemEntity.DATE_KIND_USE_BY,
        addedByUid = "u1",
        addedByName = "Hriday",
        location = "Top shelf",
        quantity = 2,
        shared = true,
        status = ItemEntity.STATUS_USED,
        photoPath = "/photos/yogurt.jpg",
        createdAt = 1_000L,
        updatedAt = 2_000L,
        syncState = ItemEntity.SYNC_PENDING,
    )

    @Test
    fun toData_usesTheTargetHouseholdAndLeavesOutLocalOnlyFields() {
        val data = ItemMapper.toData(item, "h1")

        assertEquals("h1", data["householdId"])
        assertEquals(20_400L, data["expiresOn"])
        assertFalse(data.containsKey("photoPath"))
        assertFalse(data.containsKey("syncState"))
        assertFalse(data.containsKey("updatedAt"))
    }

    @Test
    fun fromData_roundTripsAnUploadedItemAsSynced() {
        val data = ItemMapper.toData(item, "h1")

        val result = ItemMapper.fromData("i1", data, updatedAt = 5_000L)

        assertEquals(
            item.copy(
                householdId = "h1",
                photoPath = null,
                updatedAt = 5_000L,
                syncState = ItemEntity.SYNC_SYNCED,
            ),
            result
        )
    }

    @Test
    fun usedUnits_areUploadedAndReadBack() {
        val partlyUsed = item.copy(quantity = 1, usedUnits = 2)

        val data = ItemMapper.toData(partlyUsed, "h1")
        val result = ItemMapper.fromData("i1", data, updatedAt = 5_000L)!!

        assertEquals(2, data["usedUnits"])
        assertEquals(2, result.usedUnits)
    }

    @Test
    fun fromData_readsFirestoreNumbersOfAnyType() {
        val data = ItemMapper.toData(item, "h1") + mapOf("quantity" to 3L, "expiresOn" to 20_400)

        val result = ItemMapper.fromData("i1", data, updatedAt = 5_000L)!!

        assertEquals(3, result.quantity)
        assertEquals(20_400L, result.expiresOn)
    }

    @Test
    fun fromData_fillsDefaultsForMissingOptionalFields() {
        val data = mapOf("name" to "Rice", "expiresOn" to 20_500L)

        val result = ItemMapper.fromData("i2", data, updatedAt = 7_000L)!!

        assertEquals(ItemEntity.DATE_KIND_UNKNOWN, result.dateKind)
        assertEquals(ItemEntity.STATUS_ACTIVE, result.status)
        assertEquals(1, result.quantity)
        assertEquals(0, result.usedUnits)
        assertTrue(result.shared)
        assertNull(result.addedByUid)
        assertEquals(7_000L, result.createdAt)
    }

    @Test
    fun fromData_returnsNullWithoutANameOrDate() {
        assertNull(ItemMapper.fromData("i3", mapOf("expiresOn" to 1L), 1L))
        assertNull(ItemMapper.fromData("i3", mapOf("name" to "Milk"), 1L))
    }

    @Test
    fun fromData_readsTheVersionAsTheBase() {
        val data = ItemMapper.toData(item, "h1") + (ItemMapper.VERSION to "v-7")

        val result = ItemMapper.fromData("i1", data, updatedAt = 5_000L)!!

        assertEquals("v-7", result.baseVersion)
    }

    @Test
    fun fromData_hasNoBaseForItemsUploadedBeforeVersionsExisted() {
        val result = ItemMapper.fromData("i1", ItemMapper.toData(item, "h1"), updatedAt = 5_000L)!!

        assertNull(result.baseVersion)
    }

    @Test
    fun toData_leavesTheVersionToTheSync() {
        assertFalse(ItemMapper.toData(item.copy(baseVersion = "old"), "h1").containsKey(ItemMapper.VERSION))
    }
}
