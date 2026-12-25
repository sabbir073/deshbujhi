package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.model.DayTime
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.WeatherKind

/** The doyel dressed for the weather: a taro leaf in rain, a scarf in the cold, sunglasses in the heat. */
@Composable
fun SkyDoyel(sky: LiveSky, size: Dp, modifier: Modifier = Modifier) {
    // Thunder frightens it, whatever else the weather does.
    val pose = if (sky.kind == WeatherKind.THUNDERSTORM) MascotPose.Shocked else MascotPose.Wave
    Box(modifier.size(size)) {
        Mascot(pose, size)
        val temperature = sky.weather?.temperature
        val draw: (DrawScope.() -> Unit)? = when {
            sky.kind == WeatherKind.THUNDERSTORM -> null
            sky.kind.isWet -> { { drawTaroLeaf() } }
            sky.kind == WeatherKind.HEAT && sky.moment.time != DayTime.NIGHT -> { { drawSunglasses() } }
            sky.kind == WeatherKind.SNOW || temperature != null && temperature <= SCARF_UP_TO -> { { drawScarf() } }
            else -> null
        }
        if (draw != null) {
            Canvas(Modifier.fillMaxSize()) {
                // The paths were drawn on the home screen of the design, over a doyel of 156 at 214, 326.
                val unit = this.size.width / DRAWN_SIZE
                withTransform({
                    scale(unit, unit, Offset.Zero)
                    translate(-DRAWN_X, -DRAWN_Y)
                }) { draw() }
            }
        }
    }
}

private fun DrawScope.drawTaroLeaf() {
    drawPath(Stem, LeafDark, style = Stroke(6f, cap = StrokeCap.Round))
    drawPath(Leaf, Color(0xFF3FA98A))
    drawPath(LeafVeins, LeafDark, style = Stroke(3f, cap = StrokeCap.Round))
}

private fun DrawScope.drawScarf() {
    drawPath(ScarfRound, Color(0xFFF2765F))
    drawPath(ScarfEnd, Color(0xFFDB4A3A))
    drawLine(Gold, Offset(322f, 464f), Offset(334f, 461f), 3.4f)
}

private fun DrawScope.drawSunglasses() {
    drawLine(Ink, Offset(254f, 392f), Offset(330f, 392f), 5f)
    listOf(LeftGlass, RightGlass).forEach {
        drawPath(it, Ink)
        drawPath(it, Gold, style = Stroke(2.6f))
    }
    drawLine(Glint, Offset(261f, 396f), Offset(270f, 396f), 3.4f, StrokeCap.Round)
    drawLine(Glint, Offset(303f, 396f), Offset(312f, 396f), 3.4f, StrokeCap.Round)
}

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private const val SCARF_UP_TO = 18
private const val DRAWN_SIZE = 156f
private const val DRAWN_X = 214f
private const val DRAWN_Y = 326f
private val LeafDark = Color(0xFF1F7A66)
private val Gold = Color(0xFFFFC21F)
private val Glint = Color(0xFF8F78F5)
private val Stem = path("M246 372Q240 344 254 318")
private val Leaf = path("M252 316C234 300 236 268 268 262C314 252 360 282 390 336C344 330 296 348 264 340C246 336 240 326 252 316Z")
private val LeafVeins =
    path("M252 316Q310 292 376 326M284 304Q290 284 312 274M284 304Q296 318 300 334M322 302Q332 292 344 290M322 302Q334 314 338 330")
private val ScarfRound = path("M250 428Q292 452 334 428L336 442Q292 468 248 442Z")
private val ScarfEnd = path("M312 446L330 440L338 474L320 478Z")
private val LeftGlass = path("M254 391H288V402A15 15 0 0 1 273 417H269A15 15 0 0 1 254 402Z")
private val RightGlass = path("M296 391H330V402A15 15 0 0 1 315 417H311A15 15 0 0 1 296 402Z")
