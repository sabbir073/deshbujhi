package com.smartlab.deshbujhi.core.designsystem.share

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.R
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import kotlinx.coroutines.launch

private enum class Step { Loading, Ready, Offline }

/**
 * The one way to share something: its picture card, and buttons to send it with the picture, as a
 * link that shows a preview, to copy the link or to keep the picture. [text] goes along with both.
 */
@Composable
fun ShareSheet(what: Shareable, text: String, onDismiss: () -> Unit) {
    val links = LocalShareLinks.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val english = LocalConfiguration.current.locales[0].language == "en"
    var step by remember(what) { mutableStateOf(Step.Loading) }
    var attempt by remember(what) { mutableIntStateOf(0) }
    var link by remember(what) { mutableStateOf<String?>(null) }
    var card by remember(what) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(what, attempt) {
        step = Step.Loading
        link = links.linkTo(what, english)
        card = link?.let { links.cardOf(it) }
        step = if (link == null) Step.Offline else Step.Ready
    }

    val saved = stringResource(R.string.share_sheet_saved)
    val copied = stringResource(R.string.share_sheet_copied)
    val failed = stringResource(R.string.share_sheet_failed)
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun sendPicture(picture: Bitmap, address: String) {
        scope.launch { if (!context.sharePicture(picture, shareMessage(text, address))) toast(failed) }
    }

    DeshBottomSheet(onDismiss) {
        Text(
            stringResource(R.string.share_sheet_title),
            style = DeshTheme.typography.headline,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        CardPreview(step, card)
        val address = link
        val picture = card
        when {
            step == Step.Offline -> {
                Text(
                    stringResource(R.string.share_sheet_offline),
                    style = DeshTheme.typography.bodyMedium,
                    color = DeshTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                DeshButton(stringResource(R.string.state_retry), { attempt++ }, Modifier.fillMaxWidth())
                // Without a page of its own the share still leads to the app.
                DeshButton(
                    stringResource(R.string.share_sheet_text_only),
                    { if (!context.shareLine(shareMessage(text, links.home))) toast(failed) },
                    Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Neutral,
                )
            }

            else -> {
                DeshButton(
                    stringResource(R.string.share_sheet_picture),
                    { if (picture != null && address != null) sendPicture(picture, address) },
                    Modifier.fillMaxWidth(),
                    enabled = picture != null,
                    iconRes = DeshIcons.Share,
                )
                DeshButton(
                    stringResource(R.string.share_sheet_link),
                    { if (address != null && !context.shareLine(shareMessage(text, address))) toast(failed) },
                    Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Neutral,
                    enabled = address != null,
                    iconRes = DeshIcons.Link,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DeshButton(
                        stringResource(R.string.share_sheet_copy),
                        {
                            if (address != null) {
                                context.copyLink(address)
                                toast(copied)
                            }
                        },
                        Modifier.weight(1f),
                        style = DeshButtonStyle.Ghost,
                        size = DeshButtonSize.Medium,
                        enabled = address != null,
                        iconRes = DeshIcons.ContentCopy,
                    )
                    if (canSaveToGallery) {
                        DeshButton(
                            stringResource(R.string.share_sheet_save),
                            { if (picture != null) scope.launch { toast(if (context.savePicture(picture)) saved else failed) } },
                            Modifier.weight(1f),
                            style = DeshButtonStyle.Ghost,
                            size = DeshButtonSize.Medium,
                            enabled = picture != null,
                            iconRes = DeshIcons.Download,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPreview(step: Step, card: Bitmap?) {
    if (step == Step.Offline || step == Step.Ready && card == null) return
    Box(
        Modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(Radius.xl)
            .background(DeshTheme.colors.surfaceMuted),
        contentAlignment = Alignment.Center,
    ) {
        if (card == null) {
            CircularProgressIndicator(Modifier.padding(24.dp), color = DeshTheme.colors.primary)
        } else {
            Image(remember(card) { card.asImageBitmap() }, stringResource(R.string.share_sheet_card), Modifier.fillMaxSize())
        }
    }
}
