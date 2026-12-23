package com.cs407.fridgelens.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Room cache of the household this account belongs to and its members, so it shows offline. */
@Dao
interface HouseholdDao {
    @Query("SELECT * FROM households LIMIT 1")
    fun observeHousehold(): Flow<HouseholdEntity?>

    @Query("SELECT * FROM members WHERE householdId = :householdId ORDER BY displayName ASC")
    fun observeMembers(householdId: String): Flow<List<MemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHousehold(household: HouseholdEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<MemberEntity>)

    @Query("DELETE FROM members WHERE householdId = :householdId")
    suspend fun deleteMembers(householdId: String)

    @Query("DELETE FROM households")
    suspend fun clearHouseholds()

    @Query("DELETE FROM items WHERE shared = 1 AND householdId IS NOT NULL")
    suspend fun deleteSharedItems()

    @Query("DELETE FROM activity WHERE householdId IS NOT NULL")
    suspend fun deleteActivity()

    /**
     * Takes a household's data off the phone after the user leaves it (AC-41): its shared items,
     * its activity and the cached household. Private items stay, as do items and events made
     * before the user had a household.
     */
    @Transaction
    suspend fun clearAfterLeaving() {
        deleteSharedItems()
        deleteActivity()
        clearHouseholds()
    }

    /** Replaces the cached household and its member list in one transaction. */
    @Transaction
    suspend fun cacheHousehold(household: HouseholdEntity, members: List<MemberEntity>) {
        clearHouseholds()
        upsertHousehold(household)
        upsertMembers(members)
    }
}
