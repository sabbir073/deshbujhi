package com.smartlab.deshbujhi.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

/** Where the player's sky is: the middle of a district, or a rough area outside Bangladesh. */
data class SkyPlace(
    val districtId: Int,
    val nameBn: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double,
) {
    /** Outside Bangladesh there are no districts, only areas. */
    val abroad: Boolean get() = districtId == ABROAD

    /** Areas share one number, so there the position counts. */
    fun isSameAs(other: SkyPlace): Boolean = districtId == other.districtId &&
        (!abroad || latitude == other.latitude && longitude == other.longitude)

    companion object {
        private const val ABROAD = -1

        /** The area of half a degree, about 50 km, around a position. Nothing finer goes into it. */
        fun areaAround(latitude: Double, longitude: Double): SkyPlace {
            val east = toHalf(longitude)
            // Both ends of the map are the same line.
            return SkyPlace(ABROAD, "আপনার এলাকা", "Your area", toHalf(latitude), if (east == -180.0) 180.0 else east)
        }

        // Adding zero turns -0.0 into 0.0.
        private fun toHalf(degrees: Double) = (degrees * 2).roundToLong() / 2.0 + 0.0
    }
}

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

/** The six seasons of the Bangla calendar, each with its first day, and the four of the rest of the world. */
enum class Season(internal val from: MonthDay? = null) {
    SUMMER(MonthDay.of(4, 14)),
    MONSOON(MonthDay.of(6, 15)),
    AUTUMN(MonthDay.of(8, 16)),
    LATE_AUTUMN(MonthDay.of(10, 17)),
    WINTER(MonthDay.of(12, 16)),
    SPRING(MonthDay.of(2, 14)),
    WORLD_WINTER,
    WORLD_SPRING,
    WORLD_SUMMER,
    WORLD_AUTUMN,
    ;

    companion object {
        private val bangla = entries.mapNotNull { season -> season.from?.let { it to season } }.sortedBy { it.first }
        private const val ALWAYS_SUMMER = 15
        private val world = listOf(WORLD_WINTER, WORLD_SPRING, WORLD_SUMMER, WORLD_AUTUMN)

        fun on(date: LocalDate): Season {
            val day = MonthDay.from(date)
            // Winter runs over the new year, so it is also what comes before the first start.
            return bangla.lastOrNull { it.first <= day }?.second ?: WINTER
        }

        /**
         * Whole months, winter from December in the north and from June in the south. Near the
         * equator, as in Singapore, it is summer all year.
         */
        fun abroad(date: LocalDate, latitude: Double): Season {
            if (abs(latitude) < ALWAYS_SUMMER) return WORLD_SUMMER
            val month = if (latitude < 0) date.monthValue + 6 else date.monthValue
            return world[month % 12 / 3]
        }
    }
}

enum class WeatherKind {
    CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, HEAVY_RAIN, THUNDERSTORM, STORM_WIND, WINDY, HEAT, COLD_WAVE, SNOW;

    val isWet: Boolean get() = this == DRIZZLE || this == RAIN || this == HEAVY_RAIN || this == THUNDERSTORM || this == STORM_WIND

    companion object {
        /** An unknown name comes from a newer server and is drawn as a clear sky. */
        fun of(wireName: String): WeatherKind = entries.firstOrNull { it.name.equals(wireName, ignoreCase = true) } ?: CLEAR
    }
}

data class WeatherNow(val kind: WeatherKind, val temperature: Int, val fetchedAtEpochMillis: Long)

/** What the sun does on a day. Near the poles it may not cross the horizon at all. */
enum class SunDay { RISES_AND_SETS, STAYS_UP, STAYS_DOWN }

