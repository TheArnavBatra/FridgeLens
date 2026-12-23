package com.cs407.fridgelens.notifications

import android.content.Intent

/**
 * Where tapping an expiry reminder should lead (AC-19): the item's detail
 * screen when the reminder is about one item, the Fridge tab when it covers several.
 */
sealed interface ReminderTarget {
    data class Item(val id: String) : ReminderTarget
    data object Fridge : ReminderTarget

    companion object {
        const val EXTRA_ITEM_ID = "com.cs407.fridgelens.REMINDER_ITEM_ID"
        const val EXTRA_OPEN_FRIDGE = "com.cs407.fridgelens.REMINDER_OPEN_FRIDGE"

        /** The target for a reminder that lists the items with these ids. */
        fun forItems(ids: List<String>): ReminderTarget = ids.singleOrNull()?.let(::Item) ?: Fridge

        /** The target stored in a launch intent's extras, or null when the launch was not from a reminder. */
        fun fromExtras(itemId: String?, openFridge: Boolean): ReminderTarget? = when {
            !itemId.isNullOrBlank() -> Item(itemId)
            openFridge -> Fridge
            else -> null
        }
    }
}

/** Stores [target] in this intent, to be read back with [reminderTarget]. */
fun Intent.putReminderTarget(target: ReminderTarget): Intent = apply {
    when (target) {
        is ReminderTarget.Item -> putExtra(ReminderTarget.EXTRA_ITEM_ID, target.id)
        ReminderTarget.Fridge -> putExtra(ReminderTarget.EXTRA_OPEN_FRIDGE, true)
    }
}

/** The reminder this intent was launched from, or null for a normal launch. */
fun Intent.reminderTarget(): ReminderTarget? = ReminderTarget.fromExtras(
    itemId = getStringExtra(ReminderTarget.EXTRA_ITEM_ID),
    openFridge = getBooleanExtra(ReminderTarget.EXTRA_OPEN_FRIDGE, false)
)
