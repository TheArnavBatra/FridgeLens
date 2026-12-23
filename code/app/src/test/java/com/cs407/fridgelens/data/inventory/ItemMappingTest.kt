package com.cs407.fridgelens.data.inventory

import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.model.FridgeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ItemMappingTest {

    private val date = LocalDate.of(2026, 11, 20)

    @Test
    fun toFridgeItem_convertsTheEpochDayAndCopiesTheFields() {
        val entity = ItemEntity(
            id = "a",
            name = "Milk",
            expiresOn = date.toEpochDay(),
            addedByUid = "u1",
            addedByName = "Arnav",
            location = "Door",
            quantity = 2,
            shared = false,
            createdAt = 1,
            updatedAt = 2
        )

        val item = entity.toFridgeItem()

        assertEquals(FridgeItem("a", "Milk", date, "Arnav", "Door", 2, false, "u1"), item)
    }

    @Test
    fun toNewEntity_startsActiveAndPendingWithTheGivenTime() {
        val item = FridgeItem("a", "Milk", date, "Arnav", "Door", addedByUid = "u1")

        val entity = item.toNewEntity(now = 500L)

        assertEquals(date.toEpochDay(), entity.expiresOn)
        assertEquals(ItemEntity.STATUS_ACTIVE, entity.status)
        assertEquals(ItemEntity.SYNC_PENDING, entity.syncState)
        assertEquals(500L, entity.createdAt)
        assertEquals(500L, entity.updatedAt)
        assertEquals("u1", entity.addedByUid)
        assertNull(entity.householdId)
    }

    @Test
    fun dateKind_roundTripsAndFallsBackToUnknown() {
        val item = FridgeItem("a", "Milk", date, "Arnav", "Door", dateKind = DateKind.USE_BY)

        assertEquals(ItemEntity.DATE_KIND_USE_BY, item.toNewEntity(1L).dateKind)
        assertEquals(DateKind.USE_BY, item.toNewEntity(1L).toFridgeItem().dateKind)
        assertEquals(DateKind.UNKNOWN, item.toNewEntity(1L).copy(dateKind = "SOMETHING_ELSE").toFridgeItem().dateKind)
    }

    @Test
    fun roundTrip_keepsTheItem() {
        val item = FridgeItem("a", "Milk", date, "Arnav", "Door", 3, true, "u1", DateKind.SELL_BY)

        assertEquals(item, item.toNewEntity(1L).toFridgeItem())
        assertTrue(item.toNewEntity(1L).shared)
    }
}
