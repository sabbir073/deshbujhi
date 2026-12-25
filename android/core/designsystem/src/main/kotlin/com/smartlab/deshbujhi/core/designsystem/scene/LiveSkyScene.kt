package com.smartlab.deshbujhi.core.designsystem.scene

import android.animation.ValueAnimator
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.model.DayTime
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.Season
import com.smartlab.deshbujhi.core.model.SkyMoment
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** The living sky of the player, for the home, level, profile and loading screens. */
val LocalLiveSky = compositionLocalOf { LiveSky() }

/** The look of the living sky now. */
@Composable
fun liveSkyLook(): SkyLook {
    val sky = LocalLiveSky.current
    // Switched off, the sky goes with the theme like every other scene.
    val moment = if (!sky.on && DeshTheme.colors.isDark) StillNight else sky.moment
    return remember(moment, sky.kind) { SkyLook(moment, sky.kind) }
}

/**
 * The clock of everything that moves in [look], in milliseconds. It stands still while the screen is
 * not in front, on battery saver, when the player removed animations, and when nothing moves.
 */
@Composable
fun rememberSkyClock(look: SkyLook): LongState {
    val clock = remember { mutableLongStateOf(STILL) }
    val owner = LocalLifecycleOwner.current
    val moving = look.moves && !savesBattery()
    LaunchedEffect(moving, owner) {
        if (!moving) {
            clock.longValue = STILL
            return@LaunchedEffect
        }
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Read here, so a change in the phone's settings counts when the player comes back.
            if (!ValueAnimator.areAnimatorsEnabled()) {
                clock.longValue = STILL
                return@repeatOnLifecycle
            }
            val start = withFrameMillis { it }
            while (true) {
                withFrameMillis { clock.longValue = it - start }
                delay(FRAME_PAUSE)
            }
        }
    }
    return clock
}

@Composable
private fun savesBattery(): Boolean {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(PowerManager::class.java) }
    var saving by remember { mutableStateOf(power.isPowerSaveMode) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                saving = power.isPowerSaveMode
            }
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        onDispose { context.unregisterReceiver(receiver) }
    }
    return saving
}

private val StillNight = SkyMoment.Still.copy(time = DayTime.NIGHT, before = DayTime.NIGHT)

/** The clock value of a sky in which nothing moves. */
private const val STILL = -1L

/** With the wait for the next frame this gives about 30 frames a second. */
private const val FRAME_PAUSE = 25L

// ---- Sky --------------------------------------------------------------------

/**
 * The sky down to [horizon]: its rings, stars, the sun or moon at [center], and the clouds behind
 * the land. The defaults place it as on the home screen.
 */
fun DrawScope.drawHeavens(
    look: SkyLook,
    clock: Long,
    horizon: Float,
    center: Offset = Offset(look.body.x, look.body.y * horizon / HORIZON),
    radius: Float = look.radius * (horizon / HORIZON).coerceAtMost(1f),
    ringScale: (ring: Int) -> Float = { 1f },
) {
    val sky = look.palette.sky
    drawRect(sky[0], size = Size(SCENE_WIDTH, sceneHeight))
    RING_RADII.forEachIndexed { index, factor -> drawCircle(sky[index + 1], radius * factor * ringScale(index), center) }

    val clear = look.weather.sun
    if (look.night > 0f && clear > 0.3f) {
        Stars.forEachIndexed { index, star ->
            drawCircle(StarColor, if (index % 3 == 0) 2.6f else 1.8f, Offset(star.x, star.y * horizon / HORIZON), alpha = clear * look.night)
        }
    }
    if (clear > 0f) {
        if (look.night < 1f) drawCircle(look.sun, radius, center, alpha = 1f - look.night)
        if (look.night > 0f) drawMoon(look, center, radius)
    }
    drawClouds(BackClouds.take(look.weather.backClouds), look.backCloud, clock, horizon, drift = 1f)
}