/** [sunrise] and [sunset] mean something only on a [day] on which the sun rises and sets. */
data class SunTimes(val sunrise: Instant, val noon: Instant, val sunset: Instant, val day: SunDay = SunDay.RISES_AND_SETS)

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

    /** The night ends and the night starts at least this long before sunrise and after sunset. */
    private const val TWILIGHT = 40 * MINUTE

    /** The sun counts as risen a little before its middle reaches the horizon. */
    private const val HORIZON = -0.833

    /** Above this height of the sun it is not night yet. It matters where the sun goes down slowly. */
    private const val STILL_LIGHT = -6.0

    /** A day with less sun than this on each side of noon has no midday sky. */
    private const val SHORTEST = 30 * MINUTE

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
        val sunToday = dayOfSun(now, place.longitude)
        val turns = (-1L..1L).flatMap { turnsOn(sunToday.plusDays(it), place) }
        val index = turns.indexOfLast { it.first <= now.toEpochMilli() }.coerceAtLeast(0)
        val (since, time) = turns[index]
        return SkyMoment(
            time = time,
            before = turns.getOrNull(index - 1)?.second ?: time,
            arrived = ((now.toEpochMilli() - since).toFloat() / TURN).coerceIn(0f, 1f),
            moon = moon(now),
            season = if (place.abroad) Season.abroad(today, place.latitude) else Season.on(today),
            kites = !place.abroad && MonthDay.from(today) == KITE_DAY && !weather.isWet,
        )
    }

    /**
     * The day by the sun at this longitude. Near the date line the calendar can be a day ahead of
     * the sun, or a day behind it.
     */
    private fun dayOfSun(now: Instant, longitude: Double): LocalDate =
        LocalDate.ofEpochDay(Math.floorDiv(now.toEpochMilli() + (longitude / 360 * DAY).toLong(), DAY))

    /** The skies of one day in their order, however short or long its light is. */
    private fun turnsOn(day: LocalDate, place: SkyPlace): List<Pair<Long, DayTime>> {
        val sun = sunOn(day, place.longitude)
        val noon = instant(sun.transit).toEpochMilli()
        val up = (sun.halfAbove(HORIZON, place.latitude) * DAY).toLong()
        val halfLit = (sun.halfAbove(STILL_LIGHT, place.latitude) * DAY).toLong()
        val light = if (up > 0) maxOf(up + TWILIGHT, halfLit) else halfLit
        val midnight = noon - DAY / 2
        // Deep in the polar night there is no morning.
        if (light < TURN) return listOf(midnight to DayTime.NIGHT)
        // A night too short for its own sky is none: the evening goes over into the morning.
        val hasNight = light + TURN / 2 <= DAY / 2
        return buildList {
            add((if (hasNight) noon - light else midnight) to DayTime.MORNING)
            if (up >= SHORTEST) {
                // Near eleven: before that nobody would call it midday.
                add(noon - minOf(NOON_AHEAD, up / 2) to DayTime.NOON)
                add(noon + maxOf(up - EVENING_AHEAD, up / 3) to DayTime.EVENING)
            } else {
                add(noon to DayTime.EVENING)
            }
            if (hasNight) add(noon + light to DayTime.NIGHT)
        }
    }

    fun moon(now: Instant): Float {
        val days = (now.toEpochMilli() - NEW_MOON) / DAY.toDouble()
        return (days / MOON_DAYS).mod(1.0).toFloat()
    }

    /** Sunrise and sunset of the day it is now by the sun at this place. */
    fun sunTimes(now: Instant, place: SkyPlace): SunTimes = sunTimes(dayOfSun(now, place.longitude), place.latitude, place.longitude)

    /**
     * Sunrise and sunset by the sunrise equation, right to about two minutes anywhere people live
     * and a little less near the polar circles.
     */
    fun sunTimes(day: LocalDate, latitude: Double, longitude: Double): SunTimes {
        val sun = sunOn(day, longitude)
        val half = sun.halfAbove(HORIZON, latitude)
        return SunTimes(
            sunrise = instant(sun.transit - half),
            noon = instant(sun.transit),
            sunset = instant(sun.transit + half),
            day = when (half) {
                0.0 -> SunDay.STAYS_DOWN
                0.5 -> SunDay.STAYS_UP
                else -> SunDay.RISES_AND_SETS
            },
        )
    }

    /** When the sun is highest, in days since noon of 1 January 2000, and how far north it stands. */
    private class Sun(val transit: Double, val declination: Double) {
        /** Half of the time the sun is higher than [height] degrees, in days: 0 for never, 0.5 for always. */
        fun halfAbove(height: Double, latitude: Double): Double {
            val angle = (sin(rad(height)) - sin(rad(latitude)) * sin(declination)) / (cos(rad(latitude)) * cos(declination))
            return acos(angle.coerceIn(-1.0, 1.0)) / (2 * PI)
        }
    }

    private fun sunOn(day: LocalDate, longitude: Double): Sun {
        // Days since noon of 1 January 2000, moved to the noon of this longitude.
        val noon = day.toEpochDay() - LocalDate.of(2000, 1, 1).toEpochDay() - longitude / 360 + 0.0008
        val anomaly = rad((357.5291 + 0.98560028 * noon).mod(360.0))
        val center = 1.9148 * sin(anomaly) + 0.02 * sin(2 * anomaly) + 0.0003 * sin(3 * anomaly)
        val ecliptic = rad((Math.toDegrees(anomaly) + center + 180 + 102.9372).mod(360.0))
        return Sun(
            transit = noon + 0.0053 * sin(anomaly) - 0.0069 * sin(2 * ecliptic),
            declination = asin(sin(ecliptic) * sin(rad(23.4397))),
        )
    }

    private val EPOCH = Instant.parse("2000-01-01T12:00:00Z").toEpochMilli()

    private fun instant(days: Double): Instant = Instant.ofEpochMilli(EPOCH + (days * DAY).toLong())

    private fun rad(degrees: Double) = Math.toRadians(degrees)
}
