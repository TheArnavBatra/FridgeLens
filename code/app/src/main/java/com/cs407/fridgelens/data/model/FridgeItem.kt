package com.cs407.fridgelens.data.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * One item in the fridge inventory. Dates are only a guide for the user,
 * the app never claims an item is unsafe just because the date passed.
 */
data class FridgeItem(
    val id: String,
    val name: String,
    val expiresOn: LocalDate,
    val addedBy: String,
    val location: String,
    val quantity: Int = 1,
    val shared: Boolean = true,
    /** Firebase uid of whoever added it; null for items made before sign-in. */
    val addedByUid: String? = null,
    /** What the printed date means. Only a hint for the user. */
    val dateKind: DateKind = DateKind.UNKNOWN
) {
    /** Whole days from [today] until the printed date; negative when it already passed. */
    fun daysUntilExpiry(today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, expiresOn)

    fun urgency(today: LocalDate = LocalDate.now()): Urgency {
        val days = daysUntilExpiry(today)
        return when {
            days < 0 -> Urgency.Expired
            days <= 2 -> Urgency.UseSoon
            days <= 7 -> Urgency.ThisWeek
            else -> Urgency.Later
        }
    }
}

/** Buckets the inventory list is grouped by, in display order. */
enum class Urgency {
    Expired,
    UseSoon,
    ThisWeek,
    Later
}
