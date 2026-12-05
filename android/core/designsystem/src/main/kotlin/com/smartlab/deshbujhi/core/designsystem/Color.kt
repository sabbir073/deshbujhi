package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The "Color" variable collection of the Figma file, with its Light and Dark modes.
 * Names follow the Figma variables (bg/canvas becomes [canvas], accent/gold becomes [gold]).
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

/** Dark ink used on gold surfaces in both modes. */
val MascotInk = Color(0xFF23204A)

internal val LightDeshColors = DeshColors(
    canvas = Color(0xFFF5F3FF),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEEEBFB),
    primary = Color(0xFF5B3DF5),
    primaryStrong = Color(0xFF3B24B8),
    primarySoft = Color(0xFFECE8FF),
    hero = Color(0xFF2A1B7A),
    goldSoft = Color(0xFFFFF4D6),
    coralSoft = Color(0xFFFFE7E3),
    successSoft = Color(0xFFDDF7EA),
    dangerSoft = Color(0xFFFDE4E8),
    infoSoft = Color(0xFFE0F2FF),
    gold = Color(0xFFFFC233),
    goldStrong = Color(0xFFDE9A00),
    coral = Color(0xFFFF6B5B),
    success = Color(0xFF1FB874),
    successStrong = Color(0xFF12925A),
    danger = Color(0xFFF0435A),
    dangerStrong = Color(0xFFC42036),
    info = Color(0xFF2FA8F5),
    textPrimary = Color(0xFF1B1640),
    textSecondary = Color(0xFF5E5A7A),
    textTertiary = Color(0xFF9A97B0),
    textOnPrimary = Color(0xFFFFFFFF),
    textBrand = Color(0xFF4B32D6),
    border = Color(0xFFE6E2F5),
    borderStrong = Color(0xFFCFC9EA),
    isDark = false,
)

internal val DarkDeshColors = DeshColors(
    canvas = Color(0xFF120F2A),
    surface = Color(0xFF1D1940),
    surfaceMuted = Color(0xFF2A2557),
    primary = Color(0xFF7C62FF),
    primaryStrong = Color(0xFF4B32D6),
    primarySoft = Color(0xFF2E2670),
    hero = Color(0xFF231A63),
    goldSoft = Color(0xFF4A3A10),
    coralSoft = Color(0xFF4A221D),
    successSoft = Color(0xFF123D2B),
    dangerSoft = Color(0xFF4A1822),
    infoSoft = Color(0xFF11334D),
    gold = Color(0xFFFFC94D),
    goldStrong = Color(0xFFC98A00),
    coral = Color(0xFFFF8070),
    success = Color(0xFF2FCB86),
    successStrong = Color(0xFF1B8A57),
    danger = Color(0xFFFF5C70),
    dangerStrong = Color(0xFFB52034),
    info = Color(0xFF4DB5F7),
    textPrimary = Color(0xFFF4F2FF),
    textSecondary = Color(0xFFBDB8DC),
    textTertiary = Color(0xFF7F7AA3),
    textOnPrimary = Color(0xFFFFFFFF),
    textBrand = Color(0xFFB3A4FF),
    border = Color(0xFF332D66),
    borderStrong = Color(0xFF4A4385),
    isDark = true,
)

internal val LocalDeshColors = staticCompositionLocalOf { LightDeshColors }

/** Text on gold buttons and gold nodes: the light-mode ink in both modes, as gold stays bright. */
val DeshColors.onGold: Color get() = Color(0xFF1B1640)
