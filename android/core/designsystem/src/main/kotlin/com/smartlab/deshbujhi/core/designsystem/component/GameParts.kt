package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.onBrandMuted
import com.smartlab.deshbujhi.core.designsystem.onGold

private val TileShape = RoundedCornerShape(22.dp)
private val TileCorner = 22.dp

/** The states of the Figma "Answer tile". The last three appear only after the round is marked. */
enum class AnswerTileState { Default, Selected, Correct, Wrong, MissedCorrect }

/** The colour of the text on an [AnswerTile]. */
@Composable
@ReadOnlyComposable
fun answerTextColor(state: AnswerTileState): Color =
    if (state == AnswerTileState.Selected) DeshTheme.colors.textOnPrimary else DeshTheme.colors.textPrimary

/**
 * An answer option: a letter or number, the text, and after marking an icon,
 * so right and wrong never depend on colour alone.
 */
@Composable
fun AnswerTile(
    state: AnswerTileState,
    modifier: Modifier = Modifier,
    badge: String? = null,
    contentPadding: Dp = 14.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val c = DeshTheme.colors
    val fill by animateColorAsState(
        when (state) {
            AnswerTileState.Selected -> c.primary
            AnswerTileState.Correct -> c.successSoft
            AnswerTileState.Wrong -> c.dangerSoft
            else -> c.surface
        },
        tween(FILL_MILLIS),
        label = "answer",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(TileShape)
            .background(fill)
            .then(if (state == AnswerTileState.MissedCorrect) Modifier.dashedBorder(c.success, 2.dp, TileCorner) else Modifier)
            .padding(horizontal = 20.dp, vertical = contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (badge != null) AnswerBadge(badge, state)
        content()
        when (state) {
            AnswerTileState.Selected ->
                Icon(painterResource(DeshIcons.Check), null, tint = c.textOnPrimary, modifier = Modifier.size(24.dp))
            AnswerTileState.Correct, AnswerTileState.MissedCorrect ->
                Icon(painterResource(DeshIcons.CheckCircleFilled), null, tint = c.success, modifier = Modifier.size(24.dp))
            AnswerTileState.Wrong ->
                Icon(painterResource(DeshIcons.CancelFilled), null, tint = c.danger, modifier = Modifier.size(24.dp))
            AnswerTileState.Default -> Unit
        }
    }
}

/** The letter or number in front of an answer. */
@Composable
fun AnswerBadge(label: String, state: AnswerTileState, modifier: Modifier = Modifier) {
    val c = DeshTheme.colors
    val color = when (state) {
        AnswerTileState.Selected -> c.onBrandMuted
        AnswerTileState.Correct, AnswerTileState.MissedCorrect -> c.success
        AnswerTileState.Wrong -> c.danger
        AnswerTileState.Default -> c.textSecondary
    }
    Text(label, style = DeshTheme.typography.titleSmall, color = color, modifier = modifier.widthIn(min = 20.dp))
}

private const val FILL_MILLIS = 120

fun Modifier.dashedBorder(color: Color, width: Dp, corner: Dp): Modifier = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(corner.toPx() - stroke / 2),
        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}

/** Green, then gold in the last three minutes, then red in the last one. */
enum class TimerState { Calm, Warning, LastMinute }

/** The round timer pill: a ring that empties as time runs out, and the time left. */
@Composable
fun TimerPill(
    time: String,
    fractionLeft: Float,
    state: TimerState,
    modifier: Modifier = Modifier,
) {
    val c = DeshTheme.colors
    val (fill, outline, ring) = when (state) {
        TimerState.Calm -> Triple(c.surface, c.border, c.success)
        TimerState.Warning -> Triple(c.goldSoft, c.gold, c.gold)
        TimerState.LastMinute -> Triple(c.dangerSoft, c.danger, c.danger)
    }
    val track = c.border
    Row(
        modifier = modifier
            .background(fill, Radius.full)
            .border(2.dp, outline, Radius.full)
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(Modifier.size(32.dp)) {
            val stroke = 4.dp.toPx()
            val inset = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, inset, arc, style = Stroke(stroke))
            drawArc(ring, -90f, 360f * fractionLeft.coerceIn(0f, 1f), false, inset, arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text(time, style = DeshTheme.typography.titleMedium, color = c.textPrimary)
    }
}

enum class QuestionDotState { Empty, Answered, Current, Correct, Wrong }

/** One numbered box of the question navigator. */
@Composable
fun QuestionDot(number: String, state: QuestionDotState, modifier: Modifier = Modifier) {
    val c = DeshTheme.colors
    val shape = RoundedCornerShape(10.dp)
    val (fill, outline, text) = when (state) {
        QuestionDotState.Empty -> Triple(c.surface, c.border, c.textSecondary)
        QuestionDotState.Answered -> Triple(c.primary, null, c.textOnPrimary)
        QuestionDotState.Current -> Triple(c.surface, c.primary, c.textBrand)
        QuestionDotState.Correct -> Triple(c.success, null, c.textOnPrimary)
        QuestionDotState.Wrong -> Triple(c.danger, null, c.textOnPrimary)
    }
    Box(
        modifier = modifier
            .background(fill, shape)
            .then(if (outline != null) Modifier.border(2.dp, outline, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(number, style = DeshTheme.typography.labelMedium, color = text, maxLines = 1)
    }
}

enum class RoundNodeState { Passed, Open, Locked }

/** A stop on the level path: a round button with its name and, below, stars or a hint. */
@Composable
fun RoundNode(
    label: String,
    state: RoundNodeState,
    modifier: Modifier = Modifier,
    stars: Int = 0,
    hint: String? = null,
) {
    val c = DeshTheme.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val (fill, icon) = when (state) {
            RoundNodeState.Passed -> c.gold to DeshIcons.Check
            RoundNodeState.Open -> c.primary to DeshIcons.Play
            RoundNodeState.Locked -> c.surfaceMuted to DeshIcons.Lock
        }
        val tint = when (state) {
            RoundNodeState.Passed -> c.onGold
            RoundNodeState.Open -> c.textOnPrimary
            RoundNodeState.Locked -> c.textTertiary
        }
        Box {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(fill, Radius.full)
                    .then(if (state == RoundNodeState.Open) Modifier.border(6.dp, c.primarySoft, Radius.full) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(40.dp))
            }
        }
        Text(
            label,
            style = DeshTheme.typography.labelMedium,
            color = if (state == RoundNodeState.Locked) c.textTertiary else c.textPrimary,
        )
        when {
            state == RoundNodeState.Passed -> StarRow(stars)
            hint != null -> Text(
                hint,
                style = DeshTheme.typography.caption,
                color = if (state == RoundNodeState.Open) c.textBrand else c.textTertiary,
            )
        }
    }
}

