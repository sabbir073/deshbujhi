package com.smartlab.deshbujhi.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Where the player's sky is: the middle of a district. */
data class SkyPlace(
    val districtId: Int,
    val nameBn: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double,
)

/** Where the place of the sky comes from. */
enum class SkyPlaceSource {
    /** The rough position of the phone. */
    PHONE,

    /** A district the player picked for the sky. */
    PICKED,

    /** The district of the profile. */
    PROFILE,

    /** Nothing is known, so the sun of Dhaka is shown and no weather. */
    NONE,
}

enum class DayTime { MORNING, NOON, EVENING, NIGHT }

/** The six seasons of the Bangla calendar, each with its first day. */
enum class Season(internal val from: MonthDay) {
    SUMMER(MonthDay.of(4, 14)),
    MONSOON(MonthDay.of(6, 15)),
    AUTUMN(MonthDay.of(8, 16)),
    LATE_AUTUMN(MonthDay.of(10, 17)),
    WINTER(MonthDay.of(12, 16)),
    SPRING(MonthDay.of(2, 14)),
    ;

    companion object {
        fun on(date: LocalDate): Season {
            val day = MonthDay.from(date)
            // Winter runs over the new year, so it is also what comes before the first start.
            return entries.filter { it.from <= day }.maxByOrNull { it.from } ?: WINTER
        }
    }
}

enum class WeatherKind {
    CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, HEAVY_RAIN, THUNDERSTORM, STORM_WIND, WINDY, HEAT, COLD_WAVE;

    val isWet: Boolean get() = this == DRIZZLE || this == RAIN || this == HEAVY_RAIN || this == THUNDERSTORM || this == STORM_WIND

    companion object {
        /** An unknown name comes from a newer server and is drawn as a clear sky. */
        fun of(wireName: String): WeatherKind = entries.firstOrNull { it.name.equals(wireName, ignoreCase = true) } ?: CLEAR
    }
}

data class WeatherNow(val kind: WeatherKind, val temperature: Int, val fetchedAtEpochMillis: Long)

data class SunTimes(val sunrise: Instant, val noon: Instant, val sunset: Instant)

/** The sky as it is drawn: the time of day, and how far it has turned from the one before. */
data class SkyMoment(
    val time: DayTime,
    val before: DayTime,
    /** 1 once [time] has fully come. */
    val arrived: Float,
    /** 0 and 1 are the new moon, one half is the full moon. */
    val moon: Float,
    /** Null for the drawn evening sky, which belongs to no season. */
    val season: Season?,
    val kites: Boolean,
) {
    companion object {
        /** The sky for everyone who has the living sky switched off. */
        val Still = SkyMoment(DayTime.EVENING, DayTime.EVENING, 1f, 0.35f, season = null, kites = false)
    }
}

/** The living sky of the player. */
data class LiveSky(
    val moment: SkyMoment = SkyMoment.Still,
    /** Null while the weather is not known. The sky is then clear. */
    val weather: WeatherNow? = null,
    val place: SkyPlace = DHAKA,
    val source: SkyPlaceSource = SkyPlaceSource.NONE,
    val sun: SunTimes? = null,
    val nowEpochMillis: Long = 0,
    /** False when the player or the team switched it off. */
    val on: Boolean = false,
    /** What the player chose. The team can switch the living sky off for everyone. */
    val wanted: Boolean = true,
    /** The last try to load the weather found no internet. */
    val offline: Boolean = false,
    /** True until the player has answered where they are. */
    val askPlace: Boolean = false,
) {
    val kind: WeatherKind get() = weather?.kind ?: WeatherKind.CLEAR
}

/** Until a place is known, the sun rises and sets as in the capital. */
val DHAKA = SkyPlace(districtId = 0, nameBn = "ঢাকা", nameEn = "Dhaka", latitude = 23.8103, longitude = 90.4125)

/** Sun, moon and seasons, worked out on the phone. */
object SkyAlmanac {
    private const val MINUTE = 60_000L
    private const val DAY = 86_400_000L

