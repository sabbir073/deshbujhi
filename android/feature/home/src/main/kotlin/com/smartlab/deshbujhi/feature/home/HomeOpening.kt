package com.smartlab.deshbujhi.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.smartlab.deshbujhi.core.designsystem.DeshMotion
import com.smartlab.deshbujhi.core.designsystem.HOP_MILLIS
import com.smartlab.deshbujhi.core.designsystem.LANDING_MILLIS
import com.smartlab.deshbujhi.core.designsystem.motionOn

/** Home opens with a small movement once, when the app starts. After that it simply stands there. */
private var opened = false

/** The milliseconds of the opening of home, to be read while drawing. At its end when there is nothing to play. */
@Composable
internal fun rememberHomeOpening(): () -> Float {
    val plays = remember { !opened } && motionOn()
    val time = remember { Animatable(if (plays) 0f else OPENING_MILLIS.toFloat()) }
    LaunchedEffect(Unit) {
        opened = true
        time.animateTo(OPENING_MILLIS.toFloat(), tween(OPENING_MILLIS, easing = LinearEasing))
    }
    return { time.value }
}

/** The size of a ring around the sun. The inner one, number 2, grows first and the widest last. */
internal fun openingRing(ring: Int, millis: Float): Float {
    val way = ((millis - (LAST_RING - ring) * RING_DELAY) / RING_MILLIS).coerceIn(0f, 1f)
    return RING_FROM + (1f - RING_FROM) * DeshMotion.Ease.transform(way)
}

/** How far the doyel is on its way from the last stop, from 0 to 1. */
internal fun openingWalk(millis: Float): Float = ((millis - HOP_AT) / HOP_MILLIS).coerceIn(0f, 1f)

/** The moment of the hop that belongs to [millis] of the opening. */
internal fun openingHop(millis: Float): Float = millis - HOP_AT

private const val LAST_RING = 2
private const val RING_DELAY = 80f
private const val RING_MILLIS = 360f
private const val RING_FROM = 0.9f

// The doyel waits until the opening screen has faded away.
private const val HOP_AT = 280f
internal const val OPENING_MILLIS = 280 + HOP_MILLIS + LANDING_MILLIS
