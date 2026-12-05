package com.smartlab.deshbujhi.feature.round

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.alponaPainter
import com.smartlab.deshbujhi.core.designsystem.localDigits

internal val ShareCardShape = RoundedCornerShape(28.dp)

// The card leaves the app as a picture, so its colours do not follow the theme.
private val ShareGold = Color(0xFFFFC233)
private val ShareInk = Color(0xFF1B1640)

/** What the comment card says about the player. */
internal data class ShareCardContent(
    val playerName: String,
    val avatar: AvatarArt,
    val levelNumber: Int,
    val title: String,
    val comment: String,
    /** The line under the avatar; the level pass line when left out. */
    val headline: String? = null,
    /** The words sent along with the picture; the level pass words when left out. */
    val shareText: String? = null,
    /** The look of a national-day event; the purple card of the levels when left out. */
    val event: EventArt? = null,
)

/**
 * The comment card as it is shown and shared. The caller sets its size;
 * [tall] is the story shape, which has room for a bigger picture and the mascot.
 */
@Composable
internal fun ShareCard(content: ShareCardContent, modifier: Modifier = Modifier, tall: Boolean = false) {
    val alpona = if (content.event?.alpona == true) alponaPainter() else null
    Column(
        modifier = modifier
            .clip(ShareCardShape)
            .drawBehind {
                val event = content.event
                drawRect(event?.brush(size, EVENT_GRADIENT_DEGREES) ?: HeroBrush)
                // The two soft circles in the corners of the card.
                val tint = Color.White.copy(alpha = CIRCLE_ALPHA)
                drawCircle(tint, 90.dp.toPx(), Offset(size.width - 20.dp.toPx(), 40.dp.toPx()))
                drawCircle(tint, 80.dp.toPx(), Offset(20.dp.toPx(), size.height - 40.dp.toPx()))
                // The folk pattern of Pohela Boishakh, half out of the top right corner.
                if (alpona != null) {
                    translate(left = size.width - 150.dp.toPx(), top = -60.dp.toPx()) {
                        with(alpona) { draw(Size(220.dp.toPx(), 220.dp.toPx())) }
                    }
                }
            }
            .padding(22.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(if (tall) 14.dp else 10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(DeshIcons.AccountBalanceFilled), null, tint = ShareGold, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.share_brand), style = DeshTheme.typography.labelMedium, color = Color.White)
        }
        Avatar(content.avatar, if (tall) 96.dp else 64.dp)
        Text(
            content.headline ?: stringResource(R.string.share_passed, content.playerName, localDigits(content.levelNumber)),
            style = DeshTheme.typography.titleSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        if (content.title.isNotBlank()) {
            Text(content.title, style = DeshTheme.typography.headline, color = ShareGold, textAlign = TextAlign.Center)
        }
        Text(
            "“${content.comment}”",
            style = DeshTheme.typography.bodyLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = COMMENT_ALPHA), RoundedCornerShape(18.dp))
                .padding(14.dp),
        )
        if (tall) Mascot(content.event?.mascot ?: MascotPose.Cheer, size = 150.dp)
        Text(
            stringResource(R.string.share_call),
            style = DeshTheme.typography.labelMedium,
            color = ShareInk,
            modifier = Modifier.background(ShareGold, Radius.full).padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

private const val CIRCLE_ALPHA = 0.08f
private const val EVENT_GRADIENT_DEGREES = 119.4
private const val COMMENT_ALPHA = 0.12f
