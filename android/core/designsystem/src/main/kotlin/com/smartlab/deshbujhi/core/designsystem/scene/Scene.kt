package com.smartlab.deshbujhi.core.designsystem.scene

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/** The width every scene is drawn for. A scene is scaled to the real width as a whole. */
const val SCENE_WIDTH = 412f

private val SKY_RADII = floatArrayOf(3.7f, 2.55f, 1.65f, 1f)
private val STARS = listOf(
    Offset(40f, 120f), Offset(96f, 62f), Offset(170f, 104f), Offset(236f, 48f),
    Offset(300f, 128f), Offset(352f, 70f), Offset(388f, 168f),
)
private val StarColor = Color(0xFFFFF0C4)
private val TREE_RADII = floatArrayOf(14f, 22f, 30f, 18f, 26f)
private const val TREE_STEP = 30f

/** A landmark ready to draw. */
class Landmark internal constructor(internal val parts: List<Pair<LandmarkRole, Path>>)

/** The landmark of a level. Levels after the last drawing reuse the drawings in order. */
@Composable
fun rememberLandmark(level: Int): Landmark = remember(level) {
    Landmark(Landmarks[(level - 1).mod(Landmarks.size)].map { it.role to PathParser().parsePathString(it.path).toPath() })
}

/**
 * A canvas measured in the units of the design: 412 wide, and as high as its height allows
 * at that scale. Everything outside its bounds is cut off.
 */
@Composable
fun SceneCanvas(modifier: Modifier = Modifier, draw: DrawScope.() -> Unit) {
    Canvas(modifier.clipToBounds()) {
        val unit = size.width / SCENE_WIDTH
        withTransform({ scale(unit, unit, Offset.Zero) }) { draw() }
    }
}

/** The height of a [SceneCanvas] in its own units. */
val DrawScope.sceneHeight: Float get() = size.height * SCENE_WIDTH / size.width

/** The sky with the rings around the sun. [ringScale] lets the rings breathe while the sun stays. */
fun DrawScope.drawSky(palette: ScenePalette, sun: Offset, radius: Float, ringScale: Float = 1f) {
    drawRect(palette.sky.first(), size = Size(SCENE_WIDTH, sceneHeight))
    SKY_RADII.forEachIndexed { index, factor ->
        val isSun = index == SKY_RADII.lastIndex
        drawCircle(palette.sky[index + 1], radius * factor * if (isSun) 1f else ringScale, sun)
    }
    if (palette.stars) STARS.forEach { drawCircle(StarColor, 2.2f, it) }
}

/** A row of round trees whose feet stand at [y], filled down to the bottom. */
fun DrawScope.drawTrees(color: Color, y: Float, phase: Int = 0) {
    var x = -4f
    var index = phase
    while (x < SCENE_WIDTH + TREE_STEP) {
        val radius = TREE_RADII[index.mod(TREE_RADII.size)]
        drawCircle(color, radius, Offset(x, y - 1f - (radius - 14f) * 0.4f))
        x += TREE_STEP
        index++
    }
    drawRect(color, Offset(0f, y), Size(SCENE_WIDTH, (sceneHeight - y).coerceAtLeast(0f)))
}

/** A soft hill across the scene, its top near [y]. */
fun DrawScope.drawHill(color: Color, y: Float) {
    drawPath(
        Path().apply {
            moveTo(0f, y)
            quadraticTo(106f, y - 12f, 213f, y)
            quadraticTo(312f, y + 11f, SCENE_WIDTH, y - 6f)
            lineTo(SCENE_WIDTH, sceneHeight)
            lineTo(0f, sceneHeight)
            close()
        },
        color,
    )
}

/** Draws [landmark] with the middle of its foot on ([x], [y]). */
fun DrawScope.drawLandmark(landmark: Landmark, palette: ScenePalette, x: Float, y: Float, scale: Float) {
    withTransform({
        translate(x, y)
        scale(scale, scale, Offset.Zero)
    }) {
        landmark.parts.forEach { (role, path) -> drawPath(path, palette.color(role)) }
    }
}

