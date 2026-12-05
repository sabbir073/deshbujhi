package com.smartlab.deshbujhi.feature.social

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.FrameArt
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.PlayerCard

private val HeroShape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)
private val CardShape = RoundedCornerShape(20.dp)

/** The Profile tab. It draws under the status bar, so it takes care of that inset itself. */
@Composable
fun ProfileRoute(
    onEditProfile: () -> Unit,
    onOpenFriendCode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenMistakes: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        when (val s = state) {
            ProfileUiState.Loading -> LoadingScreen(Modifier.statusBarsPadding())
            is ProfileUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load, modifier = Modifier.statusBarsPadding())
            is ProfileUiState.Ready -> Profile(
                card = s.card,
                onEditProfile = onEditProfile,
                onOpenSettings = onOpenSettings,
                links = listOf(
                    ProfileLink(R.string.profile_classes, DeshIcons.School, onOpenClasses),
                    ProfileLink(R.string.profile_friend_code, DeshIcons.PersonAdd, onOpenFriendCode),
                    ProfileLink(R.string.shop_title, DeshIcons.PaidFilled, onOpenShop),
                    ProfileLink(R.string.col_mistakes, DeshIcons.Quiz, onOpenMistakes),
                    ProfileLink(R.string.profile_settings, DeshIcons.Settings, onOpenSettings),
                ),
            )
        }
    }
}

@Composable
private fun Profile(card: PlayerCard, onEditProfile: () -> Unit, onOpenSettings: () -> Unit, links: List<ProfileLink>) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.profile_share_text, localDigits(card.level), localGrouped(card.xp))
    val chooserTitle = stringResource(R.string.profile_share_chooser)

    ProfilePage(
        card = card,
        topBar = {
            // Everything else the profile leads to is a named row under the card.
            Spacer(Modifier.weight(1f))
            HeroIconButton(DeshIcons.Settings, stringResource(R.string.profile_settings), onOpenSettings)
        },
        below = { LinkCard(links) },
        actions = {
            DeshButton(
                text = stringResource(R.string.profile_edit),
                onClick = onEditProfile,
                modifier = Modifier.weight(1f),
                style = DeshButtonStyle.Neutral,
                size = DeshButtonSize.Medium,
            )
            DeshButton(
                text = stringResource(R.string.profile_share),
                onClick = { context.shareText(shareText, chooserTitle) },
                modifier = Modifier.weight(1f),
                size = DeshButtonSize.Medium,
            )
        },
    )
}

/** One named row of the profile that opens another part of the app. */
private class ProfileLink(val label: Int, val icon: Int, val onOpen: () -> Unit)

@Composable
private fun LinkCard(links: List<ProfileLink>) {
    val colors = DeshTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .softShadow(CardShape)
            .clip(CardShape)
            .background(colors.surface)
            .padding(vertical = 4.dp),
    ) {
        links.forEachIndexed { index, link ->
            if (index > 0) HorizontalDivider(Modifier.padding(start = 70.dp), color = colors.border)
            DeshListRow(link.icon, stringResource(link.label), onClick = link.onOpen) { RowChevron() }
        }
    }
}

/**
 * The layout a profile shares with every other profile: the purple top with the
 * [topBar] buttons, the card of the player, a row of [actions] and the latest comment.
 */
@Composable
internal fun ProfilePage(
    card: PlayerCard,
    topBar: @Composable RowScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit,
    below: @Composable () -> Unit = {},
) {
    LightStatusBarIcons()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(statusBar + 214.dp).clip(HeroShape).background(HeroBrush))
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Ends under the status bar, so what scrolls up never runs into the clock.
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(60.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                content = topBar,
            )
            ProfileCard(card)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = actions)
            card.latestComment?.let { comment ->
                CommentBanner(
                    label = stringResource(R.string.profile_latest_comment, localDigits(comment.levelNumber)),
                    title = comment.title,
                    text = comment.text,
                )
            }
            below()
        }
    }
}

@Composable
private fun ProfileCard(card: PlayerCard) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(CardShape, raised = true)
            .clip(CardShape)
            .background(colors.surface)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FramedAvatar(AvatarArt.of(card.avatar, card.userId), 100.dp, colors.success, frame = FrameArt.of(card.frame))
        Text(
            card.displayName,
            style = DeshTheme.typography.headline,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "@${card.username}",
            style = DeshTheme.typography.bodyMedium,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Tag(
                text = stringResource(R.string.profile_level, localDigits(card.level)),
                container = colors.primarySoft,
                contentColor = colors.textBrand,
                iconRes = DeshIcons.WorkspacePremiumFilled,
            )
            localName(card.districtBn, card.districtEn)?.let { district ->
                Tag(
                    text = district,
                    container = colors.coralSoft,
                    contentColor = colors.coral,
                    iconRes = DeshIcons.LocationOn,
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Stat(localGrouped(card.xp), stringResource(R.string.profile_stat_xp))
            Stat(localDigits(card.streakCurrent), stringResource(R.string.profile_stat_streak))
            Stat(localDigits(card.badges), stringResource(R.string.profile_stat_badges))
            Stat(localDigits(card.offices), stringResource(R.string.profile_stat_offices))
        }
    }
}

@Composable
private fun RowScope.Stat(value: String, label: String) {
    Column(
        modifier = Modifier.weight(1f).padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = DeshTheme.typography.titleMedium, color = DeshTheme.colors.textPrimary, maxLines = 1)
        Text(
            label,
            style = DeshTheme.typography.caption,
            color = DeshTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun Context.shareText(text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, chooserTitle))
}
