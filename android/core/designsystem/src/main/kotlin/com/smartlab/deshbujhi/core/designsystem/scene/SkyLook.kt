package com.smartlab.deshbujhi.core.designsystem.scene

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.smartlab.deshbujhi.core.model.DayTime
import com.smartlab.deshbujhi.core.model.Season
import com.smartlab.deshbujhi.core.model.SkyMoment
import com.smartlab.deshbujhi.core.model.WeatherKind

/** Rain as it is drawn: how many drops on a home screen, and how each one looks. */
internal class RainLook(val drops: Int, val length: Float, val width: Float, val alpha: Float, val slant: Float)

/**
 * How one kind of weather changes the sky.
 * [veil] is how far the sky turns to the grey of the hour, [sun] how clear the sun or moon is,
 * [dark] how dark the clouds are, [wind] 1 for a storm.
 */
internal class WeatherLook(
    val veil: Float = 0f,
    val sun: Float = 1f,
    val backClouds: Int = 0,
    val frontClouds: Int = 0,
    val dark: Float = 0f,
    val rain: RainLook? = null,
    val fogBands: Int = 0,
    val wind: Float = 0f,
    val bolt: Boolean = false,
    val puddles: Boolean = false,
    val shimmer: Boolean = false,
    /** How many flakes fall on a home screen. The ground is white under them. */
    val flakes: Int = 0,
)

private val Weathers: Map<WeatherKind, WeatherLook> = mapOf(
    WeatherKind.CLEAR to WeatherLook(),
    WeatherKind.PARTLY_CLOUDY to WeatherLook(veil = 0.06f, backClouds = 2, frontClouds = 1),
    WeatherKind.CLOUDY to WeatherLook(veil = 0.5f, sun = 0.35f, backClouds = 4, frontClouds = 3),
    WeatherKind.DRIZZLE to WeatherLook(0.45f, 0.3f, 3, 2, rain = RainLook(26, 9f, 2f, 0.65f, 2f)),
    WeatherKind.RAIN to WeatherLook(0.62f, 0f, 4, 3, 0.35f, RainLook(46, 20f, 2.4f, 0.7f, 5f), puddles = true),
    WeatherKind.HEAVY_RAIN to WeatherLook(0.78f, 0f, 5, 4, 0.55f, RainLook(88, 32f, 2.8f, 0.7f, 8f), puddles = true),
    WeatherKind.THUNDERSTORM to WeatherLook(0.88f, 0f, 5, 4, 0.7f, RainLook(56, 26f, 2.6f, 0.7f, 8f), bolt = true, puddles = true),
    WeatherKind.STORM_WIND to WeatherLook(0.8f, 0f, 4, 4, 0.62f, RainLook(24, 24f, 2.4f, 0.5f, 22f), wind = 1f),
    WeatherKind.FOG to WeatherLook(veil = 0.32f, sun = 0.5f, fogBands = 5),
    WeatherKind.COLD_WAVE to WeatherLook(veil = 0.42f, sun = 0.4f, fogBands = 3),
    WeatherKind.HEAT to WeatherLook(shimmer = true),
    WeatherKind.SNOW to WeatherLook(veil = 0.45f, sun = 0.25f, backClouds = 4, frontClouds = 2, flakes = 44),
    WeatherKind.WINDY to WeatherLook(veil = 0.1f, backClouds = 2, frontClouds = 1, wind = 0.5f),
)

/** The colours of one time of the day, before the weather changes them. */
private class HourLook(
    val sky: List<Color>,
    val veil: Color,
    val ground: List<Color>,
    /** Where the sun or the moon stands on the home screen of the design, and how large it is. */
    val body: Offset,
    val radius: Float,
    val cloud: Color,
    val cloudShade: Color,
    val mist: Color,
)

private fun colors(vararg rgb: Long) = rgb.map { Color(0xFF000000 or it) }

private val Hours: Map<DayTime, HourLook> = mapOf(
    DayTime.MORNING to HourLook(
        colors(0x3B22D6, 0x5C3BF0, 0x8A5CEB, 0xF58F7C, 0xFFD15C), Color(0xFF625C93), colors(0x6A3FD8, 0x2C148F, 0x14103A),
        Offset(300f, 330f), 88f, Color(0xFFFFD9CF), Color(0xFFB79BF2), Color(0xFFF3E4FF),
    ),
    DayTime.NOON to HourLook(
        colors(0x2233C4, 0x2F4BE6, 0x3E63F0, 0x4F79F6, 0xFFD23F), Color(0xFF4C5B8E), colors(0x3B4FD6, 0x2A1FA0, 0x14103A),
        Offset(322f, 176f), 50f, Color.White, Color(0xFFAFC4FF), Color(0xFFE3EAFF),
    ),
    DayTime.EVENING to HourLook(
        colors(0x24128C, 0x4326E8, 0x7D49F2, 0xF2765F, 0xFFC21F), Color(0xFF4A3672), colors(0x5A2BC4, 0x2C148F, 0x14103A),
        Offset(292f, 356f), 104f, Color(0xFFFFB59E), Color(0xFF8C5BE8), Color(0xFFE9D3FF),
    ),
    DayTime.NIGHT to HourLook(
        colors(0x0B0730, 0x130B45, 0x1C1266, 0x2B1D8C, 0xFFF0C4), Color(0xFF15163A), colors(0x2A1C8A, 0x1A1160, 0x0A0628),
        Offset(320f, 196f), 44f, Color(0xFF5A4FB5), Color(0xFF33297F), Color(0xFFB9B2F0),
    ),
)

