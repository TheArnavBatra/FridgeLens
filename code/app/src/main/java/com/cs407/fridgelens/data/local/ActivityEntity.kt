package com.cs407.fridgelens.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One line of the household's activity: who added, used or discarded which
 * item, and when. Only changes to shared items are recorded, so every row is
 * meant for the household.
 */
@Entity(tableName = "activity")
data class ActivityEntity(
    /** UUID string; also the Firestore document id, so uploading twice never duplicates it. */
    @PrimaryKey val id: String,
    /** Null until the user joins a household; sync fills it in. */
    val householdId: String? = null,
    /** Firebase uid of the member who made the change. */
    val actorUid: String,
    val actorName: String,
    /** ADDED | USED | DISCARDED */
    val action: String,
    val itemId: String,
    /** The item's name when the change happened, so the feed still reads right after edits. */
    val itemName: String,
    /** Epoch millis on the phone that made the change. */
    val createdAt: Long,
    /** PENDING | SYNCED */
    val syncState: String = SYNC_PENDING,
) {
    companion object {
        const val ACTION_ADDED = "ADDED"
        const val ACTION_USED = "USED"
        const val ACTION_DISCARDED = "DISCARDED"

        const val SYNC_PENDING = "PENDING"
        const val SYNC_SYNCED = "SYNCED"
    }
}
