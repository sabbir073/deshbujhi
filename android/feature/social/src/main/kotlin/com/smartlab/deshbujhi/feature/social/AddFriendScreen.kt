package com.smartlab.deshbujhi.feature.social

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.ButtonPair
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.QrCode
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.scanQrCode
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.Friend
import com.smartlab.deshbujhi.core.model.FriendCode
import com.smartlab.deshbujhi.core.model.Relation

private val AddCardShape = Radius.xl

// A QR code is read by cameras, so its card keeps dark ink on white in every theme.
private val QrInk = Color(0xFF17113A)
private val QrPaper = Color.White

/** Add a friend: search by username, scan a friend's code, or send one's own code as a link. */
@Composable
fun AddFriendRoute(
    linkCode: String?,
    onBack: () -> Unit,
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddFriendViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sharing by rememberSaveable { mutableStateOf(false) }
    state.code?.takeIf { sharing }?.let { code ->
        ShareSheet(
            Shareable.Invitation(FriendCode.link(code)),
            stringResource(R.string.add_friend_share_text),
            onDismiss = { sharing = false },
        )
    }
    val codeLabel = stringResource(R.string.add_friend_my_code)
    // A friend link asks first: opening a link must not make a friend by itself.
    var linkAnswered by rememberSaveable { mutableStateOf(false) }
    if (linkCode != null && !linkAnswered) {
        DeshDialog(onDismiss = { linkAnswered = true }) {
            Text(
                stringResource(R.string.add_friend_link_title),
                style = DeshTheme.typography.titleLarge,
                color = DeshTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.add_friend_link_body, FriendCode.display(linkCode)),
                style = DeshTheme.typography.bodyLarge,
                color = DeshTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            DeshButton(
                stringResource(R.string.add_friend_link_confirm),
                onClick = {
                    linkAnswered = true
                    viewModel.addScanned(linkCode)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            DeshButton(stringResource(R.string.social_cancel), { linkAnswered = true }, Modifier.fillMaxWidth(), style = DeshButtonStyle.Ghost)
        }
    }

    ScenePage(
        sheetTop = 392.dp,
        modifier = modifier.imePadding(),
        scene = {
            LandscapeScene(level = null, sunX = 206f, sunAbove = 150f, sunRadius = 150f, palmX = 34f, pose = MascotPose.Default, poseSize = 76.dp)
        },
        header = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DeshTopBar(
                    title = stringResource(R.string.add_friend_title),
                    onNavigate = onBack,
                    navigateLabel = stringResource(R.string.social_back),
                    contentColor = Color.White,
                )
                MyCodeCard(
                    code = state.code,
                    onCopy = { code -> context.copyText(codeLabel, FriendCode.display(code)) },
                )
            }
        },
        spacing = 14.dp,
    ) {
        ButtonPair { half ->
            DeshButton(
                text = stringResource(R.string.add_friend_scan),
                onClick = { context.scanQrCode(viewModel::addScanned, viewModel::scanFailed) },
                modifier = half,
                style = DeshButtonStyle.Neutral,
            )
            DeshButton(
                text = stringResource(R.string.add_friend_share_link),
                onClick = { sharing = true },
                modifier = half,
                enabled = state.code != null,
            )
        }
        PlayerSearchField(state.query, viewModel::onQueryChange, stringResource(R.string.add_friend_search_hint))
        SearchResults(state, onOpenPlayer, viewModel::add)
    }

    state.notice?.let { NoticeDialog(it, viewModel::dismissNotice) }
}

@Composable
internal fun PlayerSearchField(query: String, onChange: (String) -> Unit, hint: String) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, Radius.full)
            .border(2.dp, colors.primary, Radius.full)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(DeshIcons.Search), null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        BasicTextField(
            value = query,
            onValueChange = onChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            singleLine = true,
            textStyle = DeshTheme.typography.bodyLarge.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            decorationBox = { field ->
                Box {
                    if (query.isEmpty()) Text(hint, style = DeshTheme.typography.bodyLarge, color = colors.textTertiary)
                    field()
                }
            },
        )
        if (query.isNotEmpty()) {
            Icon(
                painterResource(DeshIcons.Close),
                contentDescription = stringResource(R.string.add_friend_clear),
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp).clip(Radius.full).clickable(role = Role.Button) { onChange("") },
            )
        }
    }
}

