package com.cs407.fridgelens.data.inventory

import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.data.model.FridgeItem
import java.time.LocalDate

/** The UI model for a Room row. Status and sync fields stay in the data layer. */
fun ItemEntity.toFridgeItem(): FridgeItem = FridgeItem(
    id = id,
    name = name,
    expiresOn = LocalDate.ofEpochDay(expiresOn),
    addedBy = addedByName,
    location = location,
    quantity = quantity,
    shared = shared,
    addedByUid = addedByUid,
    dateKind = DateKind.entries.firstOrNull { it.name == dateKind } ?: DateKind.UNKNOWN
)

/** A new local row for [this]: active, not yet uploaded, stamped with [now] (epoch millis). */
fun FridgeItem.toNewEntity(now: Long): ItemEntity = ItemEntity(
    id = id,
    name = name,
    expiresOn = expiresOn.toEpochDay(),
    dateKind = dateKind.name,
    addedByUid = addedByUid,
    addedByName = addedBy,
    location = location,
    quantity = quantity,
    shared = shared,
    createdAt = now,
    updatedAt = now
)
