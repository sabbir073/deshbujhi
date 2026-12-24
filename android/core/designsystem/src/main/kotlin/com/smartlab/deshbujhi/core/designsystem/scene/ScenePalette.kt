package com.smartlab.deshbujhi.core.designsystem.scene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink

/** The colours of a scene at one time of the day. */
@Immutable
data class ScenePalette(
    /** The sky, then its rings from the widest to the sun itself. */
    val sky: List<Color>,
    val farGround: Color,
    val midGround: Color,
    val nearGround: Color,
    val wall: Color,
    val secondWall: Color,
    val light: Color,
    val stars: Boolean = false,
) {
    /** A hole in a landmark shows the ring of the sun behind it. */
    internal fun color(role: LandmarkRole): Color = when (role) {
        LandmarkRole.Wall -> wall
        LandmarkRole.SecondWall -> secondWall
        LandmarkRole.Detail -> nearGround
        LandmarkRole.Light -> light
        LandmarkRole.Cutout -> sky[SUN - 1]
    }

    companion object {
        internal const val SUN = 4

        val Dusk = ScenePalette(
            sky = listOf(Color(0xFF24128C), Color(0xFF4326E8), Color(0xFF7D49F2), Color(0xFFF2765F), Color(0xFFFFC21F)),
            farGround = Color(0xFF5A2BC4),
            midGround = Color(0xFF2C148F),
            nearGround = Ink,
            wall = Color(0xFF2C148F),
            secondWall = Color(0xFF43209F),
            light = Color(0xFFFFD98A),
        )
        val Day = Dusk.copy(
            sky = listOf(Color(0xFF3A20D6), Color(0xFF5A3FF2), Color(0xFF8A72FA), Color(0xFFFFB48F), Color(0xFFFFC21F)),
            farGround = Color(0xFF6A3FD8),
        )
        val Dawn = Dusk.copy(
            sky = listOf(Color(0xFF4326E8), Color(0xFF7657F7), Color(0xFFB08DFB), Color(0xFFFFC79B), Color(0xFFFFC21F)),
            farGround = Color(0xFF6A3FD8),
        )
        val Late = ScenePalette(
            sky = listOf(Color(0xFF4A0D3A), Color(0xFF8E1B42), Color(0xFFD63A34), Color(0xFFFF8447), Color(0xFFFFD15C)),
            farGround = Color(0xFF6B1240),
            midGround = Color(0xFF2A0A3A),
            nearGround = Color(0xFF1A0628),
            wall = Color(0xFF2A0A3A),
            secondWall = Color(0xFF4A1446),
            light = Color(0xFFFFD98A),
        )
        val Night = ScenePalette(
            sky = listOf(Color(0xFF0B0730), Color(0xFF170E57), Color(0xFF241780), Color(0xFF3725A6), Color(0xFFFFF0C4)),
            farGround = Color(0xFF2A1C8A),
            midGround = Color(0xFF1A1160),
            nearGround = Color(0xFF0A0628),
            wall = Color(0xFF1A1160),
            secondWall = Color(0xFF2A1C8A),
            light = Color(0xFFFFC21F),
            stars = true,
        )

        /** A sky mixed from the colour the team chose for a special day, for when its picture is not there yet. */
        fun of(accent: Color): ScenePalette = Dusk.copy(
            sky = listOf(
                lerp(accent, Color.Black, 0.45f),
                lerp(accent, Color.Black, 0.2f),
                accent,
                lerp(accent, Dusk.sky[SUN], 0.5f),
                Dusk.sky[SUN],
            ),
            farGround = lerp(accent, Color.Black, 0.35f),
            midGround = lerp(accent, Color.Black, 0.6f),
            nearGround = lerp(accent, Color.Black, 0.8f),
            wall = lerp(accent, Color.Black, 0.6f),
            secondWall = lerp(accent, Color.Black, 0.45f),
        )

        /** Blends two times of the day, for the sky that changes while the timer runs. */
        fun blend(from: ScenePalette, to: ScenePalette, fraction: Float): ScenePalette = when {
            fraction <= 0f -> from
            fraction >= 1f -> to
            else -> ScenePalette(
                sky = from.sky.zip(to.sky) { a, b -> lerp(a, b, fraction) },
                farGround = lerp(from.farGround, to.farGround, fraction),
                midGround = lerp(from.midGround, to.midGround, fraction),
                nearGround = lerp(from.nearGround, to.nearGround, fraction),
                wall = lerp(from.wall, to.wall, fraction),
                secondWall = lerp(from.secondWall, to.secondWall, fraction),
                light = lerp(from.light, to.light, fraction),
            )
        }
    }
}

/** The words on a pale sky such as [ScenePalette.Dawn]: dark, and white once dark mode turns it into night. */
val paleSkyText: Color
    @Composable @ReadOnlyComposable
    get() = if (DeshTheme.colors.isDark) Color.White else Ink

/** [light] in light mode, the night sky in dark mode. */
@Composable
@ReadOnlyComposable
fun scenePalette(light: ScenePalette = ScenePalette.Dusk): ScenePalette =
    if (DeshTheme.colors.isDark) ScenePalette.Night else light
