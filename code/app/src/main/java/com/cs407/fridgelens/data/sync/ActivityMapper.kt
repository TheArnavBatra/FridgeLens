package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.local.ActivityEntity

/**
 * Converts between an [ActivityEntity] and the fields of a
 * `households/{id}/activity/{eventId}` Firestore document. The document has the
 * same fields as the Room row, minus `syncState`, and its id is the event id.
 */
object ActivityMapper {
    const val HOUSEHOLD_ID = "householdId"
    const val ACTOR_UID = "actorUid"
    const val ACTOR_NAME = "actorName"
    const val ACTION = "action"
    const val ITEM_ID = "itemId"
    const val ITEM_NAME = "itemName"
    const val CREATED_AT = "createdAt"

    private val actions = setOf(
        ActivityEntity.ACTION_ADDED,
        ActivityEntity.ACTION_USED,
        ActivityEntity.ACTION_DISCARDED
    )

    /** Fields to upload for [event] in [householdId]. */
    fun toData(event: ActivityEntity, householdId: String): Map<String, Any?> = mapOf(
        HOUSEHOLD_ID to householdId,
        ACTOR_UID to event.actorUid,
        ACTOR_NAME to event.actorName,
        ACTION to event.action,
        ITEM_ID to event.itemId,
        ITEM_NAME to event.itemName,
        CREATED_AT to event.createdAt,
    )

    /**
     * The Room row for a downloaded document, marked synced. Null when a
     * required field is missing or the action is not one the app knows, so a
     * malformed or newer-format event never breaks the feed.
     */
    fun fromData(id: String, data: Map<String, Any?>): ActivityEntity? {
        val action = (data[ACTION] as? String)?.takeIf { it in actions } ?: return null
        val actorUid = data[ACTOR_UID] as? String ?: return null
        val itemId = data[ITEM_ID] as? String ?: return null
        val itemName = data[ITEM_NAME] as? String ?: return null
        val createdAt = (data[CREATED_AT] as? Number)?.toLong() ?: return null
        return ActivityEntity(
            id = id,
            householdId = data[HOUSEHOLD_ID] as? String,
            actorUid = actorUid,
            actorName = data[ACTOR_NAME] as? String ?: "",
            action = action,
            itemId = itemId,
            itemName = itemName,
            createdAt = createdAt,
            syncState = ActivityEntity.SYNC_SYNCED,
        )
    }
}
