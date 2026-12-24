package com.smartlab.deshbujhi.feature.round

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.Postcard
import com.smartlab.deshbujhi.core.designsystem.component.PostcardText
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped

/** What the postcard says about the player. */
internal data class ShareCardContent(
    val playerName: String,
    val avatar: AvatarArt,
    val levelNumber: Int,
    val title: String,
    val comment: String,
    /** The points of the player, for the stamp. */
    val xp: Long? = null,
    /** The line under the title; the level pass line when left out. */
    val headline: String? = null,
    /** The words sent along with the picture; the level pass words when left out. */
    val shareText: String? = null,
    /** The look of a special day; the landmark of the level when left out. */
    val event: EventArt? = null,
)

/** The postcard as it is shown and shared. The caller sets its size. */
@Composable
internal fun ShareCard(content: ShareCardContent, modifier: Modifier = Modifier) {
    val passed = content.headline == null
    Postcard(
        text = PostcardText(
            title = content.title.ifBlank { stringResource(R.string.levelup_fallback_title) },
            line = content.headline ?: stringResource(R.string.share_level_passed, localDigits(content.levelNumber)),
            message = content.comment,
            from = content.playerName,
            brand = stringResource(R.string.share_brand),
            stamp = content.xp?.let { stringResource(R.string.share_xp, localGrouped(it)) },
            postmark = if (passed) stringResource(R.string.share_postmark) else null,
        ),
        avatar = content.avatar,
        modifier = modifier,
        level = content.levelNumber.coerceAtLeast(1),
        event = content.event,
    )
}
