package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.R
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.drawHill
import com.smartlab.deshbujhi.core.designsystem.scene.drawSky
import com.smartlab.deshbujhi.core.designsystem.scene.drawTrees
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.model.Event
import kotlin.math.roundToInt

/**
 * The look of a special day, all of it set by the team: the main colour, the picture with the point
 * that must stay in view, a picture that stands in front of it, and the mood.
 */
@Immutable
data class EventArt(
    val accent: Color,
    /** The picture of the day, as a path on our server. */
    val imageUrl: String?,
    /** A day of remembrance: no confetti, no cheering, no sound, no countdown and no doyel. */
    val calm: Boolean,
    /** The see-through picture at the bottom right, in place of the doyel. */
    val frontImageUrl: String? = null,
    val focus: FocusPoint = FocusPoint.Middle,
    /** True when the picture is light and takes dark text. */
    val darkText: Boolean = false,
    /** What lies behind the text over the picture. Always readable under [onImage]. */
    val shade: Color = readableShade(null, accent, darkText),
    @DrawableRes internal val badge: Int? = null,
) {
    /** Text over the picture. */
    val onImage: Color get() = if (darkText) Ink else Color.White

    /** Text on the main colour: white, or the dark ink where white would be hard to read. */
    val onAccent: Color get() = if (contrast(Color.White, accent) < READABLE) Ink else Color.White

    /** The doyel of the scene. The front picture takes its place, and a calm day goes without. */
    val mascot: MascotPose? get() = if (calm || frontImageUrl != null) null else MascotPose.Wave

    companion object {
        fun of(event: Event): EventArt {
            val builtIn = BuiltInDay.entries.firstOrNull { it.key == event.theme }
            val accent = parseHexColor(event.accent) ?: builtIn?.accent ?: DefaultAccent
            // Without a picture the sky in the colours of the day is drawn, and that one is dark.
            val darkText = event.textOnImage == TEXT_DARK && event.imageUrl != null
            return EventArt(
                accent = accent,
                imageUrl = event.imageUrl,
                // A server that does not send the mood yet has one calm day.
                calm = event.mood?.let { it == MOOD_CALM } ?: (builtIn == BuiltInDay.Ekushe),
                frontImageUrl = event.frontImageUrl,
                focus = FocusPoint(event.focusX.coerceIn(0f, 1f), event.focusY.coerceIn(0f, 1f)),
                darkText = darkText,
                shade = readableShade(parseHexColor(event.shadeColor), accent, darkText),
                badge = builtIn?.badge,
            )
        }

        /** The picture of an event badge by the badge's icon key, or null for an ordinary badge. */
        @DrawableRes
        internal fun badgeOf(icon: String): Int? = BuiltInDay.entries.firstOrNull { it.key == icon }?.badge
    }
}

/** True on the screens of a calm day. The doyel stays away from them. */
val LocalCalmDay = staticCompositionLocalOf { false }

/** The point of a picture, from 0 to 1 on both sides, that stays in view when the picture is cropped. */
@Immutable
data class FocusPoint(val x: Float, val y: Float) : Alignment {
    // As near to the middle as the picture allows without leaving a gap at an edge.
    override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection) =
        IntOffset(place(x, size.width, space.width), place(y, size.height, space.height))

    private fun place(at: Float, size: Int, space: Int): Int {
        val room = space - size
        return (space / 2f - at * size).roundToInt().coerceIn(minOf(room, 0), maxOf(room, 0))
    }

    companion object {
        val Middle = FocusPoint(0.5f, 0.5f)
    }
}

/** The contrast of two colours as WCAG counts it, from 1 to 21. */
internal fun contrast(one: Color, other: Color): Float {
    val a = one.luminance() + 0.05f
    val b = other.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b)
}

/** The shade the team chose, or one made of the main colour, moved on until the text over it can be read. */
internal fun readableShade(chosen: Color?, accent: Color, darkText: Boolean): Color {
    val text = if (darkText) Ink else Color.White
    val away = if (darkText) Color.White else Color.Black
    var shade = chosen ?: lerp(accent, away, if (darkText) SHADE_LIGHTNESS else SHADE_DARKNESS)
    repeat(SHADE_STEPS) {
        if (contrast(text, shade) >= READABLE) return shade
        shade = lerp(shade, away, SHADE_STEP)
    }
    return away
}

