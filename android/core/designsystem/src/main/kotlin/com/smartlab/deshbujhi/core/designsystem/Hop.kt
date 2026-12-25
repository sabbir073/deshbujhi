package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.sin

/** Where the doyel is in a hop: how high above the ground in dp, and how flat it is pressed. */
@Immutable
data class Hop(val lift: Float, val stretch: Float)

/** The doyel [millis] after it jumped: an arc to the next stop, then a small squash where it lands. */
fun hopAt(millis: Float): Hop = when {
    millis <= 0f || millis >= HOP_MILLIS + LANDING_MILLIS -> Hop(0f, 1f)
    millis < HOP_MILLIS -> {
        val way = millis / HOP_MILLIS
        Hop(HOP_HEIGHT * 4f * way * (1f - way), 1f)
    }
    else -> {
        val landing = (millis - HOP_MILLIS) / LANDING_MILLIS
        Hop(0f, 1f - (1f - SQUASH) * sin(landing * PI.toFloat()))
    }
}

/** The way through the air, and the squash after it. */
const val HOP_MILLIS = 320
const val LANDING_MILLIS = 120
private const val HOP_HEIGHT = 28f
private const val SQUASH = 0.92f
