package com.cs407.fridgelens.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * System font only, semibold headings with a little negative tracking, and
 * tabular figures so numbers and dates line up. Sizes are the web scale
 * stepped down a notch for a phone.
 */
private fun style(
    size: Int,
    weight: FontWeight,
    lineHeight: TextUnit,
    letterSpacing: Float = 0f
) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight,
    letterSpacing = letterSpacing.sp,
    fontFeatureSettings = "tnum"
)

val Typography = Typography(
    // Figures (hero numbers)
    displayLarge = style(48, FontWeight.SemiBold, 48.sp, -1f),
    displayMedium = style(40, FontWeight.SemiBold, 46.sp, -0.8f),
    displaySmall = style(32, FontWeight.SemiBold, 38.sp, -0.6f),
    // Page titles
    headlineLarge = style(36, FontWeight.SemiBold, 43.sp, -0.7f),
    headlineMedium = style(32, FontWeight.SemiBold, 38.sp, -0.6f),
    headlineSmall = style(26, FontWeight.SemiBold, 32.sp, -0.5f),
    // Card and section titles
    titleLarge = style(22, FontWeight.SemiBold, 29.sp, -0.4f),
    titleMedium = style(16, FontWeight.SemiBold, 24.sp, -0.16f),
    titleSmall = style(14, FontWeight.Bold, 20.sp, -0.14f),
    // Body
    bodyLarge = style(16, FontWeight.Normal, 24.sp, -0.16f),
    bodyMedium = style(15, FontWeight.Normal, 22.sp),
    bodySmall = style(14, FontWeight.Normal, 20.sp),
    // Buttons, badges, captions
    labelLarge = style(14, FontWeight.Bold, 20.sp, -0.14f),
    labelMedium = style(12, FontWeight.Bold, 16.sp, 0.24f),
    labelSmall = style(12, FontWeight.Normal, 16.sp)
)
