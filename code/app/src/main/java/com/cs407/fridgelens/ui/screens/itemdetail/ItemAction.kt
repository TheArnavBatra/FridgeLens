package com.cs407.fridgelens.ui.screens.itemdetail

import java.io.Serializable

/**
 * What the user just did to an item on its detail screen. It is handed back to
 * the Fridge screen so it can confirm the change and offer to undo it.
 */
data class ItemAction(
    val itemId: String,
    val itemName: String,
    val kind: Kind
) : Serializable {
    enum class Kind { Used, Discarded }
}