@Composable
private fun SearchResults(state: AddFriendUiState, onOpenPlayer: (String) -> Unit, onAdd: (Friend) -> Unit) {
    when (val search = state.search) {
        SearchState.Idle -> Unit
        SearchState.Searching -> SearchLine(stringResource(R.string.add_friend_searching))
        is SearchState.Failed -> SearchLine(
            stringResource(if (search.offline) R.string.social_offline_body else R.string.social_error_body),
        )
        is SearchState.Found -> if (search.players.isEmpty()) {
            SearchLine(stringResource(R.string.add_friend_none))
        } else {
            search.players.forEach { player ->
                ResultRow(
                    player = player,
                    sending = player.userId in state.sending,
                    onOpen = { onOpenPlayer(player.userId) },
                    onAdd = { onAdd(player) },
                )
            }
        }
    }
}

@Composable
private fun SearchLine(text: String) {
    Text(
        text,
        style = DeshTheme.typography.bodyMedium,
        color = DeshTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
}

@Composable
private fun ResultRow(player: Friend, sending: Boolean, onOpen: () -> Unit, onAdd: () -> Unit) {
    val colors = DeshTheme.colors
    val line = listOfNotNull(
        "@${player.username}",
        stringResource(R.string.profile_level, localDigits(player.level)),
        localName(player.districtBn, player.districtEn),
    ).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AddCardShape)
            .background(colors.surface)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlayerAvatar(AvatarArt.of(player.avatar, player.userId), 44.dp, player.frame)
        Column(Modifier.weight(1f)) {
            Text(
                player.displayName,
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(line, style = DeshTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        when (player.relation) {
            Relation.FRIENDS -> RelationNote(stringResource(R.string.relation_friends))
            Relation.REQUESTED -> RelationNote(stringResource(R.string.relation_requested))
            Relation.INCOMING -> DeshButton(
                text = stringResource(R.string.relation_accept),
                onClick = onAdd,
                modifier = Modifier.widthIn(min = 80.dp),
                style = DeshButtonStyle.Success,
                size = DeshButtonSize.Medium,
                enabled = !sending,
            )
            else -> DeshButton(
                text = stringResource(R.string.add_friend_add),
                onClick = onAdd,
                modifier = Modifier.width(80.dp),
                size = DeshButtonSize.Medium,
                enabled = !sending,
            )
        }
    }
}

@Composable
private fun RelationNote(text: String) {
    Text(text, style = DeshTheme.typography.labelMedium, color = DeshTheme.colors.successStrong, maxLines = 1)
}

/** The own code on a white card that stands in the scene. A tap on the letters copies them. */
@Composable
private fun MyCodeCard(code: String?, onCopy: (String) -> Unit) {
    Column(
        modifier = Modifier.clip(Radius.xl).background(QrPaper).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.add_friend_my_code), style = DeshTheme.typography.labelMedium, color = QrInk)
        if (code == null) {
            Spacer(Modifier.size(150.dp))
            return@Column
        }
        QrCode(FriendCode.link(code), stringResource(R.string.add_friend_qr), QrInk, Modifier.size(150.dp))
        val copyLabel = stringResource(R.string.add_friend_copy)
        Row(
            modifier = Modifier
                .clip(Radius.full)
                .clickable(role = Role.Button, onClickLabel = copyLabel) { onCopy(code) }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(FriendCode.display(code), style = DeshTheme.typography.titleSmall, color = QrInk)
            Icon(painterResource(DeshIcons.ContentCopy), copyLabel, tint = QrInk, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun NoticeDialog(notice: CodeNotice, onDismiss: () -> Unit) {
    val (title, body) = when (notice) {
        CodeNotice.ADDED -> R.string.add_notice_added_title to R.string.add_notice_added_body
        CodeNotice.NOT_A_CODE -> R.string.add_notice_wrong_title to R.string.add_notice_not_code_body
        CodeNotice.NOT_FOUND -> R.string.add_notice_wrong_title to R.string.add_notice_not_found_body
        CodeNotice.OWN_CODE -> R.string.add_notice_wrong_title to R.string.add_notice_own_body
        CodeNotice.LIST_FULL -> R.string.add_notice_full_title to R.string.add_notice_full_body
        CodeNotice.OFFLINE -> R.string.social_offline_title to R.string.social_offline_body
        CodeNotice.FAILED -> R.string.social_error_title to R.string.social_error_body
    }
    DeshDialog(onDismiss) {
        Text(
            stringResource(title),
            style = DeshTheme.typography.titleLarge,
            color = DeshTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(body),
            style = DeshTheme.typography.bodyLarge,
            color = DeshTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        DeshButton(stringResource(R.string.social_ok), onDismiss, Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

private fun Context.copyText(label: String, text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, text))
}

