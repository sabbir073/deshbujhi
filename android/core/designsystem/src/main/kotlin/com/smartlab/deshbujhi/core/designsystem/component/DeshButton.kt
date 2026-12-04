package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.MascotInk
import com.smartlab.deshbujhi.core.designsystem.Radius

enum class DeshButtonStyle { Primary, Gold, Neutral, Success, Danger }

private val FaceHeight = 52.dp
private val EdgeHeight = 4.dp
private const val PRESS_MILLIS = 70
private const val DISABLED_ALPHA = 0.5f

private data class ButtonColors(val face: Color, val edge: Color, val content: Color, val outline: Color?)

@Composable
private fun DeshButtonStyle.colors(): ButtonColors {
    val c = DeshTheme.colors
    return when (this) {
        DeshButtonStyle.Primary -> ButtonColors(c.primary, c.primaryStrong, c.textOnPrimary, null)
        DeshButtonStyle.Gold -> ButtonColors(c.gold, c.goldStrong, MascotInk, null)
        DeshButtonStyle.Neutral -> ButtonColors(c.surface, c.borderStrong, c.textBrand, c.border)
        DeshButtonStyle.Success -> ButtonColors(c.success, c.successStrong, c.textOnPrimary, null)
        DeshButtonStyle.Danger -> ButtonColors(c.danger, c.dangerStrong, c.textOnPrimary, null)
    }
}

/**
 * The game button of the design: a face that sits on a darker 4dp edge and sinks
 * onto it while pressed, with a light haptic tick.
 */
@Composable
fun DeshButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: DeshButtonStyle = DeshButtonStyle.Primary,
    enabled: Boolean = true,
    iconRes: Int? = null,
) {
    val colors = style.colors()
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(
        targetValue = if (pressed) EdgeHeight else 0.dp,
        animationSpec = tween(PRESS_MILLIS),
        label = "press",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 96.dp)
            .height(FaceHeight + EdgeHeight)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = EdgeHeight)
                .background(colors.edge, Radius.lg),
        )
        Box(
            modifier = Modifier
                .height(FaceHeight)
                .offset(y = sink)
                .background(colors.face, Radius.lg)
                .then(
                    if (colors.outline != null) {
                        Modifier.border(BorderStroke(1.5.dp, colors.outline), Radius.lg)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iconRes != null) {
                    Icon(painterResource(iconRes), contentDescription = null, tint = colors.content, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = DeshTheme.typography.labelLarge,
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