private val PalmLeaves: List<Path> = listOf(
    "M0 0Q-31.5 -9 -57.2 17.6Q-31.5 6.4 0 3.9Z",
    "M0 0Q-30.3 -33.7 -55 -13.2Q-30.3 -18.3 0 3.9Z",
    "M0 0Q-18.2 -53 -33 -37.4Q-18.2 -37.6 0 3.9Z",
    "M0 0Q19.4 -51.3 35.2 -35.2Q19.4 -35.9 0 3.9Z",
    "M0 0Q30.3 -31.9 55 -11Q30.3 -16.5 0 3.9Z",
    "M0 0Q30.3 -7.3 55 19.8Q30.3 8.1 0 3.9Z",
).map { PathParser().parsePathString(it).toPath() }

/** A palm whose trunk starts at ([x], [y]) and is 110 high at scale 1. */
fun DrawScope.drawPalm(color: Color, x: Float, y: Float, scale: Float = 1f, mirrored: Boolean = false) {
    withTransform({
        translate(x, y)
        scale(if (mirrored) -scale else scale, scale, Offset.Zero)
    }) {
        val trunk = Path().apply {
            moveTo(0f, 0f)
            quadraticTo(11f, -55f, 0f, -110f)
        }
        drawPath(trunk, color, style = Stroke(5f, cap = StrokeCap.Round))
        withTransform({ translate(0f, -110f) }) { PalmLeaves.forEach { drawPath(it, color) } }
    }
}

/** How a stop on the route line looks. */
enum class StopState { Done, Current, Coming }

/** One stop of the route line, [scale] 1 as on the home screen. */
fun DrawScope.drawStop(state: StopState, center: Offset, line: Color, ground: Color, scale: Float = 1f) {
    when (state) {
        StopState.Done -> {
            drawCircle(line, 14f * scale, center)
            drawCircle(ground, 8f * scale, center)
        }
        StopState.Current -> {
            drawCircle(line, 18f * scale, center)
            drawCircle(Color.White, 12f * scale, center)
        }
        StopState.Coming -> drawCircle(ground, 7f * scale, center)
    }
}

/**
 * The usual landscape of a page header: the sky, trees, a landmark if there is one, and a hill.
 * [horizon] is where the front hill starts.
 */
fun DrawScope.drawLandscape(
    palette: ScenePalette,
    sun: Offset,
    sunRadius: Float,
    horizon: Float,
    landmark: Landmark? = null,
    landmarkX: Float = 118f,
    landmarkScale: Float = 0.95f,
    palmX: Float? = 34f,
    palmScale: Float = 1.3f,
) {
    drawSky(palette, sun, sunRadius)
    drawTrees(palette.farGround, horizon - 62f)
    drawTrees(palette.midGround, horizon - 20f, phase = 2)
    if (landmark != null) drawLandmark(landmark, palette, landmarkX, horizon - 40f, landmarkScale)
    drawHill(palette.nearGround, horizon)
    if (palmX != null) drawPalm(palette.nearGround, palmX, horizon + 6f, palmScale, mirrored = palmX > SCENE_WIDTH / 2)
}

/** The route line that climbs one step, its upper part at [y]. It starts at the left edge, or on the upper part at [from]. */
fun DrawScope.drawRouteStep(color: Color, y: Float, from: Float? = null, to: Float = SCENE_WIDTH, width: Float = 16f, drop: Float = 36f) {
    val path = Path().apply {
        if (from == null) {
            moveTo(-width, y + drop)
            lineTo(STEP_START, y + drop)
            lineTo(STEP_START + drop, y)
        } else {
            moveTo(from, y)
        }
        lineTo(to, y)
    }
    drawPath(path, color, style = Stroke(width, join = StrokeJoin.Round))
}

private const val STEP_START = 128f
