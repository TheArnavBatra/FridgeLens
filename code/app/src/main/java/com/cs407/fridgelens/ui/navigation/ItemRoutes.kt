package com.cs407.fridgelens.ui.navigation

/** Screens for adding an item. They sit outside the bottom bar, so it is hidden on them. */
object ItemRoutes {
    const val WHICH_DATE = "which_date"
    const val CONFIRM = "confirm_item"
    const val MANUAL = "manual_item"
    const val EDIT = "edit_item"

    const val ARG_ITEM_ID = "itemId"
    const val DETAIL = "item/{$ARG_ITEM_ID}"

    /** Key the detail screen uses to hand its [ItemAction] back to the Fridge. */
    const val RESULT_ACTION = "item_action"

    fun detail(itemId: String) = "item/$itemId"
}
