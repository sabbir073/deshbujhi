package com.smartlab.deshbujhi.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.LightMap
import com.smartlab.deshbujhi.core.model.LightState
import kotlin.math.roundToInt

internal val FullLight = Color(0xFFFFD24A)
private val BorderInk = Color(0xFF0B0730)
private val Unlit = Color(0xFF3A2C92)

/** From dark to fully lit. The colours blend in between, so a small step can be seen. */
internal val LightStops = listOf(
    0f to Color(0xFF221A66),
    0.1f to Color(0xFF4D349A),
    0.4f to Color(0xFFA3557A),
    0.75f to Color(0xFFEE8F4E),
    1f to FullLight,
)

internal fun lightColor(state: LightState?): Color {
    if (state == null) return LightStops.first().second
    if (state.lights > 0) return FullLight
    val at = LightStops.indexOfLast { it.first <= state.progress }.coerceIn(0, LightStops.size - 2)
    val (from, fromColor) = LightStops[at]
    val (to, toColor) = LightStops[at + 1]
    return lerp(fromColor, toColor, ((state.progress - from) / (to - from)).coerceIn(0f, 1f))
}

/** A name or a number that stands over a district. */
internal class MapTag(val text: String, val district: DistrictShape, val gold: Boolean)

/** How the map is drawn for the pane it stands in. */
internal class MapLook(
    /** Every district in one colour, for choosing the first one. */
    val plain: Boolean = false,
    val marked: DistrictShape? = null,
    /** The player's own district while another one is marked. */
    val faint: DistrictShape? = null,
    val tag: MapTag? = null,
    /** On a national day the districts that gave light have a white edge. */
    val litToday: Boolean = false,
    /** Rings that grow from the marked district, 0 to 1. */
    val rings: () -> Float = { 0f },
    /** The marked district as it is on the way to its new light. */
    val markedState: (() -> LightState?)? = null,
)

/** The map of the 64 districts. A tap picks a district, two fingers zoom in up to three times. */
@Composable
internal fun LightMapPicture(
    shapes: List<DistrictShape>,
    map: LightMap,
    look: MapLook,
    description: String,
    onTap: (DistrictShape?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val badge = DeshTheme.typography.caption.copy(color = Ink, fontSize = 11.sp, lineHeight = 13.sp)
    val badges = shapes.mapNotNull { shape ->
        map.districts[shape.id]?.state?.lights?.takeIf { it > 1 && !look.plain }?.let { shape to localDigits(it) }
    }
    val currentTap by rememberUpdatedState(onTap)
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier.clipToBounds()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val fit = minOf(width / MAP_WIDTH, height / MAP_HEIGHT)
        val corner = Offset((width - MAP_WIDTH * fit) / 2, (height - MAP_HEIGHT * fit) / 2)
        val reach = with(LocalDensity.current) { TOUCH_REACH.toPx() }

        // Where a point of the sheet is on the screen, and the way back.
        fun toScreen(point: Offset) = corner * zoom + pan + point * (fit * zoom)
        fun toSheet(point: Offset) = (point - corner * zoom - pan) / (fit * zoom)

        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = description }
                .pointerInput(shapes, width, height) {
                    detectTransformGestures { centroid, move, by, _ ->
                        val next = (zoom * by).coerceIn(1f, MAX_ZOOM)
                        val moved = centroid - (centroid - pan) * (next / zoom) + move
                        // The picture never leaves the edges of its frame.
                        pan = Offset(
                            moved.x.coerceIn(width * (1 - next), 0f),
                            moved.y.coerceIn(height * (1 - next), 0f),
                        )
                        zoom = next
                    }
                }
                .pointerInput(shapes, width, height) {
                    detectTapGestures { currentTap(shapes.at(toSheet(it), reach / (fit * zoom))) }
                },
        ) {
            withTransform({
                translate(corner.x * zoom + pan.x, corner.y * zoom + pan.y)
                scale(fit * zoom, fit * zoom, Offset.Zero)
            }) {
                drawDistricts(shapes, map, look)
                badges.forEach { (shape, number) -> drawBadge(measurer, badge, number, shape.label) }
            }
        }
        look.tag?.let { Tag(it, toScreen(it.district.label), width) }
    }
}

