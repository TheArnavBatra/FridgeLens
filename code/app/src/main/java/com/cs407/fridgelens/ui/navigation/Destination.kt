package com.cs407.fridgelens.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.cs407.fridgelens.R

/**
 * The five top-level destinations shown in the bottom bar, in display order.
 * Scan sits in the middle like in the wireframes.
 */
enum class Destination(
    val route: String,
    @StringRes val label: Int,
    val icon: ImageVector
) {
    Fridge("fridge", R.string.nav_fridge, Icons.Outlined.Kitchen),
    Household("household", R.string.nav_household, Icons.Outlined.Group),
    Scan("scan", R.string.nav_scan, Icons.Outlined.CameraAlt),
    Insights("insights", R.string.nav_insights, Icons.Outlined.Insights),
    Settings("settings", R.string.nav_settings, Icons.Outlined.Settings);

    companion object {
        val start = Fridge

        fun fromRoute(route: String?): Destination? = entries.find { it.route == route }
    }
}
