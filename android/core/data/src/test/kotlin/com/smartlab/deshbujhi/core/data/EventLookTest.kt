package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.network.dto.EventDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventLookTest {
    // As the app reads every answer of the server.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun event(look: String) = json.decodeFromString<EventDto>(
        """{"key":"k","theme":"custom","title_bn":"ক","title_en":"K","intro_bn":"","intro_en":"","greeting_bn":"","greeting_en":"",
        $look
        "date":"2026-12-16","ends_at":"2026-12-16T18:00:00Z","question_count":10,"time_limit_seconds":300,"badge_score":8,"players":0,
        "badge":{"key":"b","title_bn":"ব","title_en":"B","description_bn":"","description_en":"","icon":"star","color":"gold","limited":true,"holders_percent":0},"leaders":[]}""",
    ).toModel()

    @Test
    fun `an older server sends none of the look`() {
        for (event in listOf(event(""), event(""""mood":null,"focus_x":null,"focus_y":null,"front_image_url":null,"shade_color":null,"text_on_image":null,"""))) {
            assertNull(event.mood)
            assertEquals(0.5f, event.focusX)
            assertEquals(0.5f, event.focusY)
            assertNull(event.frontImageUrl)
            assertEquals("", event.shadeColor)
            assertEquals("light", event.textOnImage)
        }
    }

    @Test
    fun `reads the look the team has set`() {
        val event = event(
            """"mood":"calm","focus_x":0.25,"focus_y":1,"front_image_url":"/v1/images/front","shade_color":"#003a2a","text_on_image":"dark",""",
        )
        assertEquals("calm", event.mood)
        assertEquals(0.25f, event.focusX)
        assertEquals(1f, event.focusY)
        assertEquals("/v1/images/front", event.frontImageUrl)
        assertEquals("#003a2a", event.shadeColor)
        assertEquals("dark", event.textOnImage)
    }
}
