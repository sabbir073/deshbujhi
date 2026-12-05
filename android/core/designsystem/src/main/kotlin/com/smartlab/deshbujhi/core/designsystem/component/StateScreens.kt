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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.R
import com.smartlab.deshbujhi.core.designsystem.Radius

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = DeshTheme.colors.primary)
    }
}

/** The small pill under the text of a state screen, such as "অফলাইন". */
data class StatePill(@DrawableRes val iconRes: Int, val text: String, val muted: Boolean = false)

/**
 * The full-screen state of the design: the mascot, a headline, a line or two,
 * an optional pill, and one or two buttons at the bottom. Empty lists, "no
 * internet" and errors all use it.
 */
@Composable
fun StateScreen(
    pose: MascotPose,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    pill: StatePill? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    /** White text and a gold button, for a screen with the indigo hero behind it. */
    onHero: Boolean = false,
) {
    val c = DeshTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(pose, 180.dp)
            Text(
                title,
                style = DeshTheme.typography.headline,
                color = if (onHero) c.textOnPrimary else c.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 340.dp),
            )
            Text(
                message,
                style = DeshTheme.typography.bodyLarge,
                color = if (onHero) c.textOnPrimary.copy(alpha = 0.85f) else c.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
            if (pill != null) {
                val container = when {
                    onHero -> Color.White.copy(alpha = 0.15f)
                    pill.muted -> c.surfaceMuted
                    else -> c.goldSoft
                }
                val content = when {
                    onHero -> c.textOnPrimary
                    pill.muted -> c.textTertiary
                    else -> c.goldStrong
                }
                Tag(
                    text = pill.text,
                    container = container,
                    contentColor = content,
                    iconRes = pill.iconRes,
                    iconTint = if (onHero) c.gold else content,
                    padding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (actionLabel != null) {
                DeshButton(
                    actionLabel,
                    onAction,
                    Modifier.fillMaxWidth(),
                    style = if (onHero) DeshButtonStyle.Gold else DeshButtonStyle.Primary,
                )
            }
            if (secondaryLabel != null) {
                DeshButton(secondaryLabel, onSecondary, style = DeshButtonStyle.Ghost, size = DeshButtonSize.Medium)
            }
        }
    }
}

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
) {
    if (offline) {
        StateScreen(
            pose = MascotPose.Sleep,
            title = stringResource(R.string.state_offline_title),
            message = stringResource(R.string.state_offline_body),
            modifier = modifier,
            pill = StatePill(DeshIcons.WifiOff, stringResource(R.string.state_offline_pill)),
            actionLabel = stringResource(R.string.state_retry),
            onAction = onRetry,
            secondaryLabel = secondaryLabel,
            onSecondary = onSecondary,
        )
    } else {
        StateScreen(
            pose = MascotPose.Shocked,
            title = stringResource(R.string.state_error_title),
            message = stringResource(R.string.state_error_body),
            modifier = modifier,
            actionLabel = stringResource(R.string.state_retry),
            onAction = onRetry,
            secondaryLabel = secondaryLabel,
            onSecondary = onSecondary,
        )
    }
}

/** A grey block that stands in for content while it loads, breathing softly. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, corner: Int = 24, round: Boolean = false) {
    val pulse = rememberInfiniteTransition(label = "skeleton")
    val alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
        label = "alpha",
    )
    Box(
        modifier
            .alpha(alpha)
            .background(DeshTheme.colors.border, if (round) CircleShape else RoundedCornerShape(corner.dp)),
    )
}

/** The home screen while it loads: the shapes of the header, the pills and the cards. */
@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(Modifier.size(48.dp), round = true)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.size(width = 80.dp, height = 12.dp), corner = 6)
                SkeletonBlock(Modifier.size(width = 130.dp, height = 18.dp), corner = 8)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            repeat(4) { SkeletonBlock(Modifier.size(width = 70.dp, height = 32.dp), corner = 16) }
        }
        for (height in listOf(190, 76, 116, 76)) {
            SkeletonBlock(Modifier.fillMaxWidth().height(height.dp))
        }
    }
}
