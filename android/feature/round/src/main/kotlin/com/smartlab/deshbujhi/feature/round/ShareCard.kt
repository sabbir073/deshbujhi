package com.smartlab.deshbujhi.feature.round

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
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
)

/** The postcard as it is shown and shared. The caller sets its size. */
@Composable
internal fun ShareCard(content: ShareCardContent, modifier: Modifier = Modifier, landing: Boolean = false) {
    Postcard(
        text = PostcardText(
            title = content.title.ifBlank { stringResource(R.string.levelup_fallback_title) },
            line = stringResource(R.string.share_level_passed, localDigits(content.levelNumber)),
            message = content.comment,
            from = content.playerName,
            brand = stringResource(R.string.share_brand),
            stamp = content.xp?.let { stringResource(R.string.share_xp, localGrouped(it)) },
            postmark = stringResource(R.string.share_postmark),
        ),
        avatar = content.avatar,
        modifier = modifier,
        level = content.levelNumber.coerceAtLeast(1),
        landing = landing,
    )
}
