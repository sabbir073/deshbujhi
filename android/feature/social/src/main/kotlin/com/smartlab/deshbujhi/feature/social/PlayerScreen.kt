package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.ButtonPair
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.Postcard
import com.smartlab.deshbujhi.core.designsystem.component.PostcardText
import com.smartlab.deshbujhi.core.designsystem.component.SectionHeader
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.PlayerCard
import com.smartlab.deshbujhi.core.model.PlayerReportReason
import com.smartlab.deshbujhi.core.model.Relation

private enum class PlayerSheet { MENU, REPORT, CONFIRM_BLOCK, CONFIRM_REMOVE }

/** Another player's profile, opened from a leaderboard, the friends list or a search. */
@Composable
fun PlayerRoute(
    userId: String,
    onBack: () -> Unit,
    onDuel: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel<PlayerViewModel, PlayerViewModel.Factory>(
        key = "player-$userId",
    ) { it.create(userId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        when (val s = state) {
            PlayerUiState.Loading -> BackOnly(onBack) { LoadingScreen() }
            is PlayerUiState.Failed -> BackOnly(onBack) {
                val (title, body) = when {
                    s.gone -> R.string.player_gone_title to R.string.player_gone_body
                    s.offline -> R.string.social_offline_title to R.string.social_offline_body
                    else -> R.string.social_error_title to R.string.social_error_body
                }
                MessageScreen(
                    title = stringResource(title),
                    message = stringResource(body),
                    actionLabel = stringResource(if (s.gone) R.string.social_back else R.string.social_retry),
                    onAction = if (s.gone) onBack else viewModel::load,
                )
            }
            is PlayerUiState.Ready -> Player(s, onBack, onDuel, viewModel)
        }
    }
}

@Composable
private fun BackOnly(onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        DeshTopBar(title = stringResource(R.string.player_title), onNavigate = onBack, navigateLabel = stringResource(R.string.social_back))
        content()
    }
}