private fun DrawScope.drawDistricts(shapes: List<DistrictShape>, map: LightMap, look: MapLook) {
    fun stateOf(shape: DistrictShape) =
        if (shape === look.marked && look.markedState != null) look.markedState.invoke() else map.districts[shape.id]?.state

    shapes.forEach { drawPath(it.path, if (look.plain) Unlit else lightColor(stateOf(it))) }
    shapes.forEach { drawPath(it.path, BorderInk, style = Stroke(1.1f, join = StrokeJoin.Round)) }
    if (look.litToday) {
        shapes.filter { map.districts[it.id]?.litToday == true }.forEach { drawEdge(it.path, Color.White, 1.5f) }
    }
    if (!look.plain) {
        shapes.forEach { shape ->
            val state = stateOf(shape)
            if (state != null && state.lights > 0) drawNextLight(shape, state.progress)
        }
    }
    look.faint?.let { drawEdge(it.path, Color.White.copy(alpha = 0.5f), 2f) }
    look.marked?.let { drawEdge(it.path, Color.White, 3f) }

    val rings = look.rings()
    if (look.marked != null && rings > 0f) {
        repeat(RINGS) { index ->
            val radius = (RING_START + index * RING_GAP) * rings
            drawCircle(FullLight.copy(alpha = RING_ALPHA / (index + 1)), radius, look.marked.label, style = Stroke(RING_WIDTH - index))
        }
    }
}

private fun DrawScope.drawEdge(path: Path, color: Color, width: Float) =
    drawPath(path, color, style = Stroke(width, join = StrokeJoin.Round))

/** The next light of a fully lit district: a white line that grows along its border. */
private fun DrawScope.drawNextLight(shape: DistrictShape, progress: Float) {
    if (progress <= 0f) return
    val measure = PathMeasure().apply { setPath(shape.coast, forceClosed = true) }
    val part = Path()
    measure.getSegment(0f, measure.length * progress, part, startWithMoveTo = true)
    drawPath(part, Color.White, style = Stroke(NEXT_LIGHT_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawBadge(measurer: TextMeasurer, style: TextStyle, number: String, at: Offset) {
    // The sheet has its own scale, so the size of the text is taken back out of the density.
    val text = measurer.measure(number, style)
    val scale = BADGE_TEXT / text.size.height
    drawCircle(Color.White, BADGE_RADIUS, at)
    withTransform({
        translate(at.x - text.size.width * scale / 2, at.y - text.size.height * scale / 2)
        scale(scale, scale, Offset.Zero)
    }) { drawText(text) }
}

/** A pill whose foot points at [at]; it stays inside the frame. */
@Composable
private fun Tag(tag: MapTag, at: Offset, frameWidth: Float) {
    Box(
        Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(placeable.width, placeable.height) {
                    val x = (at.x - placeable.width / 2).coerceIn(0f, (frameWidth - placeable.width).coerceAtLeast(0f))
                    val y = (at.y - placeable.height - TAG_LIFT.toPx()).coerceAtLeast(0f)
                    placeable.place(IntOffset(x.roundToInt(), y.roundToInt()))
                }
            }
            .background(if (tag.gold) FullLight else Color.White, Radius.full)
            .padding(horizontal = 16.dp, vertical = 5.dp),
    ) {
        Text(tag.text, style = DeshTheme.typography.titleSmall, color = Ink, maxLines = 1)
    }
}

private const val MAX_ZOOM = 3f
private val TOUCH_REACH = 16.dp
private val TAG_LIFT = 18.dp
private const val NEXT_LIGHT_WIDTH = 4f
private const val BADGE_RADIUS = 7f
private const val BADGE_TEXT = 13f
private const val RINGS = 2
private const val RING_START = 42f
private const val RING_GAP = 15f
private const val RING_WIDTH = 3f
private const val RING_ALPHA = 0.7f
