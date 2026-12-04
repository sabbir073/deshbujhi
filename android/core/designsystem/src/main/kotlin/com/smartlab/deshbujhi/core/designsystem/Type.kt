package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Baloo Da 2 ships as one variable font cut down to the two weights the design uses.
private fun baloo(weight: FontWeight) = Font(
    resId = R.font.baloo_da_2,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val BalooDa2 = FontFamily(baloo(FontWeight.Bold), baloo(FontWeight.ExtraBold))

private val HindSiliguri = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
)

private val Nunito = FontFamily(Font(R.font.nunito_bold, FontWeight.Bold))

private fun style(family: FontFamily, weight: FontWeight, size: Int, lineHeight: Int) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
)

/** The type scale of the Figma Foundations page, with the same names and sizes. */
@Immutable
data class DeshTypography(
    val display: TextStyle = style(BalooDa2, FontWeight.ExtraBold, 34, 42),
    val headline: TextStyle = style(BalooDa2, FontWeight.ExtraBold, 26, 34),
    val titleLarge: TextStyle = style(BalooDa2, FontWeight.Bold, 22, 30),
    val titleMedium: TextStyle = style(BalooDa2, FontWeight.Bold, 18, 26),
    val titleSmall: TextStyle = style(HindSiliguri, FontWeight.SemiBold, 16, 24),
    val bodyLarge: TextStyle = style(HindSiliguri, FontWeight.Normal, 16, 26),
    val bodyMedium: TextStyle = style(HindSiliguri, FontWeight.Normal, 14, 22),
    val bodySmall: TextStyle = style(HindSiliguri, FontWeight.Normal, 13, 20),
    val labelLarge: TextStyle = style(BalooDa2, FontWeight.Bold, 17, 24),
    val labelMedium: TextStyle = style(HindSiliguri, FontWeight.SemiBold, 14, 20),
    val labelSmall: TextStyle = style(HindSiliguri, FontWeight.SemiBold, 12, 16),
    val caption: TextStyle = style(HindSiliguri, FontWeight.Medium, 12, 18),
    val numberXl: TextStyle = style(BalooDa2, FontWeight.ExtraBold, 56, 60),
    val numberLarge: TextStyle = style(BalooDa2, FontWeight.ExtraBold, 32, 38),
    val latinLabel: TextStyle = style(Nunito, FontWeight.Bold, 14, 20),
)

internal val LocalDeshTypography = staticCompositionLocalOf { DeshTypography() }
