package com.cs407.fridgelens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.cs407.fridgelens.ui.theme.Backdrop
import com.cs407.fridgelens.ui.theme.WashBlue
import com.cs407.fridgelens.ui.theme.WashLilac
import com.cs407.fridgelens.ui.theme.WashMint

/**
 * The page behind every screen: a pale cool grey (near black in dark mode) with three soft color washes
 * (blue top-left, mint top-right, lilac bottom). Cards float over it as glass.
 * Nothing else in the app uses a gradient.
 */
@Composable
fun RunwayBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Backdrop)
            .drawBehind {
                wash(WashBlue, centerX = 0.08f, centerY = 0f, radiusX = 0.55f, radiusY = 0.45f)
                wash(WashMint, centerX = 0.96f, centerY = 0.12f, radiusX = 0.45f, radiusY = 0.40f)
                wash(WashLilac, centerX = 0.70f, centerY = 1f, radiusX = 0.55f, radiusY = 0.45f)
            },
        content = content
    )
}

/** One elliptical wash; positions and radii are fractions of the screen, fading out by 70%. */
private fun DrawScope.wash(
    color: Color,
    centerX: Float,
    centerY: Float,
    radiusX: Float,
    radiusY: Float
) {
    val center = Offset(size.width * centerX, size.height * centerY)
    val radius = size.width * radiusX
    // A circle squashed vertically gives the ellipse.
    withTransform({ scale(scaleX = 1f, scaleY = size.height * radiusY / radius, pivot = center) }) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to color,
                0.7f to color.copy(alpha = 0f),
                1f to color.copy(alpha = 0f),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}
