package com.smartlab.deshbujhi.core.designsystem

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.LifecycleResumeEffect

/** How things move in the game: quick to start, soft to land. */
object DeshMotion {
    val Ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** For things that were picked or that land: one small bounce. */
    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 0.7f, stiffness = 380f)
}

/** False when the player removed animations in the settings of the phone. */
@Composable
fun motionOn(): Boolean {
    var on by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    // The setting may change while the app is in the background.
    LifecycleResumeEffect(Unit) {
        on = ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose { }
    }
    return on
}

/** The light tick of the game; does nothing when the player turned it off. */
@Composable
fun rememberTick(): () -> Unit {
    val enabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    return remember(enabled, haptics) {
        { if (enabled) haptics.performHapticFeedback(HapticFeedbackType.ContextClick) }
    }
}

/** What was just picked presses in a little and settles back. */
@Composable
fun Modifier.settleWhen(picked: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    val before = remember { booleanArrayOf(picked) }
    LaunchedEffect(picked) {
        val fresh = picked && !before[0]
        before[0] = picked
        if (fresh) {
            scale.snapTo(PRESSED)
            scale.animateTo(1f, DeshMotion.settle())
        } else {
            scale.snapTo(1f)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private const val PRESSED = 0.98f

/**
 * Lets text grow only up to [max] times. For words in a place of a fixed height, such as the scene
 * above a sheet. Text the player has to read keeps growing with the setting of the phone.
 */
@Composable
fun CappedFontScale(max: Float = 1.3f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= max) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, max), content = content)
    }
}
