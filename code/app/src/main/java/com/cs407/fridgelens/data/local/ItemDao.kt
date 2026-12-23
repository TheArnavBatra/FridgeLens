package com.cs407.fridgelens.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Room access to the items table. Writes set syncState to PENDING; the sync marks rows SYNCED once uploaded. */
@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE status = 'ACTIVE' ORDER BY expiresOn ASC, name ASC")
    fun observeActive(): Flow<List<ItemEntity>>

    /** The item while it is still active; emits null once it is used, discarded or removed. */
    @Query("SELECT * FROM items WHERE id = :id AND status = 'ACTIVE'")
    fun observeActiveById(id: String): Flow<ItemEntity?>

    @Query("SELECT * FROM items ORDER BY expiresOn ASC, name ASC")
    fun observeAll(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getById(id: String): ItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ItemEntity>)

    @Query("UPDATE items SET status = :status, updatedAt = :updatedAt, syncState = 'PENDING' WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    /** Takes one unit off an active item that has more than one. Does nothing otherwise. */
    @Query(
        "UPDATE items SET quantity = quantity - 1, usedUnits = usedUnits + 1, " +
            "updatedAt = :updatedAt, syncState = 'PENDING' " +
            "WHERE id = :id AND status = 'ACTIVE' AND quantity > 1"
    )
    suspend fun decrementQuantity(id: String, updatedAt: Long)

    /**
     * Saves an edit to an active item. Everything else about it (who added it, how many units were
     * already used, when it was created) is left alone.
     */
    @Query(
        "UPDATE items SET name = :name, expiresOn = :expiresOn, dateKind = :dateKind, " +
            "location = :location, quantity = :quantity, updatedAt = :updatedAt, syncState = 'PENDING' " +
            "WHERE id = :id AND status = 'ACTIVE'"
    )
    suspend fun updateDetails(
        id: String,
        name: String,
        expiresOn: Long,
        dateKind: String,
        location: String,
        quantity: Int,
        updatedAt: Long
    )

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM items WHERE syncState = 'PENDING'")
    suspend fun pendingSync(): List<ItemEntity>

    @Query("UPDATE items SET syncState = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    /** Shared items waiting to be uploaded. Private items (shared = false) never leave the device. */
    @Query("SELECT * FROM items WHERE syncState = 'PENDING' AND shared = 1")
    fun observePendingShared(): Flow<List<ItemEntity>>

    /** How many shared changes (new items, edits, used, discarded) have not uploaded yet. */
    @Query("SELECT COUNT(*) FROM items WHERE syncState = 'PENDING' AND shared = 1")
    fun observePendingSharedCount(): Flow<Int>

    /**
     * Removes the shared items of any household other than [householdId], for when the user
     * joins a different one. Private items and items with no household yet stay.
     */
    @Query("DELETE FROM items WHERE shared = 1 AND householdId IS NOT NULL AND householdId != :householdId")
    suspend fun deleteSharedOfOtherHouseholds(householdId: String)

    /** Gives items made before the user joined a household to [householdId]. */
    @Query("UPDATE items SET householdId = :householdId WHERE householdId IS NULL")
    suspend fun assignHousehold(householdId: String)

    /**
     * Records that the item now matches Firestore version [version]. The row becomes SYNCED unless
     * it was edited again since [updatedAt]; either way the next upload starts from [version].
     */
    @Query(
        "UPDATE items SET baseVersion = :version, " +
            "syncState = CASE WHEN updatedAt = :updatedAt THEN 'SYNCED' ELSE syncState END " +
            "WHERE id = :id"
    )
    suspend fun markUploaded(id: String, version: String?, updatedAt: Long)

    /** Keep mine: starts the item's pending edit from a roommate's version, so its upload replaces theirs. */
    @Query("UPDATE items SET baseVersion = :version WHERE id = :id")
    suspend fun rebase(id: String, version: String?)
}
