package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.R
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.motionOn
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.drawLiveLandscape
import com.smartlab.deshbujhi.core.designsystem.scene.liveSkyLook
import com.smartlab.deshbujhi.core.designsystem.scene.rememberSkyClock
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import kotlinx.coroutines.delay

/**
 * What stands in for content that is on its way: the scene of the state screens with a sun that breathes.
 * It waits a moment, so a quick answer brings no flash of it.
 */
@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.state_loading)
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADING_WAIT_MILLIS)
        visible = true
    }
    Box(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp).semantics { contentDescription = label },
        contentAlignment = Alignment.TopCenter,
    ) {
        if (visible) {
            val breath = rememberBreath(from = 1f, to = 0.94f, millis = 900)
            BannerScene(Modifier.fillMaxWidth().height(230.dp).clip(Radius.xl), sunScale = breath)
        }
    }
}

/** A value that goes to and fro for as long as it is on screen, or rests at [from] without animations. */
@Composable
private fun rememberBreath(from: Float, to: Float, millis: Int): () -> Float {
    if (!motionOn()) return { from }
    val value = rememberInfiniteTransition(label = "breath").animateFloat(
        initialValue = from,
        targetValue = to,
        animationSpec = infiniteRepeatable(tween(millis), RepeatMode.Reverse),
        label = "breath",
    )
    return { value.value }
}

private const val LOADING_WAIT_MILLIS = 300L

/** The small pill under the text of a state screen, such as "অফলাইন". */
data class StatePill(@DrawableRes val iconRes: Int, val text: String)

/** The sky a state screen is painted under. */
enum class StateSky { Day, Dusk, Night }

@Composable
private fun StateSky.palette(): ScenePalette = when (this) {
    StateSky.Day -> scenePalette(ScenePalette.Day)
    StateSky.Dusk -> scenePalette(ScenePalette.Late)
    StateSky.Night -> ScenePalette.Night
}

/**
 * A state that takes the place of the content: the doyel in a landscape, a headline, a line or two,
 * an optional pill, and one or two buttons at the bottom. Empty lists, "no internet" and errors all
 * use it. With [edgeToEdge] it is a page of its own, whose sky runs under the status bar.
 */
@Composable
fun StateScreen(
    pose: MascotPose,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    sky: StateSky = StateSky.Day,
    pill: StatePill? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    edgeToEdge: Boolean = false,
) {
    val buttons: @Composable ColumnScope.() -> Unit = {
        if (actionLabel != null) DeshButton(actionLabel, onAction, Modifier.fillMaxWidth())
        if (secondaryLabel != null) {
            DeshButton(secondaryLabel, onSecondary, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
    if (edgeToEdge) {
        ScenePage(
            sheetTop = 520.dp,
            modifier = modifier,
            scene = {
                LandscapeScene(
                    level = STATE_LEVEL,
                    palette = sky.palette(),
                    sunX = 206f,
                    sunAbove = 250f,
                    sunRadius = 92f,
                    landmarkX = 140f,
                    palmX = null,
                    ground = 72f,
                    pose = pose,
                    poseSize = 128.dp,
                )
            },
            footer = buttons,
        ) { StateText(title, message, pill) }
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        BannerScene(
            Modifier.fillMaxWidth().height(230.dp).clip(Radius.xl),
            palette = sky.palette(),
            pose = pose,
            poseSize = 140.dp,
        )
        Spacer(Modifier.height(20.dp))
        StateText(title, message, pill)
        Spacer(Modifier.weight(1f))
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = buttons,
        )
    }
}

@Composable
private fun StateText(title: String, message: String, pill: StatePill?) {
    val c = DeshTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title,
            style = DeshTheme.typography.headline,
            color = c.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(message, style = DeshTheme.typography.bodyLarge, color = c.textSecondary)
        if (pill != null) {
            Tag(
                text = pill.text,
                container = c.surface,
                contentColor = c.textSecondary,
                iconRes = pill.iconRes,
                padding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** The school of the first level stands behind the states that fill the screen. */
private const val STATE_LEVEL = 1

/** A full-screen message with one action, for a state that has no page of its own in the design. */
@Composable
fun MessageScreen(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    pose: MascotPose = MascotPose.Think,
) {
    StateScreen(pose, title, message, modifier, actionLabel = actionLabel, onAction = onAction)
}

/** Something could not be loaded: "no internet" when [offline], otherwise the general error page. */
@Composable
fun FailedScreen(
    offline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    edgeToEdge: Boolean = false,
) {
    if (offline) {
        StateScreen(
            pose = MascotPose.Sleep,
            title = stringResource(R.string.state_offline_title),
            message = stringResource(R.string.state_offline_body),
            modifier = modifier,
            sky = StateSky.Night,
            actionLabel = stringResource(R.string.state_retry),
            onAction = onRetry,
            secondaryLabel = secondaryLabel,
            onSecondary = onSecondary,
            edgeToEdge = edgeToEdge,
        )
    } else {
        StateScreen(
            pose = MascotPose.Shocked,
            sky = StateSky.Dusk,
            title = stringResource(R.string.state_error_title),
            message = stringResource(R.string.state_error_body),
            modifier = modifier,
            actionLabel = stringResource(R.string.state_retry),
            onAction = onRetry,
            secondaryLabel = secondaryLabel,
            onSecondary = onSecondary,
            edgeToEdge = edgeToEdge,
        )
    }
}

/** A grey block that stands in for content while it loads, breathing softly. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, corner: Int = 24, round: Boolean = false) {
    val breath = rememberBreath(from = 1f, to = 0.45f, millis = 800)
    Box(
        modifier
            .graphicsLayer { alpha = breath() }
            .background(DeshTheme.colors.border, if (round) CircleShape else RoundedCornerShape(corner.dp)),
    )
}

/** The home screen while it loads: the sky of the day, and the shapes of the buttons and cards. */
@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    val look = liveSkyLook()
    val clock = rememberSkyClock(look)
    ScenePage(
        sheetTop = 546.dp,
        modifier = modifier,
        scene = {
            SceneCanvas(Modifier.fillMaxSize()) {
                drawLiveLandscape(look, clock.longValue, sheet = sceneHeight - SHEET_OVERLAP.toPx() * SCENE_WIDTH / size.width, landmark = null)
            }
        },
    ) {
        SkeletonBlock(Modifier.fillMaxWidth().height(56.dp), corner = 28)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) { SkeletonBlock(Modifier.weight(1f).height(62.dp), corner = 24) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(5) { SkeletonBlock(Modifier.weight(1f).height(50.dp), corner = 18) }
        }
    }
}
