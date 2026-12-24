package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius

/** The colours a stamp comes in. The server names one by its key. */
private enum class StampColor(val key: String, val color: Color) {
    Gold("gold", Color(0xFFFFC21F)),
    Coral("coral", Color(0xFFF27660)),
    Orange("orange", Color(0xFFF08A2C)),
    Green("green", Color(0xFF0B8A5A)),
    Purple("purple", Color(0xFF4326E8)),
    Blue("blue", Color(0xFF1F7FD0)),
    Violet("violet", Color(0xFF7F4AF3)),
}

/** The picture on a medal. A key this version does not know gets the star. */
@DrawableRes
private fun medalPicture(key: String): Int = when (key) {
    "verified" -> DeshIcons.VerifiedFilled
    "bolt" -> DeshIcons.BoltFilled
    "fire" -> DeshIcons.LocalFireDepartmentFilled
    "premium" -> DeshIcons.WorkspacePremiumFilled
    "flag" -> DeshIcons.Flag
    "trophy" -> DeshIcons.TrophyFilled
    "crown" -> DeshIcons.CrownFilled
    "swords" -> DeshIcons.Swords
    "school" -> DeshIcons.School
    else -> DeshIcons.StarFilled
}

/**
 * A badge as a postage stamp. [icon] and [color] are the keys the server sends.
 * A locked stamp is pale and shows what is still to be won.
 */
@Composable
fun BadgeStamp(icon: String, color: String, modifier: Modifier = Modifier, locked: Boolean = false) {
    val colors = DeshTheme.colors
    val stamp = StampColor.entries.firstOrNull { it.key == color } ?: StampColor.Purple
    val event = EventArt.badgeOf(icon)
    BoxWithConstraints(
        modifier
            .aspectRatio(STAMP_RATIO)
            .clip(StampShape())
            .background(if (locked) colors.surface else colors.borderStrong),
        contentAlignment = Alignment.Center,
    ) {
        val width = maxWidth
        Box(
            Modifier
                .fillMaxSize()
                .padding(width * STAMP_EDGE)
                .clip(RoundedCornerShape(3.dp))
                .background(if (locked) colors.surfaceMuted else stamp.color),
            contentAlignment = Alignment.Center,
        ) {
            when {
                event != null && !locked -> Image(painterResource(event), contentDescription = null, modifier = Modifier.fillMaxWidth(EVENT_PICTURE))
                else -> {
                    // On a golden stamp the disc is white, so it still stands out.
                    val disc = if (stamp == StampColor.Gold) Color.White else colors.gold
                    Box(
                        Modifier.size(width * DISC).background(if (locked) Color.Transparent else disc, Radius.full),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(medalPicture(icon)),
                            contentDescription = null,
                            tint = if (locked) colors.textSecondary else Ink,
                            modifier = Modifier.size(width * PICTURE),
                        )
                    }
                }
            }
        }
    }
}

/** A [BadgeStamp] in a square of [size], for rows and sheets. */
@Composable
fun Medal(icon: String, color: String, size: Dp, modifier: Modifier = Modifier, locked: Boolean = false) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        BadgeStamp(icon, color, Modifier.width(size * STAMP_RATIO), locked)
    }
}

private const val STAMP_RATIO = 0.82f
private const val STAMP_EDGE = 0.09f
private const val DISC = 0.62f
private const val PICTURE = 0.36f
private const val EVENT_PICTURE = 0.86f
