package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** The app theme. Screens read colours and type from [DeshTheme], not from MaterialTheme. */
@Composable
fun DeshTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkDeshColors else LightDeshColors
    val typography = DeshTypography()

    CompositionLocalProvider(
        LocalDeshColors provides colors,
        LocalDeshTypography provides typography,
    ) {
        // Material components (sheets, dialogs, ripples) pick up the same palette.
        MaterialTheme(
            colorScheme = colors.toMaterial(),
            typography = typography.toMaterial(),
            shapes = Shapes(
                extraSmall = Radius.sm,
                small = Radius.sm,
                medium = Radius.md,
                large = Radius.lg,
                extraLarge = Radius.xl,
            ),
            content = content,
        )
    }
}

object DeshTheme {
    val colors: DeshColors
        @Composable @ReadOnlyComposable get() = LocalDeshColors.current

    val typography: DeshTypography
        @Composable @ReadOnlyComposable get() = LocalDeshTypography.current
}

private fun DeshColors.toMaterial(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = textOnPrimary,
        primaryContainer = primarySoft,
        onPrimaryContainer = textBrand,
        secondary = gold,
        onSecondary = MascotInk,
        secondaryContainer = goldSoft,
        onSecondaryContainer = textPrimary,
        tertiary = success,
        onTertiary = textOnPrimary,
        background = canvas,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = textSecondary,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceMuted,
        surfaceContainerHighest = surfaceMuted,
        error = danger,
        onError = textOnPrimary,
        errorContainer = dangerSoft,
        onErrorContainer = dangerStrong,
        outline = borderStrong,
        outlineVariant = border,
    )
}

private fun DeshTypography.toMaterial() = Typography(
    displaySmall = display,
    headlineMedium = headline,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall,
)
