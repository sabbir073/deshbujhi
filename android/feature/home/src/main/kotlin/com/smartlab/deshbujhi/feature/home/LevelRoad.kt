package com.smartlab.deshbujhi.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import kotlin.math.hypot

/** A place on the road: the middle of the road and half of its width there, in scene units. */
internal data class RoadPoint(val x: Float, val y: Float, val half: Float) {
    val offset: Offset get() = Offset(x, y)

    /** Everything on the road gets smaller with the distance, as the road does. */
    val scale: Float get() = half / NEAREST_HALF
}

/**
 * The road of a level: it starts at the lower edge, winds past every round and ends at the landmark.
 * Things far away are small, so the road narrows on its way up.
 */
internal class LevelRoad(rounds: Int, height: Float) {
    private val down = height / DESIGN_HEIGHT

    /** The height of the first round: on a short phone it still stands clear of the button. */
    private val nearest = minOf(DesignStops.first().y * down, height - BUTTON_ROOM)

    /** The rounds, first one nearest. */
    val stops: List<RoadPoint> = List(rounds) { index ->
        // Where this round is on the five stops the road was drawn for.
        val at = if (rounds <= 1) 0f else index * (DesignStops.lastIndex).toFloat() / (rounds - 1)
        val lower = DesignStops[at.toInt()]
        val upper = DesignStops[(at.toInt() + 1).coerceAtMost(DesignStops.lastIndex)]
        val part = at - at.toInt()
        fun mix(from: Float, to: Float) = from + (to - from) * part
        val side = if (index % 2 == 0) -1 else 1
        RoadPoint(
            x = SCENE_WIDTH / 2 + side * mix(lower.swing, upper.swing),
            y = placed(mix(lower.y, upper.y)),
            half = mix(lower.half, upper.half),
        )
    }

    /** The foot of the landmark, where the road ends. */
    val end = RoadPoint(212f, LANDMARK_Y * down, 3f)

    /** A height of the design, moved between the landmark and the first round of this phone. */
    private fun placed(y: Float): Float {
        val landmark = LANDMARK_Y * down
        return landmark + (y - LANDMARK_Y) / (DesignStops.first().y - LANDMARK_Y) * (nearest - landmark)
    }

    private val all = listOf(RoadPoint(58f, height + 8f, 30f)) + stops + end

    /** The road from the lower edge to stop [index], or with -1 none of it. */
    fun pathTo(index: Int): Path = path(all.subList(0, index + 2))

    /** The road from stop [index] to the landmark. */
    fun pathFrom(index: Int): Path = path(all.subList((index + 1).coerceAtLeast(0), all.size))

    private fun path(points: List<RoadPoint>): Path = Path().apply {
        if (points.size < 2) return@apply
        val middle = points.zipWithNext().flatMap { (from, to) -> List(SAMPLES) { bend(from, to, it.toFloat() / SAMPLES) } } + points.last()
        val left = ArrayList<Offset>(middle.size)
        val right = ArrayList<Offset>(middle.size)
        middle.forEachIndexed { index, point ->
            val before = middle[(index - 1).coerceAtLeast(0)]
            val after = middle[(index + 1).coerceAtMost(middle.lastIndex)]
            val dx = after.x - before.x
            val dy = after.y - before.y
            val length = hypot(dx, dy).coerceAtLeast(0.01f)
            val across = Offset(-dy / length * point.half, dx / length * point.half)
            left += point.offset + across
            right += point.offset - across
        }
        moveTo(left.first().x, left.first().y)
        left.forEach { lineTo(it.x, it.y) }
        right.asReversed().forEach { lineTo(it.x, it.y) }
        close()
    }

    /** A point between two stops on a curve that leaves and arrives going up. */
    private fun bend(from: RoadPoint, to: RoadPoint, t: Float): RoadPoint {
        val rest = 1 - t
        val pull = (to.y - from.y) * CURVE
        fun cubic(a: Float, b: Float, c: Float, d: Float) = rest * rest * rest * a + 3 * rest * rest * t * b + 3 * rest * t * t * c + t * t * t * d
        return RoadPoint(
            x = cubic(from.x, from.x, to.x, to.x),
            y = cubic(from.y, from.y + pull, to.y - pull, to.y),
            half = from.half + (to.half - from.half) * t,
        )
    }

    private data class DesignStop(val swing: Float, val y: Float, val half: Float)

    private companion object {
        const val DESIGN_HEIGHT = 915f
        const val LANDMARK_Y = 358f
        const val BUTTON_ROOM = 159f
        const val SAMPLES = 24
        const val CURVE = 0.42f
        val DesignStops = listOf(
            DesignStop(86f, 756f, NEAREST_HALF),
            DesignStop(92f, 650f, 20f),
            DesignStop(46f, 540f, 17f),
            DesignStop(70f, 448f, 11f),
            DesignStop(16f, 392f, 7f),
        )
    }
}

private const val NEAREST_HALF = 25f
