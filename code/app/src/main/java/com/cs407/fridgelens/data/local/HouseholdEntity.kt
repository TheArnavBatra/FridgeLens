package com.cs407.fridgelens.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The cached household. At most one row per account database. */
@Entity(tableName = "households")
data class HouseholdEntity(
    @PrimaryKey val id: String,
    val name: String,
    val inviteCode: String,
    val createdBy: String,
)
