package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.local.ItemEntity

/**
 * Converts between an [ItemEntity] and the fields of a
 * `households/{id}/items/{itemId}` Firestore document. The document has the
 * same fields as the Room row, minus `photoPath` and `syncState`, and its id
 * is the item id. `updatedAt` is stamped by the server when uploading, and `version` is added by the sync.
 */
object ItemMapper {
    const val HOUSEHOLD_ID = "householdId"
    const val NAME = "name"
    const val EXPIRES_ON = "expiresOn"
    const val DATE_KIND = "dateKind"
    const val ADDED_BY_UID = "addedByUid"
    const val ADDED_BY_NAME = "addedByName"
    const val LOCATION = "location"
    const val QUANTITY = "quantity"
    const val USED_UNITS = "usedUnits"
    const val SHARED = "shared"
    const val STATUS = "status"
    const val CREATED_AT = "createdAt"
    const val UPDATED_AT = "updatedAt"

    /** Changes on every upload. An upload that finds a version it did not start from is a conflict. */
    const val VERSION = "version"

    /** Fields to upload for [item] in [householdId], except `updatedAt`. */
    fun toData(item: ItemEntity, householdId: String): Map<String, Any?> = mapOf(
        HOUSEHOLD_ID to householdId,
        NAME to item.name,
        EXPIRES_ON to item.expiresOn,
        DATE_KIND to item.dateKind,
        ADDED_BY_UID to item.addedByUid,
        ADDED_BY_NAME to item.addedByName,
        LOCATION to item.location,
        QUANTITY to item.quantity,
        USED_UNITS to item.usedUnits,
        SHARED to item.shared,
        STATUS to item.status,
        CREATED_AT to item.createdAt,
    )

    /**
     * The Room row for a downloaded document, marked synced and based on its `version`. Null when a
     * required field is missing. [updatedAt] is the server timestamp in epoch millis.
     */
    fun fromData(id: String, data: Map<String, Any?>, updatedAt: Long): ItemEntity? {
        val name = data[NAME] as? String ?: return null
        val expiresOn = (data[EXPIRES_ON] as? Number)?.toLong() ?: return null
        return ItemEntity(
            id = id,
            householdId = data[HOUSEHOLD_ID] as? String,
            name = name,
            expiresOn = expiresOn,
            dateKind = data[DATE_KIND] as? String ?: ItemEntity.DATE_KIND_UNKNOWN,
            addedByUid = data[ADDED_BY_UID] as? String,
            addedByName = data[ADDED_BY_NAME] as? String ?: "",
            location = data[LOCATION] as? String ?: "",
            quantity = (data[QUANTITY] as? Number)?.toInt() ?: 1,
            usedUnits = (data[USED_UNITS] as? Number)?.toInt() ?: 0,
            shared = data[SHARED] as? Boolean ?: true,
            status = data[STATUS] as? String ?: ItemEntity.STATUS_ACTIVE,
            createdAt = (data[CREATED_AT] as? Number)?.toLong() ?: updatedAt,
            updatedAt = updatedAt,
            syncState = ItemEntity.SYNC_SYNCED,
            baseVersion = data[VERSION] as? String,
        )
    }
}
