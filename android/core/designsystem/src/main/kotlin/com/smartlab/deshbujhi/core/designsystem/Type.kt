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
private fun noto(weight: FontWeight) = Font(
    resId = R.font.noto_serif_bengali,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val NotoSerifBengali = FontFamily(
    noto(FontWeight.Normal),
    noto(FontWeight.Medium),
    noto(FontWeight.SemiBold),
    noto(FontWeight.Bold),
)

private fun style(weight: FontWeight, size: Int, lineHeight: Int) = TextStyle(
    fontFamily = NotoSerifBengali,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

/**
 * The type scale. Neighbouring steps differ little, so a title, a button and a number on one page
 * look like one family. Line heights leave room for the Bangla vowel signs.
 */
@Immutable
data class DeshTypography(
    /** The name of the app on the start screens. */
    val brand: TextStyle = style(FontWeight.Bold, 44, 58),
    /** The result of a round. */
    val score: TextStyle = style(FontWeight.Bold, 56, 74),
    val timer: TextStyle = style(FontWeight.Bold, 32, 42),
    /** The level title on the home screen. */
    val hero: TextStyle = style(FontWeight.Bold, 27, 36),
    /** Page headers over a scene. */
    val display: TextStyle = style(FontWeight.Bold, 23, 31),
    val headline: TextStyle = style(FontWeight.SemiBold, 20, 28),
    val titleLarge: TextStyle = style(FontWeight.SemiBold, 18, 25),
    val titleMedium: TextStyle = style(FontWeight.SemiBold, 16, 23),
    val titleSmall: TextStyle = style(FontWeight.SemiBold, 15, 21),
    val bodyLarge: TextStyle = style(FontWeight.Normal, 15, 22),
    val bodyMedium: TextStyle = style(FontWeight.Normal, 14, 20),
    val bodySmall: TextStyle = style(FontWeight.Normal, 13, 19),
    val labelLarge: TextStyle = style(FontWeight.SemiBold, 15, 21),
    val labelMedium: TextStyle = style(FontWeight.Medium, 14, 20),
    val labelSmall: TextStyle = style(FontWeight.Medium, 13, 18),
    val caption: TextStyle = style(FontWeight.Medium, 12, 17),
    val numberXl: TextStyle = style(FontWeight.Bold, 32, 42),
    val numberLarge: TextStyle = style(FontWeight.SemiBold, 22, 30),
    val latinLabel: TextStyle = style(FontWeight.Medium, 13, 18),
)

internal val LocalDeshTypography = staticCompositionLocalOf { DeshTypography() }
