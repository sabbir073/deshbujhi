package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.smartlab.deshbujhi.core.designsystem.R
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.DayTime
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.Season
import com.smartlab.deshbujhi.core.model.WeatherKind

/** Short words for the sky. They describe a picture and are never a warning. */
@Composable
@ReadOnlyComposable
fun WeatherKind.words(): String = stringResource(name(this))

@StringRes
private fun name(kind: WeatherKind): Int = when (kind) {
    WeatherKind.CLEAR -> R.string.sky_clear
    WeatherKind.PARTLY_CLOUDY -> R.string.sky_partly_cloudy
    WeatherKind.CLOUDY -> R.string.sky_cloudy
    WeatherKind.FOG -> R.string.sky_fog
    WeatherKind.DRIZZLE -> R.string.sky_drizzle
    WeatherKind.RAIN -> R.string.sky_rain
    WeatherKind.HEAVY_RAIN -> R.string.sky_heavy_rain
    WeatherKind.THUNDERSTORM -> R.string.sky_thunderstorm
    WeatherKind.STORM_WIND -> R.string.sky_storm_wind
    WeatherKind.WINDY -> R.string.sky_windy
    WeatherKind.HEAT -> R.string.sky_heat
    WeatherKind.COLD_WAVE -> R.string.sky_cold_wave
    WeatherKind.SNOW -> R.string.sky_snow
}

@Composable
@ReadOnlyComposable
fun DayTime.words(): String = stringResource(
    when (this) {
        DayTime.MORNING -> R.string.sky_morning
        DayTime.NOON -> R.string.sky_noon
        DayTime.EVENING -> R.string.sky_evening
        DayTime.NIGHT -> R.string.sky_night
    },
)

@Composable
@ReadOnlyComposable
fun Season.words(): String = stringResource(
    when (this) {
        Season.SUMMER, Season.WORLD_SUMMER -> R.string.sky_summer
        Season.MONSOON -> R.string.sky_monsoon
        Season.AUTUMN, Season.WORLD_AUTUMN -> R.string.sky_autumn
        Season.LATE_AUTUMN -> R.string.sky_late_autumn
        Season.WINTER, Season.WORLD_WINTER -> R.string.sky_winter
        Season.SPRING, Season.WORLD_SPRING -> R.string.sky_spring
    },
)

@Composable
@ReadOnlyComposable
fun LiveSky.placeName(): String = if (isEnglish()) place.nameEn else place.nameBn

/** The whole sky in one line for a screen reader, such as "ঢাকা, সকাল, কুয়াশা, ১৬ ডিগ্রি". */
@Composable
@ReadOnlyComposable
fun LiveSky.spoken(): String {
    val weather = weather ?: return "${placeName()}, ${moment.time.words()}"
    val degrees = stringResource(R.string.sky_degrees, localDigits(weather.temperature))
    return "${placeName()}, ${moment.time.words()}, ${weather.kind.words()}, $degrees"
}
