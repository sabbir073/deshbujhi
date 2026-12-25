package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.LocalHapticsEnabled
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.onStatus

/** The button variants. Strong is the dark ink button, which turns gold in dark mode. */
enum class DeshButtonStyle { Primary, Gold, Strong, Neutral, Success, Danger, Ghost }

enum class DeshButtonSize(internal val height: Dp, internal val sidePadding: Dp) {
    Large(height = 52.dp, sidePadding = 16.dp),
    Medium(height = 48.dp, sidePadding = 14.dp),
}

private const val PRESS_MILLIS = 90
private const val PRESSED_SCALE = 0.97f
private const val DISABLED_ALPHA = 0.4f
private const val LARGE_FONT = 1.3f

@Composable
private fun DeshButtonStyle.colors(): Pair<Color, Color> {
    val c = DeshTheme.colors
    return when (this) {
        DeshButtonStyle.Primary -> c.primary to c.textOnPrimary
        DeshButtonStyle.Gold -> c.gold to c.onGold
        DeshButtonStyle.Strong -> if (c.isDark) c.gold to c.onGold else Ink to Color.White
        DeshButtonStyle.Neutral -> c.surface to c.textPrimary
        DeshButtonStyle.Success -> c.success to c.onStatus
        DeshButtonStyle.Danger -> c.danger to c.onStatus
        DeshButtonStyle.Ghost -> Color.Transparent to c.textBrand
    }
}

/** Shrinks its content a little while the finger is down, the pressed state of every tile and button. */
@Composable
fun Modifier.pressScale(interaction: InteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, tween(PRESS_MILLIS), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** The flat round button of the design, with a light haptic tick. */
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
    /** Replaces the fill of the style, for the colour of a special day. */
    containerColor: Color? = null,
) {
    val (styleFace, styleContent) = style.colors()
    val face = containerColor ?: styleFace
    val content = contentColor ?: styleContent
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalHapticsEnabled.current
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .pressScale(interaction)
            // The height grows with the text size, so a large font is never cut off.
            .defaultMinSize(minWidth = 72.dp, minHeight = size.height)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(Radius.full)
            .background(face)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(horizontal = size.sidePadding, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) {
                Icon(
                    painterResource(iconRes),
                    contentDescription = null,
                    tint = if (tintIcon) content else Color.Unspecified,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            // One line that shrinks a little when it must, so buttons side by side keep one height.
            // Only a player who set a large font on the phone gets a second line.
            FittingText(
                text = text,
                style = if (size == DeshButtonSize.Large) DeshTheme.typography.labelLarge else DeshTheme.typography.labelMedium,
                color = content,
                maxLines = if (LocalDensity.current.fontScale > LARGE_FONT) 2 else 1,
                minSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
