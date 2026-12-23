package com.cs407.fridgelens.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** One row of the items table. The same id is used in Firestore, so a re-upload overwrites rather than duplicates. */
@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey val id: String,
    val householdId: String? = null,
    val name: String,
    /** Epoch day, i.e. LocalDate.toEpochDay(). */
    val expiresOn: Long,
    /** BEST_BY | USE_BY | SELL_BY | UNKNOWN */
    val dateKind: String = DATE_KIND_UNKNOWN,
    val addedByUid: String? = null,
    val addedByName: String,
    val location: String,
    val quantity: Int = 1,
    /** Units taken off with Use one while the item is still around; Insights counts them as used. */
    @ColumnInfo(defaultValue = "0") val usedUnits: Int = 0,
    val shared: Boolean = true,
    /** ACTIVE | USED | DISCARDED */
    val status: String = STATUS_ACTIVE,
    val photoPath: String? = null,
    /** Epoch millis. */
    val createdAt: Long,
    /** Epoch millis. */
    val updatedAt: Long,
    /** PENDING | SYNCED */
    val syncState: String = SYNC_PENDING,
    /**
     * The `version` this row was last known to share with its Firestore document: the one it
     * downloaded, or the one it uploaded. An upload only goes through when the document still has
     * this version, otherwise a roommate changed the item in the meantime (see ItemConflict).
     * Null for an item never uploaded, and for items synced before versions existed.
     */
    val baseVersion: String? = null,
) {
    companion object {
        const val DATE_KIND_BEST_BY = "BEST_BY"
        const val DATE_KIND_USE_BY = "USE_BY"
        const val DATE_KIND_SELL_BY = "SELL_BY"
        const val DATE_KIND_UNKNOWN = "UNKNOWN"

        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_USED = "USED"
        const val STATUS_DISCARDED = "DISCARDED"

        const val SYNC_PENDING = "PENDING"
        const val SYNC_SYNCED = "SYNCED"
    }
}
