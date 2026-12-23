package com.cs407.fridgelens.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Line icons from the design kit: round caps and joins, no fill. They are
 * drawn in black and take their color from the Icon's tint.
 */
object RunwayIcons {
    val Check: ImageVector by lazy { strokeIcon("Check", 14f, 2f, "m3 7.4 2.6 2.6L11 4.5") }
    val ArrowUp: ImageVector by lazy { strokeIcon("ArrowUp", 16f, 2f, "M8 13V3M3.5 7.5 8 3l4.5 4.5") }
    val ArrowDown: ImageVector by lazy { strokeIcon("ArrowDown", 16f, 2f, "M8 3v10M3.5 8.5 8 13l4.5-4.5") }
    val ArrowFlat: ImageVector by lazy { strokeIcon("ArrowFlat", 16f, 2f, "M3 8h10") }
    val ChevronRight: ImageVector by lazy { strokeIcon("ChevronRight", 18f, 1.5f, "m7 4 5 5-5 5") }
}

private fun strokeIcon(name: String, size: Float, strokeWidth: Float, path: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = size.dp,
        defaultHeight = size.dp,
        viewportWidth = size,
        viewportHeight = size
    ).addPath(
        pathData = PathParser().parsePathString(path).toNodes(),
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()
