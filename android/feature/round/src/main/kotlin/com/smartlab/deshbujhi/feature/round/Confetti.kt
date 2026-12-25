package com.smartlab.deshbujhi.feature.round

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

/** One paper of the confetti, placed on the 412 wide frame of the design. */
private class Paper(val x: Float, val y: Float, val turn: Float, val color: Color, val width: Float, val height: Float)

private val Gold = Color(0xFFFFC233)
private val Coral = Color(0xFFFF6B5B)
private val Green = Color(0xFF1FB874)
private val Blue = Color(0xFF2FA8F5)
private val Lilac = Color(0xFFB9A8FF)

private val Papers = listOf(
    Paper(92.4f, 252.9f, 69f, Gold, 8.9f, 14.5f),
    Paper(242.4f, 230.3f, -68f, Coral, 9.0f, 10.6f),
    Paper(37.9f, 274.7f, -28f, Green, 7.7f, 16.3f),
    Paper(219.2f, 271.6f, 62f, Blue, 7.4f, 15.4f),
    Paper(393.7f, 108.2f, -79f, Color.White, 7.1f, 10.4f),
    Paper(162.8f, 299.7f, 56f, Lilac, 8.7f, 17.6f),
    Paper(391.5f, 254.6f, 59f, Gold, 10.0f, 12.2f),
    Paper(61.0f, 392.7f, 31f, Coral, 7.4f, 14.4f),
    Paper(365.3f, 165.7f, 76f, Green, 8.1f, 12.8f),
    Paper(239.9f, 237.5f, 48f, Blue, 11.3f, 13.8f),
    Paper(84.8f, 257.1f, 66f, Color.White, 10.6f, 15.2f),
    Paper(274.1f, 337.6f, 16f, Lilac, 6.5f, 10.4f),
    Paper(202.9f, 251.6f, 11f, Gold, 11.7f, 12.6f),
    Paper(109.8f, 167.1f, 11f, Coral, 11.0f, 13.6f),
    Paper(306.9f, 428.1f, 41f, Green, 10.5f, 11.1f),
    Paper(309.3f, 327.3f, -65f, Blue, 11.8f, 17.4f),
    Paper(144.3f, 157.2f, 32f, Color.White, 9.3f, 10.2f),
    Paper(115.0f, 464.6f, -43f, Lilac, 8.4f, 15.5f),
    Paper(181.1f, 103.0f, -15f, Gold, 6.0f, 12.9f),
    Paper(243.6f, 254.2f, -67f, Coral, 11.9f, 13.7f),
    Paper(114.6f, 69.7f, -71f, Green, 6.8f, 16.3f),
    Paper(271.5f, 429.6f, -36f, Blue, 6.9f, 15.7f),
    Paper(9.6f, 101.8f, 60f, Color.White, 7.4f, 16.6f),
    Paper(345.0f, 122.1f, -60f, Lilac, 6.1f, 14.3f),
    Paper(195.5f, 93.8f, 40f, Gold, 9.0f, 10.4f),
    Paper(315.9f, 124.6f, 37f, Coral, 8.1f, 11.8f),
    Paper(39.7f, 232.7f, -22f, Green, 7.0f, 10.0f),
    Paper(4.8f, 385.2f, 15f, Blue, 6.7f, 13.8f),
    Paper(372.0f, 370.2f, 29f, Color.White, 8.7f, 15.9f),
    Paper(32.7f, 437.6f, 25f, Lilac, 9.8f, 12.1f),
)

/** Confetti that falls into place once and stays. */
@Composable
internal fun Confetti(modifier: Modifier = Modifier) {
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(FALL_MILLIS, easing = FastOutSlowInEasing)) }
    Canvas(modifier) { drawPapers(Papers, drop = (fall.value - 1f) * FALL_DISTANCE, spin = 0f, alpha = fall.value) }
}

/** A short burst of confetti that falls past and is gone. */
@Composable
internal fun ConfettiBurst(modifier: Modifier = Modifier) {
    val fall = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(BURST_MILLIS, easing = LinearEasing)) }
    Canvas(modifier) {
        val way = fall.value
        if (way > 0f && way < 1f) {
            drawPapers(BurstPapers, drop = (way - 0.4f) * BURST_DISTANCE, spin = way * BURST_SPIN, alpha = burstAlpha(way))
        }
    }
}

/** Fades in at once and out over the last third. */
internal fun burstAlpha(way: Float): Float = minOf(way * 8f, (1f - way) * 3f, 1f).coerceAtLeast(0f)

private fun DrawScope.drawPapers(papers: List<Paper>, drop: Float, spin: Float, alpha: Float) {
    val unit = size.width / DESIGN_WIDTH
    papers.forEach { paper ->
        val centre = Offset(paper.x * unit, (paper.y + drop) * unit)
        val paperSize = Size(paper.width * unit, paper.height * unit)
        rotate(paper.turn + spin, centre) {
            drawRoundRect(
                color = paper.color,
                topLeft = Offset(centre.x - paperSize.width / 2, centre.y - paperSize.height / 2),
                size = paperSize,
                cornerRadius = CornerRadius(2f * unit),
                alpha = alpha,
            )
        }
    }
}

private val BurstPapers = Papers.take(24)
private const val DESIGN_WIDTH = 412f
private const val FALL_MILLIS = 700
private const val FALL_DISTANCE = 120f
private const val BURST_MILLIS = 1200
private const val BURST_DISTANCE = 260f
private const val BURST_SPIN = 180f
