package com.cs407.fridgelens.data.model

/** What a member did to a shared item. */
enum class ActivityAction { ADDED, USED, DISCARDED }

/** One line of household activity, as the Household tab shows it. */
data class ActivityEvent(
    val id: String,
    /** Null for an event made before the user had a household; sync fills it in. */
    val householdId: String?,
    val actorUid: String,
    val actorName: String,
    val action: ActivityAction,
    val itemId: String,
    /** The item's name when the change happened. */
    val itemName: String,
    /** Epoch millis on the phone that made the change. */
    val createdAt: Long
)
