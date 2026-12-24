package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp

/** A diamond kite in two colours with a short tail. It is as wide as [width] and a little higher. */
@Composable
fun Kite(top: Color, bottom: Color, width: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width, width * KITE_RATIO)) {
        val side = size.width
        triangle(top, Offset(side / 2, side * 0.94f), Offset(side * 0.42f, size.height), Offset(side * 0.58f, size.height))
        triangle(bottom, Offset(0f, side / 2), Offset(side, side / 2), Offset(side / 2, side))
        triangle(top, Offset(0f, side / 2), Offset(side / 2, 0f), Offset(side, side / 2))
    }
}

private fun DrawScope.triangle(color: Color, a: Offset, b: Offset, c: Offset) {
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }
    drawPath(path, color)
}

/** How high a kite is with its tail, for a width of one. */
private const val KITE_RATIO = 1.13f