@Composable
private fun Player(state: PlayerUiState.Ready, onBack: () -> Unit, onDuel: (String) -> Unit, viewModel: PlayerViewModel) {
    val card = state.card
    var sheet by rememberSaveable { mutableStateOf<PlayerSheet?>(null) }

    ProfilePage(
        card = card,
        topBar = {
            HeroIconButton(DeshIcons.ArrowBack, stringResource(R.string.social_back), onBack)
            Spacer(Modifier.weight(1f))
            if (card.relation != Relation.SELF) {
                HeroIconButton(DeshIcons.MoreVert, stringResource(R.string.player_more), onClick = { sheet = PlayerSheet.MENU })
            }
        },
    ) {
PlayerButtons(card, state.busy, onDuel, viewModel, onRemoveFriend = { sheet = PlayerSheet.CONFIRM_REMOVE })
        ProfileStats(card)
        card.latestComment?.let { comment ->
            SectionHeader(stringResource(R.string.player_latest_postcard))
            Postcard(
                PostcardText(
                    title = comment.title,
                    line = stringResource(R.string.profile_level_passed, localDigits(comment.levelNumber)),
                    message = comment.text,
                    from = card.displayName,
                    brand = stringResource(R.string.social_brand),
                    postmark = stringResource(R.string.postcard_postmark),
                ),
                AvatarArt.of(card.avatar, card.userId),
                Modifier.fillMaxWidth().height(480.dp),
                level = comment.levelNumber,
            )
        }
    }

    when (sheet) {
        PlayerSheet.MENU -> PlayerMenu(card, onPick = { sheet = it }, onUnblock = viewModel::friendAction)
        PlayerSheet.REPORT -> ReportSheet(
            onPick = {
                sheet = null
                viewModel.report(it)
            },
            onDismiss = { sheet = null },
        )
        PlayerSheet.CONFIRM_BLOCK -> ConfirmDialog(
            title = stringResource(R.string.player_block_title, card.displayName),
            body = stringResource(R.string.player_block_body),
            confirm = stringResource(R.string.player_block),
            onConfirm = {
                sheet = null
                viewModel.block()
            },
            onDismiss = { sheet = null },
        )
        PlayerSheet.CONFIRM_REMOVE -> ConfirmDialog(
            title = stringResource(R.string.player_remove_title, card.displayName),
            body = stringResource(R.string.player_remove_body),
            confirm = stringResource(R.string.player_remove),
            onConfirm = {
                sheet = null
                viewModel.removeFriend()
            },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }

    state.notice?.let { notice ->
        val (title, body) = when (notice) {
            PlayerNotice.REPORTED -> R.string.player_reported_title to R.string.player_reported_body
            PlayerNotice.LIST_FULL -> R.string.add_notice_full_title to R.string.add_notice_full_body
            PlayerNotice.FAILED -> R.string.social_error_title to R.string.social_error_body
        }
        DeshDialog(viewModel::dismissNotice) {
            DialogText(stringResource(title), stringResource(body))
            DeshButton(stringResource(R.string.social_ok), viewModel::dismissNotice, Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
}

/** What the two players can do now. Every relation has its own buttons; the own profile has none. */
@Composable
private fun PlayerButtons(
    card: PlayerCard,
    busy: Boolean,
    onDuel: (String) -> Unit,
    viewModel: PlayerViewModel,
    onRemoveFriend: () -> Unit,
) {
    val duel: @Composable (Modifier) -> Unit = { DeshButton(stringResource(R.string.player_duel), { onDuel(card.userId) }, it, enabled = !busy) }
    when (card.relation) {
        Relation.SELF -> Unit
        Relation.BLOCKED ->
            DeshButton(stringResource(R.string.player_unblock), viewModel::friendAction, Modifier.fillMaxWidth(), DeshButtonStyle.Neutral, enabled = !busy)
        Relation.INCOMING -> {
            Text(
                stringResource(R.string.player_waits, card.displayName),
                style = DeshTheme.typography.bodyLarge,
                color = DeshTheme.colors.textPrimary,
            )
            ButtonPair { half ->
                DeshButton(stringResource(R.string.friends_decline), viewModel::removeFriend, half, DeshButtonStyle.Neutral, enabled = !busy)
                DeshButton(stringResource(R.string.friends_accept), viewModel::friendAction, half, DeshButtonStyle.Success, enabled = !busy)
            }
            duel(Modifier.fillMaxWidth())
        }
        Relation.NONE -> ButtonPair { half ->
            duel(half)
            DeshButton(stringResource(R.string.player_add_friend), viewModel::friendAction, half, DeshButtonStyle.Neutral, enabled = !busy)
        }
        Relation.REQUESTED -> ButtonPair { half ->
            duel(half)
            DeshButton(stringResource(R.string.relation_cancel_request), viewModel::friendAction, half, DeshButtonStyle.Neutral, enabled = !busy)
        }
        Relation.FRIENDS -> ButtonPair { half ->
            duel(half)
            DeshButton(stringResource(R.string.player_remove), onRemoveFriend, half, DeshButtonStyle.Neutral, enabled = !busy)
        }
    }
}

@Composable
private fun PlayerMenu(card: PlayerCard, onPick: (PlayerSheet?) -> Unit, onUnblock: () -> Unit) {
    val colors = DeshTheme.colors
    DeshBottomSheet(onDismiss = { onPick(null) }, horizontalAlignment = Alignment.Start) {
        if (card.relation == Relation.FRIENDS) {
            DeshListRow(
                iconRes = DeshIcons.Remove,
                title = stringResource(R.string.player_remove),
                onClick = { onPick(PlayerSheet.CONFIRM_REMOVE) },
            )
        }
        if (card.relation == Relation.BLOCKED) {
            DeshListRow(
                iconRes = DeshIcons.Lock,
                title = stringResource(R.string.player_unblock),
                onClick = {
                    onPick(null)
                    onUnblock()
                },
            )
        } else {
            DeshListRow(
                iconRes = DeshIcons.Lock,
                title = stringResource(R.string.player_block),
                subtitle = stringResource(R.string.player_block_hint),
                iconTint = colors.danger,
                iconContainer = colors.dangerSoft,
                onClick = { onPick(PlayerSheet.CONFIRM_BLOCK) },
            )
        }
        DeshListRow(
            iconRes = DeshIcons.Flag,
            title = stringResource(R.string.player_report),
            subtitle = stringResource(R.string.player_report_hint),
            iconTint = colors.danger,
            iconContainer = colors.dangerSoft,
            onClick = { onPick(PlayerSheet.REPORT) },
        )
    }
}

@Composable
private fun ReportSheet(onPick: (PlayerReportReason) -> Unit, onDismiss: () -> Unit) {
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(
            stringResource(R.string.player_report_title),
            style = DeshTheme.typography.titleLarge,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
        )
        PlayerReportReason.entries.forEach { reason ->
            val (icon, label) = when (reason) {
                PlayerReportReason.NAME -> DeshIcons.Person to R.string.player_report_name
                PlayerReportReason.PHOTO -> DeshIcons.PhotoCamera to R.string.player_report_photo
                PlayerReportReason.CHEATING -> DeshIcons.Gavel to R.string.player_report_cheating
                PlayerReportReason.HARASSMENT -> DeshIcons.Campaign to R.string.player_report_harassment
                PlayerReportReason.OTHER -> DeshIcons.Help to R.string.player_report_other
            }
            DeshListRow(iconRes = icon, title = stringResource(label), onClick = { onPick(reason) })
        }
    }
}

@Composable
internal fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DeshDialog(onDismiss) {
        DialogText(title, body)
        DeshButton(confirm, onConfirm, Modifier.fillMaxWidth().padding(top = 8.dp), style = DeshButtonStyle.Danger)
        DeshButton(stringResource(R.string.social_cancel), onDismiss, Modifier.fillMaxWidth(), style = DeshButtonStyle.Ghost)
    }
}

@Composable
private fun DialogText(title: String, body: String) {
    Text(
        title,
        style = DeshTheme.typography.titleLarge,
        color = DeshTheme.colors.textPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    Text(body, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textSecondary, textAlign = TextAlign.Center)
}

/** A round button that sits on the purple top of a profile. */
@Composable
internal fun HeroIconButton(iconRes: Int, description: String, onClick: () -> Unit) {
    DeshIconButton(
        iconRes = iconRes,
        description = description,
        onClick = onClick,
        container = Color.Transparent,
        tint = Color.White,
    )
}
