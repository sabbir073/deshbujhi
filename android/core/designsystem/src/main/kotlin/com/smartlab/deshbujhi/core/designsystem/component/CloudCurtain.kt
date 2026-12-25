package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.scene.CloudPath
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import kotlinx.coroutines.delay

/**
 * Clouds close over the screen, show [title] and [line] for a moment, and part again.
 * [onClosed] changes the screen while nobody can see it; [onGone] takes the curtain away.
 */
@Composable
fun CloudCurtain(title: String, line: String, onClosed: () -> Unit, onGone: () -> Unit) {
    val cover = remember { Animatable(0f) }
    val closed by rememberUpdatedState(onClosed)
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(Unit) {
        cover.animateTo(1f, tween(MOVE_MILLIS, easing = FastOutSlowInEasing))
        closed()
        delay(STAY_MILLIS)
        cover.animateTo(0f, tween(MOVE_MILLIS, easing = FastOutSlowInEasing))
        gone()
    }
    BoxWithConstraints(
        // Nothing behind the clouds can be touched.
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        },
    ) {
        SceneCanvas(Modifier.fillMaxSize()) {
            val height = sceneHeight
            Banks.forEach { bank ->
                // Every other bank comes from the other side.
                val away = (1f - cover.value) * AWAY * if (bank.fromLeft) -1f else 1f
                val top = bank.top * height
                withTransform({
                    translate(bank.x + away, top)
                    scale(bank.scale, bank.scale, Offset.Zero)
                }) { drawPath(CloudPath, bank.color) }
                // The cloud stands on a block of its own colour, so no gap is left under it.
                drawRect(bank.color, Offset(away - EDGE, top - 1f), Size(SCENE_WIDTH + EDGE * 2, height * BLOCK))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = maxHeight * WORDS_AT)
                .alpha(((cover.value - 0.7f) / 0.3f).coerceIn(0f, 1f))
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(MascotPose.Cheer, 148.dp)
            Text(title, style = DeshTheme.typography.hero, color = Ink, textAlign = TextAlign.Center)
            Text(line, style = DeshTheme.typography.titleMedium, color = Ink, textAlign = TextAlign.Center)
        }
    }
}

/** A bank of clouds across the screen. [top] is a share of its height. */
private class Bank(val x: Float, val top: Float, val scale: Float, val color: Color, val fromLeft: Boolean)

private val Banks = listOf(
    Bank(-60f, 0f, 2f, Color(0xFF6A3FE0), fromLeft = true),
    Bank(-70f, 0.2f, 2.1f, Color(0xFF8D5BE8), fromLeft = true),
    Bank(170f, 0.25f, 1.9f, Color(0xFF7D49F2), fromLeft = false),
    Bank(-90f, 0.43f, 2.2f, Color(0xFFB79BF2), fromLeft = true),
    Bank(130f, 0.46f, 2.1f, Color(0xFF8D5BE8), fromLeft = false),
    Bank(-30f, 0.62f, 2.2f, Color(0xFFD9C8FF), fromLeft = true),
    Bank(180f, 0.7f, 1.8f, Color(0xFFEFE6FF), fromLeft = false),
    Bank(-60f, 0.75f, 1.7f, Color.White, fromLeft = true),
)

private const val MOVE_MILLIS = 350
private const val STAY_MILLIS = 700L
private const val AWAY = 560f
private const val EDGE = 40f
private const val BLOCK = 0.3f
private const val WORDS_AT = 0.52f
