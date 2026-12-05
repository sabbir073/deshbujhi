package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.LocalHapticsEnabled
import com.smartlab.deshbujhi.core.designsystem.onGold

/** The button variants of the Figma "Button" component. Neutral is its "Secondary". */
enum class DeshButtonStyle { Primary, Gold, Neutral, Success, Danger, Ghost }

enum class DeshButtonSize(internal val face: Dp, internal val corner: Dp, internal val sidePadding: Dp) {
    Large(face = 56.dp, corner = 18.dp, sidePadding = 24.dp),
    Medium(face = 44.dp, corner = 14.dp, sidePadding = 16.dp),
}

private const val PRESS_MILLIS = 70
private const val DISABLED_ALPHA = 0.5f

private data class ButtonColors(val face: Color, val edge: Color, val content: Color, val outline: Color?, val edgeHeight: Dp)

@Composable
private fun DeshButtonStyle.colors(): ButtonColors {
    val c = DeshTheme.colors
    return when (this) {
        DeshButtonStyle.Primary -> ButtonColors(c.primary, c.primaryStrong, c.textOnPrimary, null, 4.dp)
        DeshButtonStyle.Gold -> ButtonColors(c.gold, c.goldStrong, c.onGold, null, 4.dp)
        DeshButtonStyle.Neutral -> ButtonColors(c.surface, c.borderStrong, c.textBrand, c.border, 3.dp)
        DeshButtonStyle.Success -> ButtonColors(c.success, c.successStrong, c.textOnPrimary, null, 4.dp)
        DeshButtonStyle.Danger -> ButtonColors(c.danger, c.dangerStrong, c.textOnPrimary, null, 4.dp)
        DeshButtonStyle.Ghost -> ButtonColors(Color.Transparent, Color.Transparent, c.textBrand, null, 0.dp)
    }
}

/**
 * The game button of the design: a face that sits on a darker edge and sinks
 * onto it while pressed, with a light haptic tick.
 */
@Composable
fun DeshButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DeshButtonStyle = DeshButtonStyle.Primary,
    size: DeshButtonSize = DeshButtonSize.Large,
    enabled: Boolean = true,
    iconRes: Int? = null,
    /** False for a logo that brings its own colours. */
    tintIcon: Boolean = true,
    /** Replaces the label colour of the style, where a screen calls for it. */
    contentColor: Color? = null,
) {
    val colors = style.colors().let { if (contentColor != null) it.copy(content = contentColor) else it }
    val faceHeight = size.face
    val corner = size.corner
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalHapticsEnabled.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(
        targetValue = if (pressed) colors.edgeHeight else 0.dp,
        animationSpec = tween(PRESS_MILLIS),
        label = "press",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 72.dp)
            .height(size.face + colors.edgeHeight)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
            ) {
                if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .drawBehind {
                val face = Size(this.size.width, faceHeight.toPx())
                val radius = CornerRadius(corner.toPx())
                if (colors.edgeHeight > 0.dp) {
                    drawRoundRect(colors.edge, Offset(0f, colors.edgeHeight.toPx()), face, radius)
                }
                drawRoundRect(colors.face, Offset(0f, sink.toPx()), face, radius)
                if (colors.outline != null) {
                    val stroke = 2.dp.toPx()
                    drawRoundRect(
                        color = colors.outline,
                        topLeft = Offset(stroke / 2, sink.toPx() + stroke / 2),
                        size = Size(face.width - stroke, face.height - stroke),
                        cornerRadius = CornerRadius(radius.x - stroke / 2),
                        style = Stroke(stroke),
                    )
                }
            }
            .padding(bottom = colors.edgeHeight)
            .offset(y = sink)
            .padding(horizontal = size.sidePadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = null,
                    tint = if (tintIcon) colors.content else Color.Unspecified,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = if (size == DeshButtonSize.Large) DeshTheme.typography.labelLarge else DeshTheme.typography.labelMedium,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