/** The moon with its real phase. The lit side is on the right while it grows. */
private fun DrawScope.drawMoon(look: SkyLook, center: Offset, radius: Float) {
    drawCircle(look.darkMoon, radius, center, alpha = look.night)
    val phase = look.moment.moon
    val grows = phase < 0.5f
    // The edge between light and dark is half an ellipse: 1 at new moon, -1 at full moon.
    val edge = cos(2 * PI * phase).toFloat()
    val lit = Path().apply {
        val disc = Rect(center, radius)
        arcTo(disc, -90f, if (grows) 180f else -180f, forceMoveTo = true)
        val half = radius * abs(edge)
        val ellipse = Rect(center.x - half, center.y - radius, center.x + half, center.y + radius)
        arcTo(ellipse, 90f, if ((edge > 0f) == grows) -180f else 180f, forceMoveTo = false)
        close()
    }
    drawPath(lit, look.sun, alpha = look.night)
}

private fun DrawScope.drawClouds(clouds: List<Cloud>, color: Color, clock: Long, horizon: Float, drift: Float) {
    clouds.forEachIndexed { index, cloud ->
        val shift = wave(clock, CLOUD_MILLIS, index * 0.3f) * CLOUD_DRIFT * drift
        withTransform({
            translate(cloud.x + shift, cloud.y * horizon / HORIZON)
            scale(cloud.scale, cloud.scale, Offset.Zero)
        }) { drawPath(CloudPath, color) }
    }
}

/** The clouds in front of the land. */
fun DrawScope.drawNearClouds(look: SkyLook, clock: Long, horizon: Float) =
    drawClouds(FrontClouds.take(look.weather.frontClouds), look.frontCloud, clock, horizon, drift = -1f)

/**
 * Fog, lightning, rain, snow and wind over the land, under what the player can touch. The fog lies above
 * [bottom]; the rain falls from [top] to [rainBottom].
 */
