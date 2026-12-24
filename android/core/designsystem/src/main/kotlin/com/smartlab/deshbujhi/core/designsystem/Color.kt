package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The colours of design version 2, for light and dark mode.
 * [canvas] is the page and every sheet, [surface] the tiles on it, [surfaceMuted] a pressed or soft tile.
 */
@Immutable
data class DeshColors(
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val primary: Color,
    val primaryStrong: Color,
    val primarySoft: Color,
    val hero: Color,
    val goldSoft: Color,
    val coralSoft: Color,
    val successSoft: Color,
    val dangerSoft: Color,
    val infoSoft: Color,
    val gold: Color,
    val goldStrong: Color,
    val coral: Color,
    val success: Color,
    val successStrong: Color,
    val danger: Color,
    val dangerStrong: Color,
    val info: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textOnPrimary: Color,
    val textBrand: Color,
    val border: Color,
    val borderStrong: Color,
    val isDark: Boolean,
)

/** The dark ink of the drawings. It is the same in both modes. */
val Ink = Color(0xFF14103A)

/** The same ink under its older name, for the mascot. */
val MascotInk = Ink

internal val LightDeshColors = DeshColors(
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFF1EFFA),
    surfaceMuted = Color(0xFFE2DDF6),
    primary = Color(0xFF4326E8),
    primaryStrong = Color(0xFF3118B8),
    primarySoft = Color(0xFFE2DDF6),
    hero = Color(0xFF24128C),
    goldSoft = Color(0xFFFFF0C4),
    coralSoft = Color(0xFFFFE5E0),
    successSoft = Color(0xFFD9F5E7),
    dangerSoft = Color(0xFFFFE5E0),
    infoSoft = Color(0xFFE2DDF6),
    gold = Color(0xFFFFC21F),
    goldStrong = Color(0xFFE09F00),
    coral = Color(0xFFC42F1D),
    success = Color(0xFF08744A),
    successStrong = Color(0xFF08744A),
    danger = Color(0xFFC42F1D),
    dangerStrong = Color(0xFFC42F1D),
    info = Color(0xFF4326E8),
    textPrimary = Color(0xFF14103A),
    textSecondary = Color(0xFF5A5580),
    textTertiary = Color(0xFF5A5580),
    textOnPrimary = Color(0xFFFFFFFF),
    textBrand = Color(0xFF4326E8),
    border = Color(0xFFE2DDF6),
    borderStrong = Color(0xFFD3CBF4),
    isDark = false,
)

internal val DarkDeshColors = DeshColors(
    canvas = Color(0xFF0E0A2B),
    surface = Color(0xFF1D1748),
    surfaceMuted = Color(0xFF30276B),
    primary = Color(0xFF5638FF),
    primaryStrong = Color(0xFF4326E8),
    primarySoft = Color(0xFF30276B),
    hero = Color(0xFF170E57),
    goldSoft = Color(0xFF4A3A10),
    coralSoft = Color(0xFF4B211C),
    successSoft = Color(0xFF123F2E),
    dangerSoft = Color(0xFF4B211C),
    infoSoft = Color(0xFF30276B),
    gold = Color(0xFFFFC21F),
    goldStrong = Color(0xFFE09F00),
    coral = Color(0xFFFF8372),
    success = Color(0xFF3BD592),
    successStrong = Color(0xFF3BD592),
    danger = Color(0xFFFF8372),
    dangerStrong = Color(0xFFFF8372),
    info = Color(0xFFAFA2FF),
    textPrimary = Color(0xFFF5F3FF),
    textSecondary = Color(0xFFB8B2DC),
    textTertiary = Color(0xFFB8B2DC),
    textOnPrimary = Color(0xFFFFFFFF),
    textBrand = Color(0xFFAFA2FF),
    border = Color(0xFF30276B),
    borderStrong = Color(0xFF3C3284),
    isDark = true,
)

internal val LocalDeshColors = staticCompositionLocalOf { LightDeshColors }

/** Text on gold: the dark ink in both modes, as gold stays bright. */
val DeshColors.onGold: Color get() = Ink

/** The second line of text on the brand colour and on the sky. */
val DeshColors.onBrandMuted: Color get() = if (isDark) Color(0xFFDCD6FF) else Color(0xFFD3CCFF)

/** The part of a route line on the brand colour that is still ahead. */
val DeshColors.lineOnBrand: Color get() = if (isDark) Color(0xFF8D7BFF) else Color(0xFF7E6BF7)

/** Text and icons on [DeshColors.success] and [DeshColors.danger]. In dark mode those are light colours. */
val DeshColors.onStatus: Color get() = if (isDark) Ink else Color.White
