package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.SkyPrefs
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.Season
import com.smartlab.deshbujhi.core.model.SkyPlace
import com.smartlab.deshbujhi.core.model.SkyPlaceSource
import com.smartlab.deshbujhi.core.model.WeatherKind
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyPlaceTest {
    private val districts = listOf(
        District(14, "ঢাকা", "Dhaka", latitude = 23.8103, longitude = 90.4125),
        District(41, "যশোর", "Jashore", latitude = 23.1664, longitude = 89.2081),
        District(64, "সিলেট", "Sylhet", latitude = 24.8898, longitude = 91.8698),
    )
    private val now = Instant.parse("2026-12-25T06:00:00Z").toEpochMilli()

    private suspend fun at(latitude: Double, longitude: Double) = placeAt(latitude, longitude) { districts }

    @Test
    fun `near a district the place is the district`() = runTest {
        assertEquals("Dhaka", at(23.75, 90.39).nameEn)
        assertEquals("Sylhet", at(24.9, 91.87).nameEn)
        // Close to the border counts as Bangladesh.
        assertEquals("Jashore", at(22.57, 88.36).nameEn)
        assertFalse(at(23.75, 90.39).abroad)
    }

    @Test
    fun `far away the place is a rounded area and needs no list of districts`() = runTest {
        val never: suspend () -> List<District> = { error("asked for the districts") }
        val florida = placeAt(28.5383, -81.3792, never)
        assertTrue(florida.abroad)
        assertEquals(28.5 to -81.5, florida.latitude to florida.longitude)
        val iceland = placeAt(64.1466, -21.9426, never)
        assertEquals(64.0 to -22.0, iceland.latitude to iceland.longitude)
        assertEquals("আপনার এলাকা", iceland.nameBn)
        assertEquals("Your area", iceland.nameEn)
    }

    @Test
    fun `near the country but far from every district is abroad too`() = runTest {
        assertTrue(at(27.7, 86.9).abroad)
    }

    @Test
    fun `what is saved of an area is rounded`() = runTest {
        val saved = placeAt(28.5383, -81.3792) { districts }.toSaved().toJson()
        assertFalse(saved.contains("28.53") || saved.contains("81.37"))
        assertTrue(prefs(place = saved).savedPlace()!!.isSameAs(SkyPlace.areaAround(28.5383, -81.3792)))
    }

    @Test
    fun `what older versions saved is still read`() {
        val place = """{"id":14,"bn":"ঢাকা","en":"Dhaka","lat":23.8103,"lon":90.4125}"""
        val report = """{"place":$place,"ofProfile":false,"at":${now - 60_000},"enabled":true,"kind":"fog","temperature":16,"fetchedAt":${now - 90_000}}"""
        val sky = sky(prefs(place, report))
        assertEquals(14, sky.place.districtId)
        assertEquals(SkyPlaceSource.PHONE, sky.source)
        assertEquals(WeatherKind.FOG, sky.weather?.kind)
        assertEquals(Season.WINTER, sky.moment.season)

        // Without weather those fields were left out, and the profile had no place of its own.
        val ofProfile = sky(prefs(null, """{"place":$place,"ofProfile":true,"at":$now,"enabled":true}"""))
        assertEquals(SkyPlaceSource.PROFILE, ofProfile.source)
        assertNull(ofProfile.weather)
    }

    @Test
    fun `the weather of one place is never shown for another`() = runTest {
        val florida = at(28.54, -81.38)
        val iceland = at(64.15, -21.94)
        val dhaka = at(23.75, 90.39)
        for (old in listOf(florida, iceland, dhaka)) for (new in listOf(florida, iceland, dhaka)) {
            val sky = sky(prefs(new.toSaved().toJson(), report(old, "snow")))
            assertEquals(if (old === new) WeatherKind.SNOW else null, sky.weather?.kind)
            assertTrue(sky.place.isSameAs(new))
        }
    }

    @Test
    fun `the season changes with the place`() = runTest {
        val sydney = at(-33.87, 151.21)
        assertEquals(Season.WORLD_SUMMER, sky(prefs(sydney.toSaved().toJson())).moment.season)
        assertEquals(Season.WORLD_WINTER, sky(prefs(at(64.15, -21.94).toSaved().toJson())).moment.season)
        assertEquals(Season.WINTER, sky(prefs(at(22.57, 88.36).toSaved().toJson())).moment.season)
    }

    private fun report(place: SkyPlace, kind: String) =
        SavedReport(place.toSaved(), ofProfile = false, at = now, enabled = true, kind = kind, temperature = -2, fetchedAt = now).toJson()

    private fun prefs(place: String?, report: String? = null) =
        SkyPrefs(on = true, asked = true, fromPhone = place != null, place = place, report = report)

    private fun sky(saved: SkyPrefs) = skyOf(saved, home = null, now = now, zone = ZoneId.of("Asia/Dhaka"), isOffline = false)
}
