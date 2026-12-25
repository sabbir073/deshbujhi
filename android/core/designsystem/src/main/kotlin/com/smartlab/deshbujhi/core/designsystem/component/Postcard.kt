package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartlab.deshbujhi.core.designsystem.DeshMotion
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.rememberTick
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import kotlinx.coroutines.delay

/** What is written on a postcard. */
@Immutable
data class PostcardText(
    val title: String,
    /** The line under the title, such as "Level 5 passed". */
    val line: String,
    val message: String,
    val from: String,
    val brand: String,
    /** The line on the stamp under the picture of the player. */
    val stamp: String? = null,
    /** The word in the round postmark. */
    val postmark: String? = null,
)

/**
 * The postcard a passed level sends: its landmark at sunset on the front, the comment and a stamp
 * under it. A special day puts its own picture on the front. The card leaves the app as a picture,
 * so its colours are the same in both themes. The caller sets the size; the picture takes what is left.
 */
@Composable
fun Postcard(
    text: PostcardText,
    avatar: AvatarArt,
    modifier: Modifier = Modifier,
    level: Int = 1,
    event: EventArt? = null,
    /** The stamp drops onto the card and the postmark follows, for the moment the card is won. */
    landing: Boolean = false,
) {
    val type = DeshTheme.typography
    val drop = remember { Animatable(if (landing) 0f else 1f) }
    val mark = remember { Animatable(if (landing) 0f else 1f) }
    val tick = rememberTick()
    LaunchedEffect(Unit) {
        if (!landing) return@LaunchedEffect
        delay(STAMP_WAIT_MILLIS)
        drop.animateTo(1f, tween(STAMP_MILLIS, easing = DeshMotion.Ease))
        tick()
        delay(POSTMARK_WAIT_MILLIS)
        mark.animateTo(1f, tween(POSTMARK_MILLIS))
    }
    Column(modifier.clip(Radius.xl).background(Color.White).semantics(mergeDescendants = true) {}) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (event != null) {
                EventScene(event, Modifier.fillMaxSize())
            } else {
                BannerScene(Modifier.fillMaxSize(), ScenePalette.Dusk, level)
                Mascot(MascotPose.Cheer, 84.dp, Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 6.dp))
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
                val onPicture = event?.onImage ?: Color.White
                FittingText(text.title, type.headline, onPicture, minSize = 20.sp)
                Text(text.line, style = type.bodyMedium, color = onPicture, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 18.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "“${text.message}”",
                    style = if (text.message.length > LONG_MESSAGE) type.titleSmall else type.titleMedium,
                    color = Ink,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
                Column {
                    if (text.from.isNotBlank()) {
                        Text(text.from, style = type.labelMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(text.brand, style = type.bodySmall, color = PostcardBrand)
                }
            }
            Box(Modifier.padding(bottom = if (text.postmark != null) 26.dp else 0.dp)) {
                Stamp(
                    Modifier.align(Alignment.TopEnd).graphicsLayer {
                        val size = STAMP_FROM + (1f - STAMP_FROM) * drop.value
                        scaleX = size
                        scaleY = size
                        alpha = (drop.value * 3f).coerceAtMost(1f)
                    },
                ) {
                    Column(
                        Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Avatar(avatar, 64.dp)
                        if (text.stamp != null) Text(text.stamp, style = type.labelSmall, color = Ink, maxLines = 1)
                    }
                }
                if (text.postmark != null) {
                    Postmark(text.postmark, Modifier.align(Alignment.BottomStart).offset(x = (-40).dp, y = 26.dp).graphicsLayer { alpha = mark.value })
                }
            }
        }
    }
}

/** A postcard in a row or a grid: its picture and the name of its level. */
@Composable
fun PostcardTile(level: Int, title: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    SurfaceCard(modifier.semantics(mergeDescendants = true) {}, contentPadding = PaddingValues(0.dp), onClick = onClick) {
        Column {
            BannerScene(Modifier.fillMaxWidth().aspectRatio(TILE_RATIO), palette = tilePalette(level), level = level)
            Text(
                title,
                style = DeshTheme.typography.labelMedium,
                color = DeshTheme.colors.textPrimary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/** Neighbouring levels get another light, so a row of cards is not all one colour. */
@Composable
internal fun tilePalette(level: Int): ScenePalette = when (level.mod(3)) {
    1 -> scenePalette()
    2 -> scenePalette(ScenePalette.Dawn)
    else -> scenePalette(ScenePalette.Late)
}

private const val TILE_RATIO = 1.16f
private const val LONG_MESSAGE = 60
private const val STAMP_FROM = 1.6f
private const val STAMP_WAIT_MILLIS = 350L
private const val STAMP_MILLIS = 220
private const val POSTMARK_WAIT_MILLIS = 80L
private const val POSTMARK_MILLIS = 120
private val PostcardBrand = Color(0xFF4326E8)

@Composable
private fun Postmark(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.size(56.dp).border(2.dp, PostcardBrand, Radius.full).padding(5.dp).border(1.dp, PostcardBrand, Radius.full),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = DeshTheme.typography.labelSmall, color = PostcardBrand, maxLines = 1)
    }
}

/** A postage stamp: a tile with a perforated edge. */
@Composable
fun Stamp(modifier: Modifier = Modifier, color: Color = DeshTheme.colors.gold, content: @Composable () -> Unit) {
    Box(modifier.clip(StampShape()).background(color)) { content() }
}

/** A rectangle with half round holes along its edges, like a postage stamp. */
class StampShape(private val hole: Dp = 3.dp, private val gap: Dp = 9.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = with(density) { hole.toPx() }
        val step = with(density) { gap.toPx() }
        val tile = Path().apply {
            addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(radius)))
        }
        val holes = Path().apply {
            fun row(length: Float, place: (Float) -> List<Offset>) {
                // A whole number of holes, so both corners of an edge look the same.
                val count = (length / step).toInt().coerceAtLeast(1)
                repeat(count) { index ->
                    place(length * (index + 0.5f) / count).forEach { addOval(Rect(it, radius)) }
                }
            }
            row(size.width) { listOf(Offset(it, 0f), Offset(it, size.height)) }
            row(size.height) { listOf(Offset(0f, it), Offset(size.width, it)) }
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, tile, holes))
    }
}
