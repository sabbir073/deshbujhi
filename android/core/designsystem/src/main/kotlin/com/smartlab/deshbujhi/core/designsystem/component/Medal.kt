package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme

/** Where the gradient of a medal starts and ends, as a share of its size. */
private const val GRADIENT_START = 0.143f
private const val GRADIENT_END = 0.857f

/** The lighter disc inside a medal and the picture on it, as shares of the medal's size. */
private const val INNER_DISC = 0.74f
private const val PICTURE = 0.44f

/** The colours a medal comes in. The server names one by its key. */
private enum class MedalColor(val key: String, val from: Color, val to: Color) {
    Gold("gold", Color(0xFFFFD666), Color(0xFFDE9A00)),
    Coral("coral", Color(0xFFFF8A7A), Color(0xFFE0453A)),
    Orange("orange", Color(0xFFFFB15C), Color(0xFFF06A1F)),
    Green("green", Color(0xFF1FB874), Color(0xFF006A4E)),
    Purple("purple", Color(0xFF8F7BFF), Color(0xFF4B32D6)),
    Blue("blue", Color(0xFF5CC8FF), Color(0xFF1A86D6)),
    Violet("violet", Color(0xFFB9A8FF), Color(0xFF6A4BFF)),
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
 * The round medal of a badge. [icon] and [color] are the keys the server sends.
 * A locked medal is grey and shows a lock, whatever the badge is.
 */
@Composable
fun Medal(icon: String, color: String, size: Dp, modifier: Modifier = Modifier, locked: Boolean = false) {
    // An event badge is a picture of its own; locked, it is the grey medal like any other.
    val event = EventArt.badgeOf(icon)
    if (event != null && !locked) {
        Image(painterResource(event), contentDescription = null, modifier = modifier.size(size))
        return
    }
    val colors = DeshTheme.colors
    val medal = MedalColor.entries.firstOrNull { it.key == color } ?: MedalColor.Purple
    val lockedDisc = colors.surfaceMuted
    val lockedInner = colors.surface.copy(alpha = 0.6f)
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val width = this.size.minDimension
                if (locked) {
                    drawCircle(lockedDisc)
                    drawCircle(lockedInner, radius = width * INNER_DISC / 2)
                } else {
                    drawCircle(
                        Brush.linearGradient(
                            colors = listOf(medal.from, medal.to),
                            start = Offset(width * GRADIENT_START, width * GRADIENT_START),
                            end = Offset(width * GRADIENT_END, width * GRADIENT_END),
                        ),
                    )
                    drawCircle(Color.White.copy(alpha = 0.22f), radius = width * INNER_DISC / 2)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (locked) DeshIcons.LockFilled else medalPicture(icon)),
            contentDescription = null,
            tint = if (locked) colors.textTertiary else Color.White,
            modifier = Modifier.size(size * PICTURE),
        )
    }
}
