package com.smartlab.deshbujhi.feature.round

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.Medal
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Badge

/** The celebration of a level passed for the first time: the new name, the badge and the rewards. */
@Composable
internal fun LevelUpContent(
    state: ResultUiState.Ready,
    continueLabel: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    val colors = DeshTheme.colors
    val title = state.levelCommentTitle.orEmpty()

    Box(modifier.fillMaxSize().background(HeroBrush)) {
        // The design has a status bar of 36dp; on a taller one the confetti moves down with the content.
        val statusBar = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
        Confetti(topShift = (statusBar - DESIGN_STATUS_BAR).coerceAtLeast(0.dp), Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.levelup_done, localDigits(result.levelNumber)),
                    style = DeshTheme.typography.labelLarge,
                    color = colors.gold,
                )
                Mascot(MascotPose.Trophy, size = 200.dp)
                if (title.isNotBlank()) {
                    Text(stringResource(R.string.levelup_you_are), style = DeshTheme.typography.bodyLarge, color = Color.White)
                }
                Text(
                    title.ifBlank { stringResource(R.string.levelup_fallback_title) },
                    style = DeshTheme.typography.display,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                state.newBadges.forEach { NewBadgeRow(it) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // A replay that beat no best brings no points, and a tile of zero is no reward.
                    if (result.xpAwarded > 0) {
                        RewardTile(
                            DeshIcons.BoltFilled,
                            colors.gold,
                            "+" + localDigits(result.xpAwarded),
                            stringResource(R.string.result_xp),
                            Modifier.weight(1f),
                        )
                    }
                    if (result.coinsAwarded > 0) {
                        RewardTile(
                            DeshIcons.PaidFilled,
                            colors.gold,
                            "+" + localDigits(result.coinsAwarded),
                            stringResource(R.string.result_coins),
                            Modifier.weight(1f),
                        )
                    }
                    if (state.newOfficeCards > 0) {
                        RewardTile(
                            DeshIcons.StyleFilled,
                            colors.coral,
                            "+" + localDigits(state.newOfficeCards),
                            stringResource(R.string.levelup_office_cards),
                            Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
                DeshButton(continueLabel, onContinue, Modifier.fillMaxWidth(), style = DeshButtonStyle.Gold)
            }
        }
    }
}

/** A badge the round has just earned, on the dark background of the result screens. */
@Composable
internal fun NewBadgeRow(badge: Badge, modifier: Modifier = Modifier) {
    val english = LocalConfiguration.current.locales[0].language == "en"
    Row(
        modifier = modifier
            .background(Color.White.copy(alpha = PANEL_ALPHA), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Medal(badge.icon, badge.color, 48.dp)
        Column {
            Text(stringResource(R.string.levelup_new_badge), style = DeshTheme.typography.caption, color = Color.White)
            Text(
                if (english && badge.titleEn.isNotBlank()) badge.titleEn else badge.titleBn,
                style = DeshTheme.typography.titleSmall,
                color = Color.White,
            )
        }
    }
}

/** One paper of the confetti, placed on the 412 wide frame of the design. */
private class Paper(val x: Float, val y: Float, val turn: Float, val color: Color, val width: Float, val height: Float)

private val Gold = Color(0xFFFFC233)
private val Coral = Color(0xFFFF6B5B)
private val Green = Color(0xFF1FB874)
private val Blue = Color(0xFF2FA8F5)
private val Lilac = Color(0xFFB9A8FF)

private val Papers = listOf(
    Paper(92.4f, 252.9f, 69f, Gold, 8.9f, 14.5f),
    Paper(242.4f, 230.3f, -68f, Coral, 9.0f, 10.6f),
    Paper(37.9f, 274.7f, -28f, Green, 7.7f, 16.3f),
    Paper(219.2f, 271.6f, 62f, Blue, 7.4f, 15.4f),
    Paper(393.7f, 108.2f, -79f, Color.White, 7.1f, 10.4f),
    Paper(162.8f, 299.7f, 56f, Lilac, 8.7f, 17.6f),
    Paper(391.5f, 254.6f, 59f, Gold, 10.0f, 12.2f),
    Paper(61.0f, 392.7f, 31f, Coral, 7.4f, 14.4f),
    Paper(365.3f, 165.7f, 76f, Green, 8.1f, 12.8f),
    Paper(239.9f, 237.5f, 48f, Blue, 11.3f, 13.8f),
    Paper(84.8f, 257.1f, 66f, Color.White, 10.6f, 15.2f),
    Paper(274.1f, 337.6f, 16f, Lilac, 6.5f, 10.4f),
    Paper(202.9f, 251.6f, 11f, Gold, 11.7f, 12.6f),
    Paper(109.8f, 167.1f, 11f, Coral, 11.0f, 13.6f),
    Paper(306.9f, 428.1f, 41f, Green, 10.5f, 11.1f),
    Paper(309.3f, 327.3f, -65f, Blue, 11.8f, 17.4f),
    Paper(144.3f, 157.2f, 32f, Color.White, 9.3f, 10.2f),
    Paper(115.0f, 464.6f, -43f, Lilac, 8.4f, 15.5f),
    Paper(181.1f, 103.0f, -15f, Gold, 6.0f, 12.9f),
    Paper(243.6f, 254.2f, -67f, Coral, 11.9f, 13.7f),
    Paper(114.6f, 69.7f, -71f, Green, 6.8f, 16.3f),
    Paper(271.5f, 429.6f, -36f, Blue, 6.9f, 15.7f),
    Paper(9.6f, 101.8f, 60f, Color.White, 7.4f, 16.6f),
    Paper(345.0f, 122.1f, -60f, Lilac, 6.1f, 14.3f),
    Paper(195.5f, 93.8f, 40f, Gold, 9.0f, 10.4f),
    Paper(315.9f, 124.6f, 37f, Coral, 8.1f, 11.8f),
    Paper(39.7f, 232.7f, -22f, Green, 7.0f, 10.0f),
    Paper(4.8f, 385.2f, 15f, Blue, 6.7f, 13.8f),
    Paper(372.0f, 370.2f, 29f, Color.White, 8.7f, 15.9f),
    Paper(32.7f, 437.6f, 25f, Lilac, 9.8f, 12.1f),
)

/** The glow behind the mascot and the confetti, which falls into place once. */
@Composable
private fun Confetti(topShift: Dp, modifier: Modifier = Modifier) {
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(FALL_MILLIS, easing = FastOutSlowInEasing)) }

    Canvas(modifier) {
        val unit = size.width / DESIGN_WIDTH
        val shift = topShift.toPx()
        val glowCentre = Offset(size.width / 2, GLOW_CENTRE_Y * unit + shift)
        drawCircle(
            Brush.radialGradient(
                listOf(Gold.copy(alpha = GLOW_ALPHA), Color.Transparent),
                center = glowCentre,
                radius = GLOW_RADIUS * unit,
            ),
            radius = GLOW_RADIUS * unit,
            center = glowCentre,
        )
        val drop = (1f - fall.value) * FALL_DISTANCE * unit
        Papers.forEach { paper ->
            val centre = Offset(paper.x * unit, paper.y * unit + shift - drop)
            val paperSize = Size(paper.width * unit, paper.height * unit)
            rotate(paper.turn, centre) {
                drawRoundRect(
                    color = paper.color,
                    topLeft = Offset(centre.x - paperSize.width / 2, centre.y - paperSize.height / 2),
                    size = paperSize,
                    cornerRadius = CornerRadius(2f * unit),
                    alpha = fall.value,
                )
            }
        }
    }
}

private const val DESIGN_WIDTH = 412f
private val DESIGN_STATUS_BAR = 36.dp
private const val GLOW_CENTRE_Y = 260f
private const val GLOW_RADIUS = 150f
private const val GLOW_ALPHA = 0.35f
private const val FALL_MILLIS = 700
private const val FALL_DISTANCE = 120f
private const val PANEL_ALPHA = 0.12f
