package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Rect
import com.smartlab.deshbujhi.core.model.WeatherKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The weather as a small sign on a 24 by 24 grid. The words for it are left to the caller. */
@Composable
internal fun WeatherGlyph(kind: WeatherKind, night: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        scale(size.width / GRID, pivot = Offset.Zero) {
            when (kind) {
                WeatherKind.CLEAR -> if (night) moon(color) else sun(Offset(12f, 12f), 5f, color)
                WeatherKind.HEAT -> sun(Offset(12f, 12f), 5f, color)
                WeatherKind.PARTLY_CLOUDY -> {
                    if (!night) sun(Offset(15.5f, 8f), 3.4f, color)
                    cloud(color, down = 3f)
                }
                WeatherKind.CLOUDY -> cloud(color, down = 1f)
                WeatherKind.FOG -> listOf(6f, 10f, 14f, 18f).forEachIndexed { row, y ->
                    val inset = if (row % 2 == 0) 5f else 3f
                    line(color, Offset(inset, y), Offset(GRID - inset, y))
                }
                WeatherKind.DRIZZLE -> rain(color, 12f)
                WeatherKind.RAIN -> rain(color, 9f, 15f)
                WeatherKind.HEAVY_RAIN -> rain(color, 7f, 12f, 17f)
                WeatherKind.SNOW -> {
                    cloud(color, down = -3f)
                    drawCircle(color, FLAKE, Offset(7f, 18.4f))
                    drawCircle(color, FLAKE, Offset(12f, 21.2f))
                    drawCircle(color, FLAKE, Offset(17f, 18.4f))
                }
                WeatherKind.THUNDERSTORM -> {
                    cloud(color, down = -3f)
                    drawPath(Bolt, color)
                }
                WeatherKind.STORM_WIND, WeatherKind.WINDY -> {
                    line(color, Offset(3f, 8f), Offset(17f, 8f))
                    line(color, Offset(6f, 12.5f), Offset(21f, 12.5f))
                    line(color, Offset(3f, 17f), Offset(14f, 17f))
                }
                WeatherKind.COLD_WAVE -> repeat(3) { arm ->
                    val reach = ray(arm * PI / 3 + PI / 2) * 8.5f
                    line(color, Offset(12f, 12f) - reach, Offset(12f, 12f) + reach)
                }
            }
        }
    }
}

private fun ray(angle: Double) = Offset(cos(angle).toFloat(), sin(angle).toFloat())

private fun DrawScope.line(color: Color, from: Offset, to: Offset) = drawLine(color, from, to, STROKE, StrokeCap.Round)

private fun DrawScope.sun(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
    repeat(RAYS) {
        val way = ray(it * 2 * PI / RAYS)
        line(color, center + way * (radius + 2.6f), center + way * (radius + 4.2f))
    }
}

private fun DrawScope.moon(color: Color) = drawPath(Moon, color)

private fun DrawScope.cloud(color: Color, down: Float) {
    drawCircle(color, 4f, Offset(7f, 13f + down))
    drawCircle(color, 5.2f, Offset(12.5f, 10.5f + down))
    drawCircle(color, 3.6f, Offset(17.4f, 13.4f + down))
    drawRoundRect(color, Offset(4f, 11.5f + down), Size(16f, 5.5f), CornerRadius(2.7f))
}

private fun DrawScope.rain(color: Color, vararg drops: Float) {
    cloud(color, down = -3f)
    drops.forEach { line(color, Offset(it + 0.8f, 17.5f), Offset(it - 0.8f, 21.5f)) }
}

private val Moon = Path.combine(
    PathOperation.Difference,
    Path().apply { addOval(Rect(Offset(12f, 12f), 8f)) },
    Path().apply { addOval(Rect(Offset(16f, 9f), 7f)) },
)

private val Bolt = Path().apply {
    moveTo(13f, 14.5f)
    lineTo(8.5f, 19f)
    lineTo(11.5f, 19f)
    lineTo(10.5f, 23f)
    lineTo(15.5f, 17.8f)
    lineTo(12.4f, 17.8f)
    close()
}

private const val GRID = 24f
private const val STROKE = 2f
private const val RAYS = 8
private const val FLAKE = 1.5f
