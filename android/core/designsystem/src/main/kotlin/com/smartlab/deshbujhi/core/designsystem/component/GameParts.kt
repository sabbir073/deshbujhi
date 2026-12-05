package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private val TileShape = RoundedCornerShape(18.dp)
private val TileCorner = 18.dp

/** The states of the Figma "Answer tile". The last three appear only after the round is marked. */
enum class AnswerTileState { Default, Selected, Correct, Wrong, MissedCorrect }

/**
 * An answer option: a letter or number badge, the text, and after marking an icon,
 * so right and wrong never depend on colour alone.
 */
@Composable
fun AnswerTile(
    state: AnswerTileState,
    modifier: Modifier = Modifier,
    badge: String? = null,
    contentPadding: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val c = DeshTheme.colors
    val fill = when (state) {
        AnswerTileState.Selected -> c.primarySoft
        AnswerTileState.Correct -> c.successSoft
        AnswerTileState.Wrong -> c.dangerSoft
        else -> c.surface
    }
    val outline = when (state) {
        AnswerTileState.Default -> c.border
        AnswerTileState.Selected -> c.primary
        AnswerTileState.Wrong -> c.danger
        else -> c.success
    }
    // Only tiles the player can still press sit on an edge.
    val edge = when (state) {
        AnswerTileState.Default -> c.borderStrong to 3.dp
        AnswerTileState.Selected -> c.primaryStrong to 4.dp
        else -> null
    }

    Box(modifier.then(if (edge != null) Modifier.padding(bottom = edge.second) else Modifier)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (edge != null) Modifier.pressEdge(edge.first, edge.second, TileCorner) else Modifier)
                .clip(TileShape)
                .background(fill)
                .then(
                    if (state == AnswerTileState.MissedCorrect) {
                        Modifier.dashedBorder(outline, 2.dp, TileCorner)
                    } else {
                        Modifier.border(2.dp, outline, TileShape)
                    },
                )
                .padding(horizontal = 14.dp, vertical = contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (badge != null) AnswerBadge(badge, state)
            content()
            when (state) {
                AnswerTileState.Correct, AnswerTileState.MissedCorrect ->
                    Icon(painterResource(DeshIcons.CheckCircleFilled), null, tint = c.success, modifier = Modifier.size(24.dp))
                AnswerTileState.Wrong ->
                    Icon(painterResource(DeshIcons.CancelFilled), null, tint = c.danger, modifier = Modifier.size(24.dp))
                else -> Unit
            }
        }
    }
}

@Composable
fun AnswerBadge(label: String, state: AnswerTileState, modifier: Modifier = Modifier) {
    val c = DeshTheme.colors
    val fill = when (state) {
        AnswerTileState.Selected -> c.primary
        AnswerTileState.Correct -> c.success
        AnswerTileState.Wrong -> c.danger
        else -> c.surfaceMuted
    }
    val filled = state == AnswerTileState.Selected || state == AnswerTileState.Correct || state == AnswerTileState.Wrong
    Box(modifier.size(40.dp).background(fill, Radius.md), contentAlignment = Alignment.Center) {
        Text(label, style = DeshTheme.typography.labelLarge, color = if (filled) c.textOnPrimary else c.textPrimary)
    }
}

/** Draws the flat "press" shadow of the design under a shape: the same shape, moved down. */
fun Modifier.pressEdge(color: Color, height: Dp, corner: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        topLeft = Offset(0f, height.toPx()),
        size = size,
        cornerRadius = CornerRadius(corner.toPx()),
    )
}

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
        val (fill, edge, icon) = when (state) {
            RoundNodeState.Passed -> Triple(c.gold, c.goldStrong, DeshIcons.Check)
            RoundNodeState.Open -> Triple(c.primary, c.primaryStrong, DeshIcons.Play)
            RoundNodeState.Locked -> Triple(c.surfaceMuted, c.borderStrong, DeshIcons.Lock)
        }
        val tint = when (state) {
            RoundNodeState.Passed -> c.textOnPrimary
            RoundNodeState.Open -> c.textOnPrimary
            RoundNodeState.Locked -> c.textTertiary
        }
        Box(Modifier.padding(bottom = 4.dp)) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .pressEdge(edge, if (state == RoundNodeState.Locked) 3.dp else 4.dp, 42.dp)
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

