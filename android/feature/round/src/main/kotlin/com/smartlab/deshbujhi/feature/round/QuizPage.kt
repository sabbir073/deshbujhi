package com.smartlab.deshbujhi.feature.round

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartlab.deshbujhi.core.designsystem.CappedFontScale
import com.smartlab.deshbujhi.core.designsystem.DeshMotion
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.HOP_MILLIS
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.LANDING_MILLIS
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.EventFront
import com.smartlab.deshbujhi.core.designsystem.component.EventScene
import com.smartlab.deshbujhi.core.designsystem.component.FRONT_HEIGHT
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.hopAt
import com.smartlab.deshbujhi.core.designsystem.lineOnBrand
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.motionOn
import com.smartlab.deshbujhi.core.designsystem.rememberTick
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.StopState
import com.smartlab.deshbujhi.core.designsystem.scene.drawLandscape
import com.smartlab.deshbujhi.core.designsystem.scene.drawRouteStep
import com.smartlab.deshbujhi.core.designsystem.scene.drawStop
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import kotlinx.coroutines.launch

/** The clock of a quiz: how much is left, and from when on the sky turns red. */
@Immutable
internal data class QuizClock(val secondsLeft: Long, val limitSeconds: Int, val alarmSeconds: Long) {
    val fraction: Float get() = (secondsLeft.toFloat() / limitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val alarm: Boolean get() = secondsLeft <= alarmSeconds
}

/** The questions as stops on the route: which ones have an answer and where the player is. */
@Immutable
internal data class QuizRoute(val answered: List<Boolean>, val index: Int)

/**
 * The page every quiz is played on. The scene is the clock: the sun sinks while the time runs and the
 * sky turns red at the end. The questions are stops on a route the doyel walks along. The question and
 * its answers scroll on the sheet under it; the clock and the buttons stay in place.
 */
@Composable
internal fun QuizPage(
    title: String,
    closeLabel: String,
    onClose: () -> Unit,
    route: QuizRoute,
    clock: QuizClock?,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    level: Int = 1,
    /** The special day whose picture stands behind the clock. */
    event: EventArt? = null,
    /** Said under the clock when the time is nearly over. */
    alarmNote: String? = null,
    /** Lets the player jump to a question by its stop. */
    onGoTo: ((Int) -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val canvas = DeshTheme.colors.canvas
    // Every question starts at its top.
    val scroll = rememberSaveable(route.index, saver = ScrollState.Saver) { ScrollState(0) }
    val arrival = rememberArrival(route.index)
    StatusBarIcons(light = event?.darkText != true)
    val onScene = event?.onImage ?: Color.White
    BoxWithConstraints(modifier.fillMaxSize().background(canvas)) {
        val statusBar = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
        val below = (maxHeight * HEADER_SHARE).coerceIn(HEADER_MIN, HEADER_FULL)
        val header = statusBar + below
        val unit = maxWidth / SCENE_WIDTH
        Box(Modifier.fillMaxWidth().height(header + SHEET_OVERLAP)) {
            QuizScene(level, event, route, clock, unit, sheetTop = header, top = statusBar + 48.dp)
        }
        Column(Modifier.fillMaxWidth().height(header).padding(top = statusBar)) {
            CappedFontScale {
                DeshTopBar(title, onClose, closeLabel, Modifier.height(48.dp), close = true, contentColor = onScene)
                if (clock != null) ClockText(clock, alarmNote, onScene, compact = below < HEADER_FULL)
            }
        }
        if (onGoTo != null) StopButtons(route, onGoTo, Modifier.offset(y = header - STOPS_ABOVE_SHEET))

        Column(Modifier.fillMaxSize().padding(top = header)) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(Radius.sheet)
                    .background(canvas)
                    .verticalScroll(scroll)
                    .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 16.dp)
                    .graphicsLayer {
                        alpha = arrival.progress.value
                        translationX = arrival.side * SLIDE.toPx() * (1f - arrival.progress.value)
                    },
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = content,
            )
            if (footer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(canvas)
                        .navigationBarsPadding()
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    content = footer,
                )
            } else {
                Spacer(Modifier.background(canvas).navigationBarsPadding())
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** How far a new question has come in, and from which side. */
private class Arrival(val side: Int, val progress: Animatable<Float, AnimationVector1D>)

/** A question slides in from the side the player walks to. The first one is simply there. */
@Composable
private fun rememberArrival(index: Int): Arrival {
    val motion = motionOn()
    val last = remember { intArrayOf(index) }
    val arrival = remember(index) {
        val moved = index != last[0]
        Arrival(if (index < last[0]) -1 else 1, Animatable(if (moved && motion) 0f else 1f)).also { last[0] = index }
    }
    LaunchedEffect(arrival) { arrival.progress.animateTo(1f, tween(SLIDE_MILLIS, easing = DeshMotion.Ease)) }
    return arrival
}

@Composable
private fun ClockText(clock: QuizClock, alarmNote: String?, color: Color, compact: Boolean) {
    val time = localDigits("%d:%02d".format(clock.secondsLeft / SECONDS_PER_MINUTE, clock.secondsLeft % SECONDS_PER_MINUTE))
    val description = stringResource(R.string.round_time_left, time)
    val pulse = remember { Animatable(1f) }
    val pulsing = clockPulses(clock)
    LaunchedEffect(pulsing) {
        if (!pulsing) return@LaunchedEffect
        pulse.animateTo(PULSE, tween(PULSE_MILLIS, easing = DeshMotion.Ease))
        pulse.animateTo(1f, tween(PULSE_MILLIS, easing = DeshMotion.Ease))
    }
    // One tick when the last stretch begins, not one every second.
    val tick = rememberTick()
    var warned by rememberSaveable { mutableStateOf(clock.alarm) }
    LaunchedEffect(clock.alarm) {
        if (clock.alarm && !warned) tick()
        warned = clock.alarm
    }
    Column(Modifier.padding(start = 24.dp)) {
        Text(
            time,
            style = DeshTheme.typography.timer.let { if (compact) it.copy(fontSize = 26.sp, lineHeight = 34.sp) else it },
            color = color,
            maxLines = 1,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pulse.value
                    scaleY = pulse.value
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .semantics { contentDescription = description },
        )
        if (clock.alarm && alarmNote != null) {
            Text(
                alarmNote,
                style = DeshTheme.typography.titleSmall,
                color = color,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun BoxScope.QuizScene(
    level: Int,
    event: EventArt?,
    route: QuizRoute,
    clock: QuizClock?,
    unit: Dp,
    sheetTop: Dp,
    /** Where the bar over the scene ends. */
    top: Dp,
) {
    val landmark = rememberLandmark(level)
    val gold = DeshTheme.colors.gold
    val coming = DeshTheme.colors.lineOnBrand
    val left = clock?.fraction ?: UNTIMED_SUN
    val alarm = clock?.alarm == true
    val daylight = remember(left) { skyAt(left) }
    val redness = animateFloatAsState(if (alarm) 1f else 0f, tween(REDDEN_MILLIS, easing = DeshMotion.Ease), label = "sky")
    val sunLeft = animateFloatAsState(
        left,
        if (sunGlides(clock?.limitSeconds ?: 0)) tween(SECOND_MILLIS, easing = LinearEasing) else snap(),
        label = "sun",
    )
    // The gold line runs ahead, the doyel hops after it. All of it is read while drawing only.
    val walk = remember { Animatable(route.index.toFloat()) }
    val gilded = remember { Animatable(route.index.toFloat()) }
    val hop = remember { Animatable(0f) }
    LaunchedEffect(route.index) {
        val stop = route.index.toFloat()
        if (walk.value == stop) return@LaunchedEffect
        launch { gilded.animateTo(stop, tween(LINE_MILLIS, easing = DeshMotion.Ease)) }
        launch { walk.animateTo(stop, tween(HOP_MILLIS, easing = LinearEasing)) }
        launch {
            val whole = HOP_MILLIS + LANDING_MILLIS
            hop.snapTo(0f)
            hop.animateTo(whole.toFloat(), tween(whole, easing = LinearEasing))
        }
    }
    val count = route.answered.size.coerceAtLeast(1)
    val sheet = sheetTop / unit
    val line = sheet - LINE_ABOVE_SHEET
    fun stopX(index: Float) = ROUTE_INSET + (SCENE_WIDTH - 2 * ROUTE_INSET) * (index + 0.5f) / count

    if (event != null) {
        EventScene(event, Modifier.fillMaxSize(), shadeAlpha = EVENT_SHADE, shadeHold = EVENT_SHADE_HOLD)
        // It stands on the route, and gets smaller where a short phone leaves no room for it.
        val ground = unit * (LINE_ABOVE_SHEET + 12f)
        EventFront(event, bottom = SHEET_OVERLAP + ground, height = minOf(FRONT_HEIGHT, sheetTop - top - ground))
    }
    SceneCanvas(Modifier.fillMaxSize()) {
        val palette = ScenePalette.blend(daylight, ScenePalette.Late, redness.value)
        val height = sunLeft.value
        if (event != null) {
            // The route has to be seen on any picture.
            drawRouteStep(RouteBed, line, from = -LINE_WIDTH, to = SCENE_WIDTH + LINE_WIDTH, width = ROUTE_BED)
        } else drawLandscape(
            palette = palette,
            sun = Offset(262f + 49f * height, sheet - 45f - 159f * height * (sheet / DESIGN_HEADER)),
            sunRadius = 52.7f - 8.7f * height,
            horizon = sheet - 44f,
            landmark = landmark,
            landmarkX = 80f,
            landmarkScale = 0.5f,
            palmX = 388f,
            palmScale = 0.65f,
        )
        drawRouteStep(if (alarm) gold else coming, line, from = stopX(0f), to = stopX(count - 1f), width = LINE_WIDTH)
        drawRouteStep(gold, line, from = stopX(0f), to = stopX(gilded.value), width = LINE_WIDTH)
        route.answered.forEachIndexed { index, answered ->
            val state = if (answered || index < route.index) StopState.Done else StopState.Coming
            val color = if (answered) gold else coming
            if (index != route.index) drawStop(state, Offset(stopX(index.toFloat()), line), color, palette.nearGround, STOP_SCALE)
        }
        drawStop(StopState.Current, Offset(stopX(walk.value), line), gold, palette.nearGround, CURRENT_SCALE)
    }
    Mascot(
        if (alarm) MascotPose.Shocked else MascotPose.Think,
        unit * DOYEL,
        Modifier
            .offset {
                val x = (stopX(walk.value) - DOYEL / 2).coerceIn(0f, SCENE_WIDTH - DOYEL)
                IntOffset((unit * x).roundToPx(), (unit * (line - DOYEL - 8f)).roundToPx())
            }
            .graphicsLayer {
                val jump = hopAt(hop.value)
                translationY = -(unit * jump.lift).toPx()
                scaleY = jump.stretch
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
    )
    // The number of the question stands in its stop.
    Box(
        Modifier
            .offset {
                IntOffset(
                    (unit * (stopX(walk.value) - CURRENT_SIZE / 2)).roundToPx(),
                    (unit * (line - CURRENT_SIZE / 2)).roundToPx(),
                )
            }
            .size(unit * CURRENT_SIZE),
        contentAlignment = Alignment.Center,
    ) {
        CappedFontScale { Text(localDigits(route.index + 1), style = DeshTheme.typography.labelSmall, color = Ink, maxLines = 1) }
    }
}

/** The stops as buttons, each as wide as its share of the route. */
@Composable
private fun StopButtons(route: QuizRoute, onGoTo: (Int) -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth().height(STOPS_HEIGHT).padding(horizontal = ROUTE_INSET.dp)) {
        route.answered.forEachIndexed { index, _ ->
            val label = stringResource(R.string.round_go_to_question, localDigits(index + 1))
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(interactionSource = null, indication = null, role = Role.Button) { onGoTo(index) }
                    .semantics { contentDescription = label },
            )
        }
    }
}

/** The question itself, smaller when it is a long story. */
@Composable
internal fun QuestionText(prompt: String, modifier: Modifier = Modifier) {
    val type = DeshTheme.typography
    Text(
        prompt,
        style = when {
            prompt.length > VERY_LONG_PROMPT -> type.titleMedium
            prompt.length > LONG_PROMPT -> type.titleLarge
            else -> type.headline
        },
        color = DeshTheme.colors.textPrimary,
        modifier = modifier.semantics { heading() },
    )
}

/** The sky for the time left: noon, then sunset, then the red of the last minute. */
private fun skyAt(left: Float): ScenePalette =
    if (left > SUNSET_FROM) ScenePalette.Day
    else ScenePalette.blend(ScenePalette.Day, ScenePalette.Dusk, (SUNSET_FROM - left) / SUNSET_LENGTH)

private const val SECONDS_PER_MINUTE = 60
private const val HEADER_SHARE = 0.3f
private val HEADER_MIN = 176.dp
private val HEADER_FULL = 244.dp
private val SHEET_OVERLAP = 40.dp
private const val DESIGN_HEADER = 280f
private const val LINE_ABOVE_SHEET = 30f
private const val LINE_WIDTH = 9f
private const val ROUTE_INSET = 10f
private const val ROUTE_BED = 46f
private val RouteBed = Ink.copy(alpha = 0.6f)
private const val EVENT_SHADE = 0.72f
private const val EVENT_SHADE_HOLD = 0.45f
private const val STOP_SCALE = 0.64f
private const val CURRENT_SCALE = 0.96f
private const val CURRENT_SIZE = 36f
private const val DOYEL = 58f
private const val LINE_MILLIS = 260
private const val SLIDE_MILLIS = 200
private val SLIDE = 24.dp
private const val REDDEN_MILLIS = 600
private const val SECOND_MILLIS = 1000
private const val PULSE = 1.04f
private const val PULSE_MILLIS = 160
private const val UNTIMED_SUN = 0.8f
private const val SUNSET_FROM = 0.5f
private const val SUNSET_LENGTH = 0.4f
private val STOPS_ABOVE_SHEET = 56.dp
private val STOPS_HEIGHT = 48.dp
private const val LONG_PROMPT = 80
private const val VERY_LONG_PROMPT = 170
