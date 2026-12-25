package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.Postcard
import com.smartlab.deshbujhi.core.designsystem.component.PostcardText
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.WonComment
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A won postcard at full size, over the page it was opened from. */
@Composable
internal fun PostcardDialog(comment: WonComment, player: Player?, onDismiss: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val level = localName(comment.levelTitleBn, comment.levelTitleEn).orEmpty()
    val chooserTitle = stringResource(R.string.col_share)
    val shareText = stringResource(R.string.postcard_share_text, comment.title, level)
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) ShareSheet(Shareable.Made(Shareable.Kind.LEVEL, comment.levelNumber.toString()), shareText, onDismiss = { sharing = false })
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Postcard(
                PostcardText(
                    title = comment.title,
                    line = stringResource(R.string.postcard_line, level, localDigits(comment.levelNumber)),
                    message = comment.text,
                    from = listOfNotNull(player?.displayName, localDigits(shortDate(comment.passedAtEpochMillis, locale))).joinToString(", "),
                    brand = stringResource(R.string.social_brand),
                    postmark = stringResource(R.string.postcard_postmark),
                ),
                AvatarArt.of(player?.avatar, player?.id.orEmpty()),
                Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 560.dp),
                level = comment.levelNumber,
            )
            DeshButton(chooserTitle, { sharing = true }, Modifier.fillMaxWidth(), style = DeshButtonStyle.Gold)
            DeshButton(stringResource(R.string.office_close), onDismiss, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
}

/** A day as "16 Dec", in the words of [locale] and with plain digits. */
internal fun shortDate(epochMillis: Long, locale: Locale): String =
    DateTimeFormatter.ofPattern("d MMM", locale).format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
