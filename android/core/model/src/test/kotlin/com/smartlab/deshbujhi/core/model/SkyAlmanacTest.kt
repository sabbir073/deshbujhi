package com.smartlab.deshbujhi.core.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyAlmanacTest {
    private val dhakaTime = ZoneId.of("Asia/Dhaka")

    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(dhakaTime).toInstant()

    private fun moment(text: String, weather: WeatherKind = WeatherKind.CLEAR) =
        SkyAlmanac.moment(at(text), DHAKA, dhakaTime, weather)

    private fun assertNear(expected: String, actual: Instant) {
        val time = actual.atZone(dhakaTime).toLocalTime()
        val off = Duration.between(LocalTime.parse(expected), time).abs()
        assertTrue("$time is not near $expected", off <= Duration.ofMinutes(3))
    }

    @Test
    fun `the sun rises and sets as the almanac says`() {
        val winter = SkyAlmanac.sunTimes(LocalDate.of(2026, 12, 25), DHAKA.latitude, DHAKA.longitude)
        assertNear("06:38", winter.sunrise)
        assertNear("17:18", winter.sunset)
        val summer = SkyAlmanac.sunTimes(LocalDate.of(2026, 6, 21), DHAKA.latitude, DHAKA.longitude)
        assertNear("05:12", summer.sunrise)
        assertNear("18:48", summer.sunset)
    }

    @Test
    fun `the day goes through its four skies`() {
        assertEquals(DayTime.NIGHT, moment("2026-12-25T02:00:00").time)
        assertEquals(DayTime.MORNING, moment("2026-12-25T08:00:00").time)
        assertEquals(DayTime.MORNING, moment("2026-12-25T10:30:00").time)
        assertEquals(DayTime.NOON, moment("2026-12-25T13:00:00").time)
        assertEquals(DayTime.EVENING, moment("2026-12-25T17:00:00").time)
        assertEquals(DayTime.NIGHT, moment("2026-12-25T21:00:00").time)
    }

    @Test
    fun `a new sky comes over twenty minutes`() {
        // The evening starts 100 minutes before sunset, near 15:38.
        val turning = moment("2026-12-25T15:48:00")
        assertEquals(DayTime.EVENING, turning.time)
        assertEquals(DayTime.NOON, turning.before)
        assertEquals(0.5f, turning.arrived, 0.2f)
        assertEquals(1f, moment("2026-12-25T16:10:00").arrived, 0f)
    }

    @Test
    fun `the seasons follow the Bangla calendar`() {
        assertEquals(Season.WINTER, Season.on(LocalDate.of(2026, 12, 25)))
        assertEquals(Season.WINTER, Season.on(LocalDate.of(2027, 2, 13)))
        assertEquals(Season.SPRING, Season.on(LocalDate.of(2027, 2, 14)))
        assertEquals(Season.SUMMER, Season.on(LocalDate.of(2027, 4, 14)))
        assertEquals(Season.MONSOON, Season.on(LocalDate.of(2027, 8, 15)))
        assertEquals(Season.LATE_AUTUMN, Season.on(LocalDate.of(2027, 12, 15)))
    }

    @Test
    fun `kites fly on Poush Sankranti unless it rains`() {
        assertTrue(moment("2027-01-14T14:00:00").kites)
        assertFalse(moment("2027-01-14T14:00:00", WeatherKind.RAIN).kites)
        assertFalse(moment("2027-01-15T14:00:00").kites)
    }

    @Test
    fun `near the equator it is summer all year`() {
        val singapore = 1.5
        assertEquals(Season.WORLD_SUMMER, Season.abroad(LocalDate.of(2026, 12, 25), singapore))
        assertEquals(Season.WORLD_SUMMER, Season.abroad(LocalDate.of(2027, 6, 21), -6.0))
    }

    @Test
    fun `abroad the season goes by month and hemisphere`() {
        val florida = 27.5
        val sydney = -34.0
        assertEquals(Season.WORLD_WINTER, Season.abroad(LocalDate.of(2026, 12, 1), florida))
        assertEquals(Season.WORLD_WINTER, Season.abroad(LocalDate.of(2027, 2, 28), florida))
        assertEquals(Season.WORLD_SPRING, Season.abroad(LocalDate.of(2027, 3, 1), florida))
        assertEquals(Season.WORLD_SUMMER, Season.abroad(LocalDate.of(2027, 6, 21), florida))
        assertEquals(Season.WORLD_AUTUMN, Season.abroad(LocalDate.of(2027, 11, 30), florida))
        assertEquals(Season.WORLD_SUMMER, Season.abroad(LocalDate.of(2026, 12, 25), sydney))
        assertEquals(Season.WORLD_AUTUMN, Season.abroad(LocalDate.of(2027, 4, 14), sydney))
        assertEquals(Season.WORLD_WINTER, Season.abroad(LocalDate.of(2027, 6, 21), sydney))
        assertEquals(Season.WORLD_SPRING, Season.abroad(LocalDate.of(2027, 10, 1), sydney))
    }

    @Test
    fun `no kites fly abroad on Poush Sankranti`() {
        val florida = SkyPlace.areaAround(28.54, -81.38)
        val moment = skyAt("2027-01-14T14:00:00", florida, "America/New_York")
        assertFalse(moment.kites)
        assertEquals(Season.WORLD_WINTER, moment.season)
        assertEquals(DayTime.NOON, moment.time)
    }

    @Test
    fun `an area holds nothing finer than half a degree`() {
        val florida = SkyPlace.areaAround(28.5383, -81.3792)
        assertTrue(florida.abroad)
        assertEquals(28.5, florida.latitude, 0.0)
        assertEquals(-81.5, florida.longitude, 0.0)
        // Never written as -0.0.
        assertEquals("0.0", SkyPlace.areaAround(-0.1, -0.2).longitude.toString())
        assertEquals("0.0", SkyPlace.areaAround(-0.1, -0.2).latitude.toString())
        assertTrue(SkyPlace.areaAround(-16.8, 179.9).isSameAs(SkyPlace.areaAround(-16.8, -179.9)))
        assertFalse(florida.isSameAs(SkyPlace.areaAround(25.76, -80.19)))
    }

    private val reykjavik = SkyPlace.areaAround(64.15, -21.94)
    private val tromso = SkyPlace.areaAround(69.65, 18.96)

    private fun skyAt(text: String, place: SkyPlace, zone: String): SkyMoment = ZoneId.of(zone).let {
        SkyAlmanac.moment(LocalDateTime.parse(text).atZone(it).toInstant(), place, it, WeatherKind.CLEAR)
    }

    /** The skies of a day in their order, looked at every five minutes. */
    private fun skiesOf(day: String, place: SkyPlace, zone: String): List<DayTime> {
        val start = LocalDate.parse(day).atStartOfDay(ZoneId.of(zone)).toInstant()
        val seen = (0 until 288).map { SkyAlmanac.moment(start.plusSeconds(it * 300L), place, ZoneId.of(zone), WeatherKind.CLEAR).time }
        return seen.filterIndexed { index, time -> index == 0 || time != seen[index - 1] }
    }

    @Test
    fun `Reykjavik has a short day in December and a day without night in June`() {
        val winter = SkyAlmanac.sunTimes(LocalDate.of(2026, 12, 25), 64.15, -21.94)
        assertEquals(SunDay.RISES_AND_SETS, winter.day)
        // Iceland keeps the time of Greenwich.
        val off = { text: String, at: Instant -> Duration.between(Instant.parse(text), at).abs() }
        assertTrue("${winter.sunrise}", off("2026-12-25T11:22:00Z", winter.sunrise) <= Duration.ofMinutes(6))
        assertTrue("${winter.sunset}", off("2026-12-25T15:33:00Z", winter.sunset) <= Duration.ofMinutes(6))
        val inOrder = listOf(DayTime.NIGHT, DayTime.MORNING, DayTime.NOON, DayTime.EVENING, DayTime.NIGHT)
        assertEquals(inOrder, skiesOf("2026-12-25", reykjavik, "Atlantic/Reykjavik"))
        assertEquals(DayTime.NOON, skyAt("2026-12-25T13:20:00", reykjavik, "Atlantic/Reykjavik").time)

        assertEquals(SunDay.RISES_AND_SETS, SkyAlmanac.sunTimes(LocalDate.of(2026, 6, 21), 64.15, -21.94).day)
        val summer = skiesOf("2026-06-21", reykjavik, "Atlantic/Reykjavik")
        assertEquals(listOf(DayTime.EVENING, DayTime.MORNING, DayTime.NOON, DayTime.EVENING), summer)
    }

    @Test
    fun `in Tromso the sun stays down in December and up in June`() {
        assertEquals(SunDay.STAYS_DOWN, SkyAlmanac.sunTimes(LocalDate.of(2026, 12, 25), 69.65, 18.96).day)
        // Some light around noon, but no midday sky.
        val winter = skiesOf("2026-12-25", tromso, "Europe/Oslo")
        assertEquals(listOf(DayTime.NIGHT, DayTime.MORNING, DayTime.EVENING, DayTime.NIGHT), winter)
        assertEquals(DayTime.NIGHT, skyAt("2026-12-25T18:00:00", tromso, "Europe/Oslo").time)

        assertEquals(SunDay.STAYS_UP, SkyAlmanac.sunTimes(LocalDate.of(2026, 6, 21), 69.65, 18.96).day)
        val summer = skiesOf("2026-06-21", tromso, "Europe/Oslo")
        assertEquals(listOf(DayTime.EVENING, DayTime.MORNING, DayTime.NOON, DayTime.EVENING), summer)
    }

    @Test
    fun `every latitude has its skies in order on every day of the year`() {
        val next = mapOf(
            DayTime.NIGHT to setOf(DayTime.MORNING),
            DayTime.MORNING to setOf(DayTime.NOON, DayTime.EVENING),
            DayTime.NOON to setOf(DayTime.EVENING),
            DayTime.EVENING to setOf(DayTime.NIGHT, DayTime.MORNING),
        )
        for (latitude in -90..90 step 2) for (day in 0L until 365L step 8) {
            val skies = skiesOf(LocalDate.of(2026, 1, 1).plusDays(day).toString(), SkyPlace.areaAround(latitude.toDouble(), 10.0), "UTC")
            for ((from, to) in skies.zipWithNext()) assertTrue("$latitude on day $day: $skies", to in next.getValue(from))
        }
    }

    @Test
    fun `at the date line it is day at noon and night at midnight`() {
        val places = listOf(
            SkyPlace.areaAround(-21.1, -175.2) to "Pacific/Tongatapu",
            SkyPlace.areaAround(1.9, -157.4) to "Pacific/Kiritimati",
            SkyPlace.areaAround(-17.8, 178.0) to "Pacific/Fiji",
            SkyPlace.areaAround(-14.3, -170.7) to "Pacific/Pago_Pago",
        )
        for ((place, zone) in places) {
            assertEquals(zone, DayTime.NOON, skyAt("2026-12-25T12:30:00", place, zone).time)
            assertEquals(zone, DayTime.NIGHT, skyAt("2026-12-25T00:30:00", place, zone).time)
            assertEquals(zone, DayTime.NIGHT, skyAt("2026-12-25T23:30:00", place, zone).time)
            val now = LocalDateTime.parse("2026-12-25T12:30:00").atZone(ZoneId.of(zone)).toInstant()
            val sun = SkyAlmanac.sunTimes(now, place)
            assertTrue(zone, now in sun.sunrise..sun.sunset)
        }
    }

    @Test
    fun `snow comes from the wire and is not rain`() {
        assertEquals(WeatherKind.SNOW, WeatherKind.of("snow"))
        assertFalse(WeatherKind.SNOW.isWet)
        assertEquals(WeatherKind.CLEAR, WeatherKind.of("something_new"))
    }

    @Test
    fun `the moon is full when it should be`() {
        assertEquals(0.5f, SkyAlmanac.moon(Instant.parse("2026-12-24T01:28:00Z")), 0.03f)
    }
}
