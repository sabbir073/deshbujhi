package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.onBrandMuted
import com.smartlab.deshbujhi.core.designsystem.settleWhen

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
            .settleWhen(state == AnswerTileState.Selected)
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