    /** The night ends and the night starts this long before sunrise and after sunset. */
    private const val TWILIGHT = 40 * MINUTE

    /** The midday sky starts this long before the sun is highest. */
    private const val NOON_AHEAD = 60 * MINUTE

    /** The evening sky starts this long before sunset. */
    private const val EVENING_AHEAD = 100 * MINUTE
    private const val TURN = 20 * MINUTE

    /** A new moon, and the days from one to the next. */
    private val NEW_MOON = Instant.parse("2000-01-06T18:14:00Z").toEpochMilli()
    private const val MOON_DAYS = 29.530588853

    /** Poush Sankranti, the day of the kites. */
    private val KITE_DAY = MonthDay.of(1, 14)

    fun moment(now: Instant, place: SkyPlace, zone: ZoneId, weather: WeatherKind): SkyMoment {
        val today = now.atZone(zone).toLocalDate()
        val turns = (-1L..1L).flatMap { turnsOn(today.plusDays(it), place) }
        val index = turns.indexOfLast { it.first <= now.toEpochMilli() }.coerceAtLeast(0)
        val (since, time) = turns[index]
        return SkyMoment(
            time = time,
            before = turns.getOrNull(index - 1)?.second ?: time,
            arrived = ((now.toEpochMilli() - since).toFloat() / TURN).coerceIn(0f, 1f),
            moon = moon(now),
            season = Season.on(today),
            kites = MonthDay.from(today) == KITE_DAY && !weather.isWet,
        )
    }

    private fun turnsOn(day: LocalDate, place: SkyPlace): List<Pair<Long, DayTime>> {
        val sun = sunTimes(day, place.latitude, place.longitude)
        val rise = sun.sunrise.toEpochMilli()
        val set = sun.sunset.toEpochMilli()
        return listOf(
            rise - TWILIGHT to DayTime.MORNING,
            // Near eleven: before that nobody would call it midday.
            sun.noon.toEpochMilli() - NOON_AHEAD to DayTime.NOON,
            set - EVENING_AHEAD to DayTime.EVENING,
            set + TWILIGHT to DayTime.NIGHT,
        )
    }

    fun moon(now: Instant): Float {
        val days = (now.toEpochMilli() - NEW_MOON) / DAY.toDouble()
        return (days / MOON_DAYS).mod(1.0).toFloat()
    }

    /**
     * Sunrise and sunset by the sunrise equation, right to about two minutes anywhere people live.
     * Near the poles, where the sun may not set, the day is held within bounds.
     */
    fun sunTimes(day: LocalDate, latitude: Double, longitude: Double): SunTimes {
        // Days since noon of 1 January 2000, moved to the noon of this longitude.
        val noon = day.toEpochDay() - LocalDate.of(2000, 1, 1).toEpochDay() - longitude / 360 + 0.0008
        val anomaly = rad((357.5291 + 0.98560028 * noon).mod(360.0))
        val center = 1.9148 * sin(anomaly) + 0.02 * sin(2 * anomaly) + 0.0003 * sin(3 * anomaly)
        val ecliptic = rad((Math.toDegrees(anomaly) + center + 180 + 102.9372).mod(360.0))
        val transit = noon + 0.0053 * sin(anomaly) - 0.0069 * sin(2 * ecliptic)
        val declination = asin(sin(ecliptic) * sin(rad(23.4397)))
        // The sun counts as risen a little before its middle reaches the horizon.
        val angle = (sin(rad(-0.833)) - sin(rad(latitude)) * sin(declination)) / (cos(rad(latitude)) * cos(declination))
        val half = acos(angle.coerceIn(-0.95, 0.95)) / (2 * PI)
        return SunTimes(instant(transit - half), instant(transit), instant(transit + half))
    }

    private val EPOCH = Instant.parse("2000-01-01T12:00:00Z").toEpochMilli()

    private fun instant(days: Double): Instant = Instant.ofEpochMilli(EPOCH + (days * DAY).toLong())

    private fun rad(degrees: Double) = Math.toRadians(degrees)
}
