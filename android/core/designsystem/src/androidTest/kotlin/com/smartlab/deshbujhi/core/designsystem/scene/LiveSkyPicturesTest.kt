package com.smartlab.deshbujhi.core.designsystem.scene

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartlab.deshbujhi.core.model.DayTime
import com.smartlab.deshbujhi.core.model.Season
import com.smartlab.deshbujhi.core.model.SkyMoment
import com.smartlab.deshbujhi.core.model.WeatherKind
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Draws every sky once. The pictures stay in the files of the test app, to be looked at
 * beside the previews of the design.
 */
@RunWith(AndroidJUnit4::class)
class LiveSkyPicturesTest {
    private val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "skies").apply { mkdirs() }
    private val school = Landmark(Landmarks[0].map { it.role to PathParser().parsePathString(it.path).toPath() })

    @Test
    fun everyWeatherAtEveryTime() {
        for (time in DayTime.entries) for (kind in WeatherKind.entries) {
            draw("${time}_$kind", SkyMoment(time, time, 1f, 0.35f, Season.WINTER, kites = false), kind)
        }
    }

    @Test
    fun everySeason() {
        for (season in Season.entries) for (time in listOf(DayTime.NOON, DayTime.NIGHT)) {
            draw("season_${season}_$time", SkyMoment(time, time, 1f, 0.5f, season, kites = false), WeatherKind.CLEAR)
        }
        draw("kites", SkyMoment(DayTime.NOON, DayTime.NOON, 1f, 0.5f, Season.WINTER, kites = true), WeatherKind.CLEAR)
    }

    @Test
    fun snowInEverySeasonAbroad() {
        for (season in listOf(Season.WORLD_WINTER, Season.WORLD_SPRING, Season.WORLD_AUTUMN)) for (time in DayTime.entries) {
            draw("snow_${season}_$time", SkyMoment(time, time, 1f, 0.5f, season, kites = false), WeatherKind.SNOW)
        }
    }

    @Test
    fun theMoonThroughItsPhases() {
        for (phase in listOf(0.02f, 0.12f, 0.25f, 0.4f, 0.5f, 0.6f, 0.75f, 0.88f)) {
            draw("moon_$phase", SkyMoment(DayTime.NIGHT, DayTime.NIGHT, 1f, phase, Season.WINTER, kites = false), WeatherKind.CLEAR)
        }
        for (arrived in listOf(0.25f, 0.5f, 0.75f)) {
            draw("turning_$arrived", SkyMoment(DayTime.EVENING, DayTime.NOON, arrived, 0.5f, Season.WINTER, kites = false), WeatherKind.CLEAR)
        }
    }

    private fun draw(name: String, moment: SkyMoment, kind: WeatherKind) {
        val image = ImageBitmap(WIDTH, HEIGHT)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(WIDTH.toFloat(), HEIGHT.toFloat())) {
            val unit = size.width / SCENE_WIDTH
            withTransform({ scale(unit, unit, Offset.Zero) }) {
                drawLiveLandscape(SkyLook(moment, kind), clock = 2_600L, sheet = 546f, landmark = school)
            }
        }
        val picture = image.asAndroidBitmap()
        assertTrue("$name is empty", picture.getPixel(WIDTH / 2, HEIGHT / 2) != 0)
        File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val WIDTH = 412
        const val HEIGHT = 586
    }
}
