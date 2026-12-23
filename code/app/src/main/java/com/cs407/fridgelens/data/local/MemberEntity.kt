package com.cs407.fridgelens.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** One member of the cached household. Rows are removed with their household. */
@Entity(
    tableName = "members",
    primaryKeys = ["householdId", "uid"],
    foreignKeys = [
        ForeignKey(
            entity = HouseholdEntity::class,
            parentColumns = ["id"],
            childColumns = ["householdId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("householdId")],
)
data class MemberEntity(
    val uid: String,
    val householdId: String,
    val displayName: String,
)