fun DrawScope.drawWeather(look: SkyLook, clock: Long, top: Float, bottom: Float, rainBottom: Float = bottom) {
    val weather = look.weather
    // The fog lies on the ground.
    FogBands.takeLast(weather.fogBands).forEachIndexed { index, band ->
        val shift = wave(clock, FOG_MILLIS, index * 0.21f) * FOG_DRIFT
        drawRoundRect(
            look.mist,
            Offset(band.left + shift, bottom - GROUND + band.top),
            band.size,
            CornerRadius(band.height / 2),
            alpha = 0.2f + (index + FogBands.size - weather.fogBands) * 0.07f,
        )
    }
    if (weather.bolt) drawBolts(clock, bottom - GROUND)
    weather.rain?.let { drawRain(look, it, clock, top, rainBottom) }
    if (weather.flakes > 0) drawSnow(look, clock, top, rainBottom)
    if (weather.wind > 0f) drawWind(look, clock, bottom - GROUND)
    if (weather.shimmer && look.night < 1f) {
        ShimmerSpots.forEach { spot ->
            withTransform({ translate(spot.x, bottom - GROUND + spot.y) }) {
                drawPath(ShimmerPath, Color(0xFFFFD9A0), alpha = 0.7f * (1f - look.night), style = Stroke(4f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawRain(look: SkyLook, rain: RainLook, clock: Long, top: Float, bottom: Float) {
    val span = bottom - top
    if (span <= 0f) return
    val fallen = if (clock == STILL) 0f else (clock % RAIN_MILLIS) / RAIN_MILLIS.toFloat()
    val random = Scatter()
    repeat((rain.drops * span / RAIN_SPAN).toInt()) { index ->
        val x = (index % 9) * 48f + random.next() * 44f
        val y = top + (random.next() + fallen).mod(1f) * span
        drawLine(
            look.rainColor,
            Offset(x, y),
            Offset(x - rain.slant, y + rain.length),
            strokeWidth = rain.width,
            cap = StrokeCap.Round,
            alpha = rain.alpha,
        )
    }
}

/** Two sizes of flakes: the large ones are nearer, so they fall twice as fast. */
private fun DrawScope.drawSnow(look: SkyLook, clock: Long, top: Float, bottom: Float) {
    val span = bottom - top
    if (span <= 0f) return
    val fallen = if (clock == STILL) 0f else (clock % SNOW_MILLIS) / SNOW_MILLIS.toFloat()
    val random = Scatter()
    repeat((look.weather.flakes * span / RAIN_SPAN).toInt()) { index ->
        val near = index % 3 == 0
        val x = (index % 9) * 48f + random.next() * 44f + wave(clock, SNOW_MILLIS / 2, index * 0.17f) * SNOW_SWAY
        val y = top + (random.next() + fallen * if (near) 2 else 1).mod(1f) * span
        drawCircle(look.snow, if (near) 3.4f else 2.2f, Offset(x, y), alpha = if (near) 0.95f else 0.75f)
    }
}

/** A hill of this sky: when it snows, a white cover lies along its top. */
fun DrawScope.drawHill(look: SkyLook, color: Color, y: Float) {
    if (look.weather.flakes > 0) drawHill(look.snow, y - SNOW_DEPTH)
    drawHill(color, y)
}

/** A row of trees of this sky: when it snows, their tops are white. */
fun DrawScope.drawTrees(look: SkyLook, color: Color, y: Float, phase: Int = 0) {
    if (look.weather.flakes > 0) drawTrees(look.snow, y - SNOW_DEPTH / 2, phase)
    drawTrees(color, y, phase)
}

/** Lightning comes softly and at most once in 20 seconds. In a still picture it stays. */
private fun DrawScope.drawBolts(clock: Long, dy: Float) {
    val alpha = if (clock == STILL) {
        1f
    } else {
        val since = clock % BOLT_EVERY - BOLT_DELAY
        when {
            since !in 0..BOLT_FADE * 3 -> 0f
            since < BOLT_FADE -> since / BOLT_FADE.toFloat()
            since > BOLT_FADE * 2 -> (BOLT_FADE * 3 - since) / BOLT_FADE.toFloat()
            else -> 1f
        }
    }
    if (alpha <= 0f) return
    withTransform({ translate(0f, dy) }) {
        drawPath(BoltPath, BoltColor, alpha)
        drawPath(FarBoltPath, BoltColor, alpha * 0.75f)
    }
}

private fun DrawScope.drawWind(look: SkyLook, clock: Long, dy: Float) {
    val storm = look.weather.wind >= 1f
    val gusts = if (storm) Gusts else Gusts.take(2)
    withTransform({ translate(0f, dy) }) {
        gusts.forEachIndexed { index, gust ->
            val shift = wave(clock, WIND_MILLIS, index * 0.25f) * WIND_DRIFT
            val end = gust.x + gust.length + shift
            val line = Path().apply {
                moveTo(gust.x + shift, gust.y)
                lineTo(end, gust.y)
                // The curl at the end of a gust.
                arcTo(Rect(Offset(end, gust.y - CURL), CURL), 90f, -270f, forceMoveTo = false)
            }
            drawPath(line, look.mist, alpha = 0.75f, style = Stroke(4f, cap = StrokeCap.Round))
        }
        if (!storm) return@withTransform
        FlyingLeaves.forEachIndexed { index, leaf ->
            val blown = if (clock == STILL) 0f else (clock % LEAF_MILLIS) / LEAF_MILLIS.toFloat()
            withTransform({
                translate((leaf.x + blown * LEAF_WAY).mod(LEAF_WAY) - 20f, leaf.y)
                rotate(index * 40f + blown * 360f, Offset.Zero)
            }) { drawPath(LeafPath, LeafGreen) }
        }
    }
}

// ---- Seasons ----------------------------------------------------------------

/** What stands behind the near hill in this season. [dy] moves it from its place on the design. */
private fun DrawScope.drawSeasonBack(look: SkyLook, dy: Float) {
    val near = look.palette.nearGround
    withTransform({ translate(0f, dy) }) {
        when (look.season) {
            Season.SUMMER -> {
                drawPath(FlameTreePath, near, style = Stroke(7f, cap = StrokeCap.Round))
                FlameCrown.forEach { drawCircle(look.seasonal(FlameDark), it.radius, it.center) }
                FlameFlowers.forEach { drawCircle(look.seasonal(Flame), 7f, it) }
            }
            Season.LATE_AUTUMN -> {
                drawPath(FarPaddyPath, look.seasonal(PaddyDark))
                drawPath(PaddyPath, look.seasonal(Paddy))
            }
            Season.WINTER -> {
                drawPath(BareTreePath, near, style = Stroke(5.5f, cap = StrokeCap.Round))
                drawPath(MustardPath, look.seasonal(MustardLeaf))
                repeat(42) { index ->
                    val y = 451f - 6f * sin(index / 7f) + index % 3 * 5f
                    drawCircle(look.seasonal(Mustard), 3f, Offset(index * 10.1f + 3f, y))
                }
            }
            Season.SPRING -> {
                drawPath(SilkTreePath, near, style = Stroke(6.5f, cap = StrokeCap.Round))
                SilkFlowers.forEachIndexed { index, flower ->
                    withTransform({
                        translate(flower.x, flower.y)
                        rotate(index * 37f, Offset.Zero)
                    }) { drawPath(SilkFlowerPath, look.seasonal(if (index % 3 == 0) FlameDark else Flame)) }
                }
            }
            Season.WORLD_WINTER -> drawPath(BareTreePath, near, style = Stroke(5.5f, cap = StrokeCap.Round))
            Season.WORLD_SPRING -> drawRoundTree(look, Blossom, BlossomLight)
            Season.WORLD_SUMMER -> drawRoundTree(look, TaroDark, LeafGreen)
            Season.WORLD_AUTUMN -> drawRoundTree(look, RustLeaf, GoldLeaf)
            Season.MONSOON, Season.AUTUMN, null -> Unit
        }
    }
}

/** The tree of the seasons abroad. It has the shape of the flame tree, in the colours of the season. */
private fun DrawScope.drawRoundTree(look: SkyLook, crown: Color, tufts: Color) {
    drawPath(FlameTreePath, look.palette.nearGround, style = Stroke(7f, cap = StrokeCap.Round))
    FlameCrown.forEach { drawCircle(look.seasonal(crown), it.radius, it.center) }
    FlameFlowers.forEach { drawCircle(look.seasonal(tufts), 8f, it) }
}

/** What grows on the near hill and flies over it in this season. */
private fun DrawScope.drawSeasonFront(look: SkyLook, clock: Long, dy: Float) {
    withTransform({ translate(0f, dy) }) {
        when (look.season) {
            Season.SUMMER -> FallenFlowers.forEach { drawCircle(look.seasonal(Flame), 3.4f, it) }
            Season.MONSOON -> TaroPlants.forEach { plant ->
                withTransform({
                    translate(plant.x, plant.y)
                    scale(plant.scale, plant.scale, Offset.Zero)
                    rotate(plant.turn, Offset.Zero)
                }) {
                    drawPath(TaroStem, look.seasonal(TaroDark), style = Stroke(3.4f))
                    drawPath(TaroLeaf, look.seasonal(LeafGreen))
                    drawLine(look.seasonal(TaroDark), Offset(0f, -50f), Offset(0f, -28f), 2f)
                }
            }
            Season.AUTUMN -> KashGrass.forEachIndexed { index, (x, scale) ->
                withTransform({
                    translate(x, 506f)
                    scale(scale, scale, Offset.Zero)
                    rotate(if (index % 2 == 0) -5f else 6f, Offset.Zero)
                }) {
                    drawPath(KashStem, look.seasonal(Color(0xFF8FA3C9)), style = Stroke(2.4f))
                    drawPath(KashFlower, blend(Color(0xFFFFF6EC), Color(0xFFA9A2DD), look.night))
                }
            }
            Season.LATE_AUTUMN -> drawBirds(look)
            Season.WORLD_AUTUMN -> {
                FallenFlowers.forEachIndexed { index, leaf -> drawCircle(look.seasonal(if (index == 1) GoldLeaf else RustLeaf), 3.4f, leaf) }
                drawBirds(look)
            }
            Season.SPRING -> drawPetals(look, Flame, clock)
            Season.WORLD_SPRING -> drawPetals(look, Blossom, clock)
            Season.WINTER, Season.WORLD_WINTER, Season.WORLD_SUMMER, null -> Unit
        }
        if (look.moment.kites) Kites.forEach { drawFlyingKite(it) }
    }
}

private fun DrawScope.drawBirds(look: SkyLook) = Birds.forEach { bird ->
    withTransform({ translate(bird.x, bird.y) }) {
        drawPath(BirdPath, blend(Color(0xFFFFF0E0), Color(0xFF8F86D6), look.night), style = Stroke(2.6f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawPetals(look: SkyLook, color: Color, clock: Long) {
    val fallen = if (clock == STILL) null else (clock % PETAL_MILLIS) / PETAL_MILLIS.toFloat()
    Petals.forEachIndexed { index, petal ->
        // Every petal is at another point of its fall, and fades at both ends of it.
        val part = fallen?.let { (it + index / Petals.size.toFloat()).mod(1f) }
        withTransform({
            translate(petal.x + (part?.let { sin(it * 2 * PI).toFloat() * 8f } ?: 0f), petal.y + (part?.let { (it - 0.5f) * PETAL_FALL } ?: 0f))
            rotate(index * 50f + (part ?: 0f) * 180f, Offset.Zero)
        }) {
            drawOval(look.seasonal(color), Offset(-5.5f, -3f), Size(11f, 6f), alpha = part?.let { sin(it * PI).toFloat() } ?: 1f)
        }
    }
}

private fun DrawScope.drawFlyingKite(kite: FlyingKite) {
    val s = kite.scale
    val string = Path().apply {
        moveTo(kite.x, kite.y + 26f * s)
        quadraticTo(kite.x - 26f, kite.y + 90f * s, kite.x + 8f, kite.y + 150f * s)
    }
    drawPath(string, Color(0xFFFFF0E0), alpha = 0.8f, style = Stroke(1.4f))
    withTransform({
        translate(kite.x, kite.y)
        rotate(kite.turn, Offset.Zero)
        scale(s, s, Offset.Zero)
    }) {
        drawPath(KiteBody, kite.body)
        drawPath(KiteTop, kite.top)
        drawPath(KiteTail, kite.top)
    }
}

// ---- Home -------------------------------------------------------------------

/**
 * The whole landscape of the home screen. [sheet] is where the sheet starts; the land keeps its
 * distance to it, and the sky takes the rest. [ringScale] lets the rings around the sun grow, the widest is 0.
 */
fun DrawScope.drawLiveLandscape(
    look: SkyLook,
    clock: Long,
    sheet: Float,
    landmark: Landmark?,
    landmarkX: Float = 118f,
    ringScale: (ring: Int) -> Float = { 1f },
) {
    val dy = sheet - DESIGN_SHEET
    val horizon = HORIZON + dy
    val palette = look.palette
    drawHeavens(look, clock, horizon, ringScale = ringScale)
    drawTrees(look, palette.farGround, horizon, phase = 2)
    // Trees that belong to a season stand where the palm stands in the others.
    if (look.season == null || look.season == Season.MONSOON || look.season == Season.AUTUMN || look.season == Season.LATE_AUTUMN) {
        withTransform({ if (look.weather.wind >= 1f) rotate(16f, Offset(24f, 484f + dy)) }) {
            drawPalm(palette.nearGround, 24f, 484f + dy, 130f / 110f)
        }
    }
    drawSeasonBack(look, dy)
    if (landmark != null) drawLandmark(landmark, palette, landmarkX, 444f + dy, 0.95f)
    drawNearClouds(look, clock, horizon)
    drawHill(look, palette.nearGround, 478f + dy)
    if (look.weather.flakes > 0) {
        SnowPatches.forEach { drawOval(look.snow, Offset(it.x - it.half, it.y + dy - 4f), Size(it.half * 2, 8f), alpha = 0.85f) }
    }
    if (look.weather.puddles) {
        Puddles.forEach { drawOval(look.puddle, Offset(it.x - it.half, it.y + dy - 5f), Size(it.half * 2, 10f)) }
    }
    drawSeasonFront(look, clock, dy)
    drawWeather(look, clock, top = (232f + dy).coerceAtLeast(0f), bottom = 494f + dy)
}

// ---- Shapes, all measured on the 412 x 600 sheet of the design --------------

private const val DESIGN_SHEET = 546f

/** Where the far trees stand on the design. */
private const val HORIZON = 430f
private const val GROUND = 494f
private const val RAIN_SPAN = 262f
private val RING_RADII = floatArrayOf(3.7f, 2.55f, 1.65f)

private const val CLOUD_MILLIS = 20_000L
private const val CLOUD_DRIFT = 12f
private const val FOG_MILLIS = 14_000L
private const val FOG_DRIFT = 16f
private const val WIND_MILLIS = 3_000L
private const val WIND_DRIFT = 14f
private const val RAIN_MILLIS = 900L
private const val SNOW_MILLIS = 12_000L
private const val SNOW_SWAY = 7f
private const val SNOW_DEPTH = 9f
private const val BOLT_EVERY = 20_000L
private const val BOLT_DELAY = 2_000L
private const val BOLT_FADE = 400L
private const val LEAF_MILLIS = 5_000L
private const val LEAF_WAY = 452f
private const val PETAL_MILLIS = 5_000L
private const val PETAL_FALL = 120f
private const val CURL = 13f

/** Goes from -1 to 1 and back once in [period]. Zero in a still picture. */
private fun wave(clock: Long, period: Long, offset: Float): Float =
    if (clock == STILL) 0f else sin(2 * PI * (clock % period / period.toDouble() + offset)).toFloat()

/** The same scattered numbers every time, so a drop stays in its line from frame to frame. */
private class Scatter {
    private var last = 77L

    fun next(): Float {
        last = last * 16807 % 2147483647
        return last / 2147483647f
    }
}

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private class Cloud(val x: Float, val y: Float, val scale: Float)

internal val CloudPath = path("M22 0A22 22 0 0 1 24 -43A34 34 0 0 1 82 -66A42 42 0 0 1 152 -50A26 26 0 0 1 178 0Z")
private val BackClouds = listOf(
    Cloud(262f, 248f, 0.8f), Cloud(-40f, 322f, 0.86f), Cloud(312f, 304f, 0.85f), Cloud(84f, 322f, 0.5f), Cloud(168f, 336f, 0.8f),
)
private val FrontClouds = listOf(Cloud(286f, 216f, 0.7f), Cloud(-74f, 356f, 0.8f), Cloud(322f, 360f, 0.7f), Cloud(104f, 372f, 0.6f))

private val StarColor = Color(0xFFFFF0C4)
private val Stars = listOf(
    Offset(40f, 280f), Offset(120f, 96f), Offset(200f, 40f), Offset(238f, 262f),
    Offset(70f, 322f), Offset(390f, 300f), Offset(372f, 118f), Offset(160f, 300f),
)
private val FogBands = listOf(
    Rect(-60f, 300f, 270f, 330f), Rect(120f, 340f, 480f, 374f), Rect(-80f, 384f, 300f, 422f),
    Rect(60f, 424f, 480f, 460f), Rect(-40f, 462f, 460f, 496f),
)

private val BoltColor = Color(0xFFFFD23F)
private val BoltPath = path("M276 266L240 338H266L248 406L310 320H280L300 266Z")
private val FarBoltPath = path("M70 340L54 372H68L58 402L88 364H74L82 340Z")

private class Gust(val x: Float, val y: Float, val length: Float)

private val Gusts = listOf(Gust(20f, 292f, 190f), Gust(170f, 326f, 170f), Gust(-10f, 372f, 150f), Gust(230f, 398f, 150f))
private val FlyingLeaves = listOf(Offset(64f, 322f), Offset(148f, 300f), Offset(222f, 372f), Offset(120f, 404f), Offset(330f, 340f))
private val LeafPath = path("M-8 0Q0 -7 8 0Q0 7 -8 0Z")
private val LeafGreen = Color(0xFF3FA98A)

private val ShimmerSpots = listOf(Offset(150f, 428f), Offset(196f, 420f), Offset(352f, 420f), Offset(388f, 430f))
private val ShimmerPath = path("M0 0q-7 -10 0 -20t0 -20t0 -20")

private class Puddle(val x: Float, val y: Float, val half: Float)

private val Puddles = listOf(Puddle(70f, 500f, 34f), Puddle(180f, 520f, 26f), Puddle(330f, 526f, 38f))

// Snow that stayed on the near hill, clear of the route.
private val SnowPatches = listOf(Puddle(150f, 500f, 30f), Puddle(226f, 524f, 24f), Puddle(340f, 520f, 34f))

// Summer: the flame tree.
private val Flame = Color(0xFFFF6B4A)
private val FlameDark = Color(0xFFD93A2B)
private val FlameTreePath = path("M26 470Q34 400 22 352M27 420Q50 390 66 372M26 400Q8 380 -8 372")

private class Ball(val center: Offset, val radius: Float)

private val FlameCrown = listOf(
    Ball(Offset(-14f, 360f), 34f), Ball(Offset(22f, 338f), 38f), Ball(Offset(62f, 358f), 32f),
    Ball(Offset(88f, 372f), 18f), Ball(Offset(36f, 364f), 30f),
)
private val FlameFlowers = listOf(
    Offset(-10f, 346f), Offset(14f, 328f), Offset(40f, 326f), Offset(58f, 346f), Offset(28f, 352f),
    Offset(76f, 360f), Offset(0f, 366f), Offset(46f, 372f), Offset(90f, 370f),
)
private val FallenFlowers = listOf(Offset(60f, 500f), Offset(96f, 508f), Offset(130f, 498f))

// Monsoon: taro plants.
private class Plant(val x: Float, val y: Float, val scale: Float, val turn: Float)

private val TaroPlants = listOf(Plant(352f, 508f, 1.05f, -14f), Plant(386f, 512f, 1.3f, 10f), Plant(14f, 520f, 1.15f, -8f))
private val TaroDark = Color(0xFF1F7A66)
private val TaroStem = path("M0 0Q-3 -22 0 -40")
private val TaroLeaf = path("M0 -26C-30 -26 -28 -58 -6 -56Q0 -54 0 -50Q0 -54 6 -56C28 -58 30 -26 0 -26Z")

// Autumn: kash grass, each with its place and size.
private val KashGrass = listOf(
    8f to 0.95f, 30f to 1.2f, 52f to 0.9f, 330f to 0.85f, 352f to 1.15f, 374f to 1.35f, 398f to 1.05f,
)
private val KashStem = path("M0 0Q2 -34 6 -52")
private val KashFlower = path("M2 -40Q-6 -66 14 -88Q22 -66 8 -40Z")

// Late autumn: ripe paddy and birds.
private val Paddy = Color(0xFFE9A92B)
private val PaddyDark = Color(0xFFB97A2A)
private val FarPaddyPath = path("M0 446Q120 424 250 440T412 432V476H0Z")
private val PaddyPath = path("M0 458Q120 440 250 454T412 446V480H0Z")
private val Birds = listOf(Offset(60f, 268f), Offset(82f, 258f), Offset(104f, 266f), Offset(126f, 276f), Offset(40f, 280f))
private val BirdPath = path("M-9 -4Q-4 -7 0 0Q4 -7 9 -4")

// Winter: a bare tree and a mustard field.
private val Mustard = Color(0xFFFFD23F)
private val MustardLeaf = Color(0xFF6C8A3C)
private val BareTreePath =
    path("M24 474V392M24 430L4 404M24 416L46 388M24 396L10 366M24 396L36 362M46 388L62 380M46 388L48 370M4 404L-10 400")
private val MustardPath = path("M0 456Q120 438 250 450T412 442V480H0Z")

// Spring: the silk cotton tree and its falling petals.
private val SilkTreePath = path("M26 472Q30 410 24 350M25 430L58 396M25 414L-6 384M24 384L48 356M24 372L4 346")
private val SilkFlowers = listOf(
    Offset(24f, 342f), Offset(48f, 350f), Offset(2f, 340f), Offset(60f, 392f), Offset(74f, 384f),
    Offset(-8f, 380f), Offset(14f, 366f), Offset(40f, 374f), Offset(30f, 326f), Offset(58f, 364f),
)
private val SilkFlowerPath = path("M0 0C-12 -4 -12 -16 0 -14C12 -16 12 -4 0 0C12 4 10 15 1 13C-10 14 -12 5 0 0Z")
private val Petals = listOf(
    Offset(92f, 398f), Offset(128f, 430f), Offset(74f, 440f), Offset(188f, 300f), Offset(356f, 404f), Offset(150f, 350f),
)

// The seasons outside Bangladesh.
private val Blossom = Color(0xFFF28DB2)
private val BlossomLight = Color(0xFFFFCADB)
private val RustLeaf = Color(0xFFC75B2A)
private val GoldLeaf = Color(0xFFF2A73B)

// The kites of Poush Sankranti.
private class FlyingKite(val x: Float, val y: Float, val turn: Float, val scale: Float, val body: Color, val top: Color)

private val Kites = listOf(
    FlyingKite(350f, 248f, 14f, 0.8f, Color.White, Color(0xFF4326E8)),
    FlyingKite(56f, 300f, -10f, 0.8f, Color(0xFFF2765F), Color(0xFFFFD15C)),
    FlyingKite(176f, 318f, 18f, 0.55f, LeafGreen, Color.White),
    FlyingKite(262f, 284f, -22f, 0.55f, Color.White, Color(0xFFF2765F)),
)
private val KiteBody = path("M0 -34L28 0L0 34L-28 0Z")
private val KiteTop = path("M0 -34L28 0H-28Z")
private val KiteTail = path("M0 34L-9 46H9Z")
