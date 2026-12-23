package com.cs407.fridgelens.data.model

/** A roommate in a household, as the UI shows them. */
data class Member(
    val uid: String,
    val displayName: String
)

/** A household as the UI sees it, with its invite code and members. */
data class Household(
    val id: String,
    val name: String,
    val inviteCode: String,
    val members: List<Member>,
    val createdBy: String = ""
)
