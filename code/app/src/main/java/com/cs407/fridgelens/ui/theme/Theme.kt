package com.cs407.fridgelens.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

/**
 * Mapped onto the Material color roles so stock components (text fields,
 * switches, dialogs, date picker) pick up the look without extra work:
 * ink buttons and checked controls, paper surfaces, one reserved red.
 */
private fun runwayColorScheme(dark: Boolean): ColorScheme {
    // The names below already give their dark values when dark is on, so one mapping serves both.
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = InkDeep,
        onPrimary = OnInk,
        primaryContainer = InfoTint,
        onPrimaryContainer = PrimaryDeep,
        secondary = Charcoal,
        onSecondary = OnInk,
        secondaryContainer = HairlineSoft,
        onSecondaryContainer = Charcoal,
        tertiary = Primary,
        onTertiary = OnInk,
        tertiaryContainer = AttentionTint,
        onTertiaryContainer = AttentionText,
        error = Warn,
        onError = OnInk,
        errorContainer = WarnTint,
        onErrorContainer = WarnText,
        background = Backdrop,
        onBackground = Ink,
        surface = Paper,
        onSurface = Ink,
        surfaceVariant = Paper,
        onSurfaceVariant = Steel,
        surfaceTint = Paper,
        inverseSurface = InkDeep,
        inverseOnSurface = OnInk,
        inversePrimary = Focus,
        outline = Hairline,
        outlineVariant = Divider,
        scrim = Shadow,
        surfaceBright = Paper,
        surfaceDim = HairlineSoft,
        surfaceContainerLowest = Paper,
        surfaceContainerLow = Paper,
        surfaceContainer = Paper,
        surfaceContainerHigh = Paper,
        surfaceContainerHighest = HairlineSoft
    )
}

/** Cards are 24dp, wells 16dp, inputs 8dp; chips, badges and buttons are pills. */
private val RunwayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = CircleShape,
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** Light or dark, following [AppPalette.isDark]. There is no dynamic-color variant. */
@Composable
fun FridgeLensTheme(content: @Composable () -> Unit) {
    val dark = AppPalette.isDark
    MaterialTheme(
        colorScheme = remember(dark) { runwayColorScheme(dark) },
        typography = Typography,
        shapes = RunwayShapes
    ) {
        // Text with no color of its own is drawn outside any Material surface, where the
        // default is black. That suits the light look as it is; the dark look needs light text.
        val textColor = if (dark) Ink else LocalContentColor.current
        CompositionLocalProvider(LocalContentColor provides textColor, content = content)
    }
}
