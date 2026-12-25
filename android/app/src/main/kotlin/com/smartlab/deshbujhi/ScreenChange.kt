package com.smartlab.deshbujhi

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene
import com.smartlab.deshbujhi.core.designsystem.DeshMotion

/** Marks a screen that fades but never slides. The opening picture must not move. */
internal const val STAYS_STILL = "stays_still"

/** Screens change along one line: the new one comes a little from the right, on the way back from the left. */
internal fun <T : Any> AnimatedContentTransitionScope<Scene<T>>.screenChange(forward: Boolean): ContentTransform {
    val fadeIn = fadeIn(tween(CHANGE_MILLIS - FADE_OUT_MILLIS, delayMillis = FADE_OUT_MILLIS))
    val fadeOut = fadeOut(tween(FADE_OUT_MILLIS))
    // The next screen fades in over the picture, which waits under it.
    if (staysStill(initialState) || staysStill(targetState)) return fadeIn(tween(CHANGE_MILLIS)) togetherWith ExitTransition.KeepUntilTransitionsFinished
    val side = if (forward) 1 else -1
    return (slideInHorizontally(tween(CHANGE_MILLIS, easing = DeshMotion.Ease)) { side * it / SHIFT_SHARE } + fadeIn) togetherWith
        (slideOutHorizontally(tween(CHANGE_MILLIS, easing = DeshMotion.Ease)) { -side * it / SHIFT_SHARE } + fadeOut)
}

private fun staysStill(scene: Scene<*>): Boolean = scene.entries.any { it.metadata[STAYS_STILL] == true }

private const val CHANGE_MILLIS = 300
private const val FADE_OUT_MILLIS = 90

// About 30 dp on a usual phone.
private const val SHIFT_SHARE = 13