/** How much each ring takes of the veil. The sun itself keeps its colour. */
private val VeilShares = floatArrayOf(0.9f, 1f, 0.95f, 0.68f, 0f)
private val HeatDay = floatArrayOf(0f, 0.08f, 0.3f, 0.35f, 0f)
private val HeatNight = floatArrayOf(0f, 0f, 0.05f, 0.1f, 0f)
private val HeatGlow = Color(0xFFE8543F)
private val CloudDark = Color(0xFF2A2A55)
private val CloudDarkNight = Color(0xFF0F0B33)

/** Everything a living sky needs to be drawn, with the colours between two times already mixed. */
@Immutable
class SkyLook(internal val moment: SkyMoment, internal val kind: WeatherKind) {
    internal val weather = Weathers.getValue(kind)

    /** 1 at night, 0 by day. */
    internal val night: Float = between { if (it == DayTime.NIGHT) 1f else 0f }

    private val sky: List<Color> = List(VeilShares.size) { ring -> mixed { ringColor(it, ring) } }
    internal val sun: Color = mixed { blend(ringColor(it, 3), Hours.getValue(it).sky[4], weather.sun) }
    internal val darkMoon: Color = mixed { blend(ringColor(it, 3), Hours.getValue(it).sky[4], 0.12f) }
    internal val backCloud: Color = mixed { blend(Hours.getValue(it).cloudShade, cloudDark(it), weather.dark * 0.9f) }
    internal val frontCloud: Color = mixed {
        val hour = Hours.getValue(it)
        val own = blend(hour.cloud, hour.cloudShade, if (weather.dark > 0f) 1f else weather.veil * 0.8f)
        blend(own, cloudDark(it), weather.dark * 0.8f)
    }
    internal val mist: Color = mixed { Hours.getValue(it).mist }
    internal val rainColor: Color = mixed { if (it == DayTime.NIGHT) Color(0xFF9FA8F2) else Color(0xFFD6E0FF) }
    internal val snow: Color = mixed { if (it == DayTime.NIGHT) Color(0xFFAAB0EA) else Color(0xFFF4F7FF) }
    internal val puddle: Color = mixed { blend(Hours.getValue(it).ground[2], Hours.getValue(it).sky[2], 0.45f) }

    /** Where the sun or moon stands on the home screen of the design. */
    internal val body: Offset = Offset(between { Hours.getValue(it).body.x }, between { Hours.getValue(it).body.y })
    internal val radius: Float = between { Hours.getValue(it).radius } * if (kind == WeatherKind.HEAT) 1f + 0.12f * (1f - night) else 1f

    /** The colours for hills and landmarks under this sky. */
    val palette: ScenePalette = ScenePalette(
        sky = sky,
        farGround = mixed { blend(Hours.getValue(it).ground[0], Hours.getValue(it).veil, weather.veil * 0.3f) },
        midGround = mixed { Hours.getValue(it).ground[1] },
        nearGround = mixed { Hours.getValue(it).ground[2] },
        wall = blend(ScenePalette.Dusk.wall, ScenePalette.Night.wall, night),
        secondWall = blend(ScenePalette.Dusk.secondWall, ScenePalette.Night.secondWall, night),
        light = blend(ScenePalette.Dusk.light, ScenePalette.Night.light, night),
    )

    internal val season: Season? get() = moment.season

    /** True when something in this sky moves. */
    internal val moves: Boolean
        get() = weather.rain != null || weather.backClouds > 0 || weather.fogBands > 0 || weather.wind > 0f ||
            weather.flakes > 0 || season == Season.SPRING || season == Season.WORLD_SPRING

    /** A colour of a season, duller at night. */
    internal fun seasonal(day: Color): Color = blend(day, NightTint, 0.55f * night)

    private fun ringColor(time: DayTime, ring: Int): Color {
        val hour = Hours.getValue(time)
        return if (kind == WeatherKind.HEAT) {
            blend(hour.sky[ring], HeatGlow, (if (time == DayTime.NIGHT) HeatNight else HeatDay)[ring])
        } else {
            blend(hour.sky[ring], hour.veil, (VeilShares[ring] * weather.veil).coerceAtMost(1f))
        }
    }

    private fun cloudDark(time: DayTime) = if (time == DayTime.NIGHT) CloudDarkNight else CloudDark

    private inline fun mixed(of: (DayTime) -> Color): Color = blend(of(moment.before), of(moment.time), moment.arrived)

    private inline fun between(of: (DayTime) -> Float): Float {
        val from = of(moment.before)
        return from + (of(moment.time) - from) * moment.arrived
    }

    private companion object {
        val NightTint = Color(0xFF1A1160)
    }
}

/** Mixes the plain red, green and blue, as the design does. Compose's own lerp goes through another colour space. */
internal fun blend(from: Color, to: Color, share: Float): Color = when {
    share <= 0f -> from
    share >= 1f -> to
    else -> Color(
        red = from.red + (to.red - from.red) * share,
        green = from.green + (to.green - from.green) * share,
        blue = from.blue + (to.blue - from.blue) * share,
    )
}

