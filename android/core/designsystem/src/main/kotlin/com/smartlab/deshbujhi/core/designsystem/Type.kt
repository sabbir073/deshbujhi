package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// One variable font carries every weight.
private fun anek(weight: FontWeight) = Font(
    resId = R.font.anek_bangla,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val AnekBangla = FontFamily(
    anek(FontWeight.Medium),
    anek(FontWeight.SemiBold),
    anek(FontWeight.Bold),
    anek(FontWeight.ExtraBold),
)

private fun style(weight: FontWeight, size: Int, lineHeight: Int) = TextStyle(
    fontFamily = AnekBangla,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

/** The type scale of design version 2. Line heights leave room for the Bangla vowel signs. */
@Immutable
data class DeshTypography(
    /** The name of the app on the start screens. */
    val brand: TextStyle = style(FontWeight.ExtraBold, 92, 100),
    /** The result of a round. */
    val score: TextStyle = style(FontWeight.ExtraBold, 112, 120),
    val timer: TextStyle = style(FontWeight.ExtraBold, 60, 66),
    /** The level title on the home screen. */
    val hero: TextStyle = style(FontWeight.ExtraBold, 54, 60),
    /** Page headers over a scene. */
    val display: TextStyle = style(FontWeight.ExtraBold, 42, 49),
    val headline: TextStyle = style(FontWeight.Bold, 31, 38),
    val titleLarge: TextStyle = style(FontWeight.ExtraBold, 24, 30),
    val titleMedium: TextStyle = style(FontWeight.ExtraBold, 21, 27),
    val titleSmall: TextStyle = style(FontWeight.Bold, 19, 25),
    val bodyLarge: TextStyle = style(FontWeight.Medium, 17, 24),
    val bodyMedium: TextStyle = style(FontWeight.Medium, 16, 22),
    val bodySmall: TextStyle = style(FontWeight.Medium, 15, 20),
    val labelLarge: TextStyle = style(FontWeight.Bold, 20, 26),
    val labelMedium: TextStyle = style(FontWeight.SemiBold, 16, 21),
    val labelSmall: TextStyle = style(FontWeight.SemiBold, 15, 20),
    val caption: TextStyle = style(FontWeight.SemiBold, 14, 19),
    val numberXl: TextStyle = style(FontWeight.ExtraBold, 60, 66),
    val numberLarge: TextStyle = style(FontWeight.ExtraBold, 36, 42),
    val latinLabel: TextStyle = style(FontWeight.Bold, 15, 20),
)

internal val LocalDeshTypography = staticCompositionLocalOf { DeshTypography() }
