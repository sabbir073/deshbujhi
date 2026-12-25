package com.smartlab.deshbujhi.feature.round

import android.graphics.Bitmap
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshSegmentedTabs
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.motionOn
import com.smartlab.deshbujhi.core.designsystem.share.LocalShareLinks
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.designsystem.share.canSaveToGallery
import com.smartlab.deshbujhi.core.designsystem.share.copyLink
import com.smartlab.deshbujhi.core.designsystem.share.savePicture
import com.smartlab.deshbujhi.core.designsystem.share.shareLine
import com.smartlab.deshbujhi.core.designsystem.share.shareMessage
import com.smartlab.deshbujhi.core.designsystem.share.sharePicture
import kotlinx.coroutines.launch

private const val FORMAT_SQUARE = 0
private const val FORMAT_STORY = 1

// A phone story is nine wide and sixteen high.
private const val STORY_RATIO = 9f / 16f

/** The comment card the level pass has won, with the ways on from it. */
@Composable
internal fun CommentRevealContent(
    card: ShareCardContent,
    nextLabel: String,
    onShare: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The card is stamped the first time it is seen, not on the way back from sharing it.
    var stamped by rememberSaveable { mutableStateOf(false) }
    val landing = remember { !stamped } && motionOn()
    LaunchedEffect(Unit) { stamped = true }
    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.comment_title), onClose, stringResource(R.string.comment_close), close = true)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShareCard(
                card,
                Modifier.fillMaxWidth().height(560.dp),
                landing = landing,
            )
            Text(
                stringResource(R.string.comment_saved_hint),
                style = DeshTheme.typography.bodyMedium,
                color = DeshTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DeshButton(stringResource(R.string.comment_share), onShare, Modifier.fillMaxWidth())
            DeshButton(nextLabel, onNext, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
}

/** The card in the shape the player picks, and the ways to send it: as a picture, to the gallery, or as a link. */
@Composable
internal fun ShareContent(card: ShareCardContent, what: Shareable, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picture = rememberGraphicsLayer()
    var format by rememberSaveable { mutableIntStateOf(FORMAT_SQUARE) }

    val links = LocalShareLinks.current
    val english = LocalConfiguration.current.locales[0].language == "en"
    val words = stringResource(R.string.share_text, localDigits(card.levelNumber))
    // Asked for as the screen opens, so it is there by the time the player taps.
    val link by produceState<String?>(null, what) { value = links.linkTo(what, english) }
    val saved = stringResource(R.string.share_saved)
    val failed = stringResource(R.string.share_failed)
    val copied = stringResource(R.string.share_copied)

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun sendPicture() {
        scope.launch { if (!context.sharePicture(picture.toBitmap(), shareMessage(words, link ?: links.home))) toast(failed) }
    }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.share_title), onBack, stringResource(R.string.share_back))
        DeshSegmentedTabs(
            labels = listOf(stringResource(R.string.share_square), stringResource(R.string.share_story)),
            selected = format,
            onSelect = { format = it },
            modifier = Modifier.align(Alignment.CenterHorizontally).width(188.dp),
        )
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            val shape = if (format == FORMAT_STORY) {
                Modifier.fillMaxHeight().aspectRatio(STORY_RATIO, matchHeightConstraintsFirst = true)
            } else {
                Modifier.fillMaxWidth().aspectRatio(1f)
            }
            ShareCard(
                card,
                shape
                    // Draws the card into a layer as well, so the same pixels can leave as a picture.
                    .drawWithContent {
                        picture.record { this@drawWithContent.drawContent() }
                        drawLayer(picture)
                    },
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val colors = DeshTheme.colors
            ShareAction(DeshIcons.Share, R.string.share_to_app, colors.primarySoft, onClick = ::sendPicture)
            ShareAction(DeshIcons.Download, R.string.share_save, colors.goldSoft) {
                // An old Android cannot save without a storage permission, so the share sheet takes over.
                if (!canSaveToGallery) {
                    sendPicture()
                } else {
                    scope.launch { toast(if (context.savePicture(picture.toBitmap())) saved else failed) }
                }
            }
            ShareAction(DeshIcons.Link, R.string.share_copy, colors.infoSoft) {
                context.copyLink(link ?: links.home)
                toast(copied)
            }
            ShareAction(DeshIcons.MoreVert, R.string.share_more, colors.surfaceMuted) {
                if (!context.shareLine(shareMessage(words, link ?: links.home))) toast(failed)
            }
        }
    }
}

/** The layer as a picture that can be written to a file; the layer's own bitmap lives on the graphics card. */
private suspend fun GraphicsLayer.toBitmap(): Bitmap =
    toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)

@Composable
private fun ShareAction(@DrawableRes iconRes: Int, @StringRes label: Int, container: Color, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(56.dp).background(container, shape), contentAlignment = Alignment.Center) {
            Icon(painterResource(iconRes), null, tint = colors.textBrand, modifier = Modifier.size(24.dp))
        }
        Text(
            stringResource(label),
            style = DeshTheme.typography.caption,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
