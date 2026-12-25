package com.smartlab.deshbujhi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme

/**
 * Holds the whole app. Its scenes are drawn for a phone, so on a tablet or a phone held sideways
 * the app stands in a column in the middle, with the colour of the sky on both sides.
 */
@Composable
internal fun AppFrame(content: @Composable () -> Unit) {
    val colors = DeshTheme.colors
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.canvas), contentAlignment = Alignment.TopCenter) {
        val column = columnWidth(maxWidth)
        val beside = (maxWidth - column) / 2
        if (beside > 0.dp && !colors.isDark) Box(Modifier.fillMaxSize().background(SideSky))
        // The margins keep clear of the camera and the buttons at the sides, when they are wide enough.
        val sides = if (beside >= CLEAR_MARGIN) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)) else Modifier
        Box(sides.width(column).fillMaxHeight().background(colors.canvas)) { content() }
    }
}

/** How wide the app is on a screen of [screen]. */
internal fun columnWidth(screen: Dp): Dp = minOf(screen, MAX_WIDTH)

private val MAX_WIDTH = 600.dp
private val CLEAR_MARGIN = 48.dp

// White and dark status bar icons can both be read on it, and the screens use both.
private val SideSky = Color(0xFF8A72FA)
