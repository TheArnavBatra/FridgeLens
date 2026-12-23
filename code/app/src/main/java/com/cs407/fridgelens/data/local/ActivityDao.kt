package com.cs407.fridgelens.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    /** Newest first, for the Household tab's feed. */
    @Query("SELECT * FROM activity ORDER BY createdAt DESC, id ASC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity WHERE id = :id")
    suspend fun getById(id: String): ActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: ActivityEntity)

    @Query("DELETE FROM activity WHERE id = :id")
    suspend fun delete(id: String)

    /** Events waiting to be uploaded; emits again whenever one is added or uploaded. */
    @Query("SELECT * FROM activity WHERE syncState = 'PENDING'")
    fun observePending(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity WHERE syncState = 'PENDING'")
    suspend fun pendingSync(): List<ActivityEntity>

    @Query("UPDATE activity SET syncState = 'SYNCED' WHERE id = :id")
    suspend fun markSynced(id: String)

    /** Removes the events of any household other than [householdId], for when the user joins a different one. */
    @Query("DELETE FROM activity WHERE householdId IS NOT NULL AND householdId != :householdId")
    suspend fun deleteOfOtherHouseholds(householdId: String)

    /** Gives events made before the user joined a household to [householdId]. */
    @Query("UPDATE activity SET householdId = :householdId WHERE householdId IS NULL")
    suspend fun assignHousehold(householdId: String)
}
