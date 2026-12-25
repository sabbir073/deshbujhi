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
    fun `the moon is full when it should be`() {
        assertEquals(0.5f, SkyAlmanac.moon(Instant.parse("2026-12-24T01:28:00Z")), 0.03f)
    }
}
