package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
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

/** The look of a special day: one main colour, the picture the team uploaded, and its mood. */
@Immutable
data class EventArt(
    val accent: Color,
    /** The picture of the day, as a path on our server. */
    val imageUrl: String?,
    /** A day of remembrance: no confetti, no cheering, no countdown. */
    val calm: Boolean,
    @DrawableRes internal val badge: Int?,
) {
    /** What lies behind small text over the picture. */
    val shade: Color get() = lerp(accent, Color.Black, SHADE_DARKNESS)

    /** Text on the main colour: white, or the dark ink on a light colour. */
    val onAccent: Color get() = if (accent.luminance() > LIGHT_ACCENT) Ink else Color.White

    val mascot: MascotPose? get() = if (calm) null else MascotPose.Wave

    companion object {
        fun of(theme: String, accent: String = "", imageUrl: String? = null): EventArt {
            val builtIn = BuiltInDay.entries.firstOrNull { it.key == theme }
            return EventArt(
                accent = parseHexColor(accent) ?: builtIn?.accent ?: DefaultAccent,
                imageUrl = imageUrl,
                calm = builtIn == BuiltInDay.Ekushe,
                badge = builtIn?.badge,
            )
        }

        /** The picture of an event badge by the badge's icon key, or null for an ordinary badge. */
        @DrawableRes
        internal fun badgeOf(icon: String): Int? = BuiltInDay.entries.firstOrNull { it.key == icon }?.badge
    }
}

/** The days that had a look of their own before the team could make any day. Their badges are already won. */
private enum class BuiltInDay(val key: String, val accent: Color, @DrawableRes val badge: Int) {
    VictoryDay("victory_day", Color(0xFF006A4E), R.drawable.event_badge_victory_day),
    Ekushe("ekushe", Color(0xFF3A3350), R.drawable.event_badge_ekushe),
    IndependenceDay("independence_day", Color(0xFFB3142E), R.drawable.event_badge_independence_day),
    Boishakh("boishakh", Color(0xFFC42F1D), R.drawable.event_badge_boishakh),
}

private val DefaultAccent = Color(0xFF4326E8)
private const val SHADE_DARKNESS = 0.55f
private const val LIGHT_ACCENT = 0.4f

/**
 * The picture of the day across a page header, darkened at the top so the text over it stays
 * readable. Until the picture is there, or when there is none, a sky in the colours of the day.
 */
@Composable
fun EventScene(art: EventArt, modifier: Modifier = Modifier, shadeAlpha: Float = 0.75f) {
    val palette = remember(art.accent) { ScenePalette.of(art.accent) }
    Box(modifier) {
        SceneCanvas(Modifier.fillMaxSize()) {
            val height = sceneHeight
            drawSky(palette, Offset(SCENE_WIDTH / 2, height * SUN_HEIGHT), SUN_RADIUS)
            drawTrees(palette.farGround, height * TREES)
            drawTrees(palette.midGround, height * TREES + TREE_ROW, phase = 2)
            drawHill(palette.nearGround, height * HILL)
        }
        if (art.imageUrl != null) RemotePicture(art.imageUrl, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to art.shade.copy(alpha = shadeAlpha), SHADE_END to art.shade.copy(alpha = 0f)),
            ),
        )
    }
}

private const val SUN_HEIGHT = 0.62f
private const val SUN_RADIUS = 96f
private const val TREES = 0.72f
private const val TREE_ROW = 34f
private const val HILL = 0.86f
private const val SHADE_END = 0.6f

/** The limited badge of a special day: its picture as a stamp, or the drawing of a built-in day. */
@Composable
fun EventBadge(art: EventArt, size: Dp, modifier: Modifier = Modifier) {
    when {
        art.imageUrl != null -> Box(modifier.size(size).clip(DayStamp).background(Color.White).padding(size * STAMP_EDGE)) {
            Box(Modifier.fillMaxSize().background(art.accent))
            RemotePicture(art.imageUrl, Modifier.fillMaxSize())
        }
        art.badge != null -> Image(painterResource(art.badge), contentDescription = null, modifier = modifier.size(size))
        else -> Medal(icon = "star", color = "gold", size = size, modifier = modifier)
    }
}

private val DayStamp = StampShape(hole = 2.dp, gap = 7.dp)
private const val STAMP_EDGE = 0.08f
