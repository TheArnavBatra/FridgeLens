package com.cs407.fridgelens.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * The palette every screen draws from. Neutral almost everywhere, one cobalt
 * accent, and one reserved red ([Warn]) for things that need the user's action.
 * Screens should reach for these names (or the Material color scheme built from
 * them), never a raw hex value.
 *
 * Every name has a light and a dark value. Which one it gives depends on
 * [AppPalette.isDark], so a screen that uses the names gets dark mode for free.
 */
object AppPalette {
    /**
     * True while the app is showing its dark look. Set by MainActivity.
     * It is Compose state, so when it flips, every screen that read a color redraws.
     */
    var isDark by mutableStateOf(false)
}

/** Returns the dark value when [AppPalette.isDark] is true, otherwise the light one. */
private fun pick(light: Long, dark: Long): Color = Color(if (AppPalette.isDark) dark else light)

// Each color below is written as pick(light, dark).
// They use get() so pick runs again every time the color is read. A plain
// "val X = pick(...)" would choose once at startup and never change.

// Page
val Backdrop get() = pick(0xFFEEF2F6, 0xFF0E1317)
val WashBlue get() = pick(0xFFDCE6F4, 0xFF14233A)
val WashMint get() = pick(0xFFE2EEE8, 0xFF122A21)
val WashLilac get() = pick(0xFFE8E5F2, 0xFF221F38)

// Surfaces
val Paper get() = pick(0xFFFFFFFF, 0xFF1A2128)      // cards, wells, fields and chips (often part see-through)
val GlassEdge get() = pick(0xBFFFFFFF, 0x1AFFFFFF)  // the thin rim around a glass card
val Shadow get() = pick(0xFF0A1317, 0xFF000000)     // card shadows and the scrim behind dialogs

// Text
val InkDeep get() = pick(0xFF0A1317, 0xFFF1F4F7)   // headings, primary button, active tab, checked controls
val OnInk get() = pick(0xFFFFFFFF, 0xFF0A1317)     // text and icons on top of InkDeep
val Ink get() = pick(0xFF1C1E21, 0xFFE3E7EB)       // body text
val Charcoal get() = pick(0xFF444950, 0xFFC2C9D0)  // secondary body text
val Steel get() = pick(0xFF5D6C7B, 0xFF9BA8B4)     // meta text, captions, labels
val Stone get() = pick(0xFF8595A4, 0xFF6F7C88)     // completed or disabled text

// Lines and soft fills
val Hairline get() = pick(0xFFCED0D4, 0xFF3A444D)      // input borders, inactive toggle track
val HairlineSoft get() = pick(0xFFDEE3E9, 0xFF2A3239)  // avatar background, disabled button
val Divider get() = pick(0x120A1317, 0x1FFFFFFF)       // row and section dividers inside cards

// Accent
val Primary get() = pick(0xFF0064E0, 0xFF5AA2FF)
val PrimaryDeep get() = pick(0xFF0457CB, 0xFF9CC6FF)
val Focus get() = pick(0xFF1876F2, 0xFF5AA2FF)

// Reserved warning, the only alarm color
val Warn get() = pick(0xFFE41E3F, 0xFFFF5C75)
val WarnText get() = pick(0xFFB3112E, 0xFFFF8FA1)
val WarnTint get() = pick(0xFFFDE8EC, 0xFF3D1820)

// Status tints
val InfoTint get() = pick(0xFFE6F0FC, 0xFF14273F)
val Attention get() = pick(0xFFF2A918, 0xFFF2B63A)
val AttentionTint get() = pick(0xFFFDF1D6, 0xFF3A2C0C)
val AttentionText get() = pick(0xFF7A4F00, 0xFFFFD98A)
val Success get() = pick(0xFF31A24C, 0xFF4CC46A)
val SuccessTint get() = pick(0xFFE7F5EA, 0xFF12301B)
val SuccessText get() = pick(0xFF1E6B31, 0xFF8FE0A3)
val NeutralTint get() = pick(0x0F0A1317, 0x1FFFFFFF)