private const val MOOD_CALM = "calm"
private const val TEXT_DARK = "dark"

/** The least contrast WCAG asks of ordinary text. */
private const val READABLE = 4.5f

/** The days that had a look of their own before the team could make any day. Their badges are already won. */
private enum class BuiltInDay(val key: String, val accent: Color, @DrawableRes val badge: Int) {
    VictoryDay("victory_day", Color(0xFF006A4E), R.drawable.event_badge_victory_day),
    Ekushe("ekushe", Color(0xFF3A3350), R.drawable.event_badge_ekushe),
    IndependenceDay("independence_day", Color(0xFFB3142E), R.drawable.event_badge_independence_day),
    Boishakh("boishakh", Color(0xFFC42F1D), R.drawable.event_badge_boishakh),
}

private val DefaultAccent = Color(0xFF4326E8)
private const val SHADE_DARKNESS = 0.55f
private const val SHADE_LIGHTNESS = 0.85f
private const val SHADE_STEP = 0.15f
private const val SHADE_STEPS = 12

/**
 * The picture of the day across a page header, cropped around its focus point and shaded at the top
 * so the text over it stays readable. Until the picture is there, or when there is none, a sky in the
 * colours of the day.
 */
@Composable
fun EventScene(
    art: EventArt,
    modifier: Modifier = Modifier,
    shadeAlpha: Float = if (art.darkText) LIGHT_SHADE else DARK_SHADE,
    /** How far down the shade keeps its full strength, for a header with small text. */
    shadeHold: Float = 0f,
) {
    val palette = remember(art.accent) { ScenePalette.of(art.accent) }
    Box(modifier) {
        SceneCanvas(Modifier.fillMaxSize()) {
            val height = sceneHeight
            drawSky(palette, Offset(SCENE_WIDTH / 2, height * SUN_HEIGHT), SUN_RADIUS)
            drawTrees(palette.farGround, height * TREES)
            drawTrees(palette.midGround, height * TREES + TREE_ROW, phase = 2)
            drawHill(palette.nearGround, height * HILL)
        }
        if (art.imageUrl != null) RemotePicture(art.imageUrl, Modifier.fillMaxSize(), art.focus)
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val full = art.shade.copy(alpha = shadeAlpha)
                drawRect(
                    Brush.verticalGradient(
                        0f to full,
                        shadeHold to full,
                        1f to art.shade.copy(alpha = 0f),
                        endY = size.width * SHADE_END / SCENE_WIDTH,
                    ),
                )
            },
        )
    }
}

/** The picture that stands on the scene at the bottom right. It is decoration: screen readers skip it. */
@Composable
fun BoxScope.EventFront(art: EventArt, bottom: Dp, modifier: Modifier = Modifier, height: Dp = FRONT_HEIGHT) {
    val picture = art.frontImageUrl ?: return
    RemotePicture(
        picture,
        modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = bottom).size(FRONT_WIDTH, height),
        Alignment.BottomEnd,
        ContentScale.Fit,
    )
}

val FRONT_HEIGHT = 136.dp
private val FRONT_WIDTH = 150.dp
private const val DARK_SHADE = 0.75f
private const val LIGHT_SHADE = 0.6f

private const val SUN_HEIGHT = 0.62f
private const val SUN_RADIUS = 96f
private const val TREES = 0.72f
private const val TREE_ROW = 34f
private const val HILL = 0.86f

/** Where the shade has faded out, on the 412 wide frame of the design. */
private const val SHADE_END = 300f

/** The limited badge of a special day: its picture as a stamp, or the drawing of a built-in day. */
@Composable
fun EventBadge(art: EventArt, size: Dp, modifier: Modifier = Modifier) {
    when {
        art.imageUrl != null -> Box(modifier.size(size).clip(DayStamp).background(Color.White).padding(size * STAMP_EDGE)) {
            Box(Modifier.fillMaxSize().background(art.accent))
            RemotePicture(art.imageUrl, Modifier.fillMaxSize(), art.focus)
        }
        art.badge != null -> Image(painterResource(art.badge), contentDescription = null, modifier = modifier.size(size))
        else -> Medal(icon = "star", color = "gold", size = size, modifier = modifier)
    }
}

private val DayStamp = StampShape(hole = 2.dp, gap = 7.dp)
private const val STAMP_EDGE = 0.08f
