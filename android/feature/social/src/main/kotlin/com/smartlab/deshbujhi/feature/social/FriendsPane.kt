package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.ButtonPair
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.onStatus
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelOutcome
import com.smartlab.deshbujhi.core.model.Friend

private val FriendRowShape = RoundedCornerShape(20.dp)

/** The friends, the requests both ways and the duels. The Rank tab and the friends page show the same. */
@Composable
internal fun ColumnScope.FriendsPane(
    onOpenPlayer: (String) -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (String) -> Unit,
    onOpenDuel: (String) -> Unit,
    viewModel: FriendsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { viewModel.hidden() }
    }
    val opened by viewModel.opened.collectAsStateWithLifecycle()
    LaunchedEffect(opened) {
        opened?.let {
            viewModel.duelOpened()
            onOpenDuel(it)
        }
    }

    when (val s = state) {
        FriendsUiState.Loading -> LoadingScreen(Modifier.height(STATE_HEIGHT))
        is FriendsUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load, modifier = Modifier.height(STATE_HEIGHT))
        is FriendsUiState.Ready -> FriendRows(s, viewModel, onOpenPlayer, onAddFriend, onDuel, onOpenDuel)
    }
}

@Composable
private fun ColumnScope.FriendRows(
    state: FriendsUiState.Ready,
    viewModel: FriendsViewModel,
    onOpenPlayer: (String) -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (String) -> Unit,
    onOpenDuel: (String) -> Unit,
) {
    val list = state.list
    // The friend whose menu is open, and the one the player is asked about.
    var menuFor by remember { mutableStateOf<Friend?>(null) }
    var removing by remember { mutableStateOf<Friend?>(null) }

    state.problem?.let { problem ->
        Text(
            stringResource(
                when (problem) {
                    FriendsProblem.OFFLINE -> R.string.social_offline_body
                    FriendsProblem.LIST_FULL -> R.string.add_notice_full_body
                    FriendsProblem.OTHER -> R.string.social_error_body
                },
            ),
            style = DeshTheme.typography.bodyMedium,
            color = DeshTheme.colors.dangerStrong,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
    if (list.requests.isNotEmpty()) {
        GroupLine(stringResource(R.string.friends_requests, localDigits(list.requests.size)))
        list.requests.forEach { request ->
            RequestCard(
                request = request,
                enabled = request.userId !in state.busy,
                onOpen = { onOpenPlayer(request.userId) },
                onAccept = { viewModel.accept(request.userId) },
                onRemove = { viewModel.remove(request.userId) },
            )
        }
    }
    if (state.duels.isNotEmpty()) {
        GroupLine(stringResource(R.string.friends_duels))
        state.duels.forEach { duel ->
            DuelCard(
                duel = duel,
                enabled = duel.code !in state.busy,
                onOpen = { onOpenDuel(duel.code) },
                onOpenPlayer = { onOpenPlayer(duel.opponent.userId) },
                onAccept = { viewModel.acceptDuel(duel.code) },
                onDecline = { viewModel.declineDuel(duel.code) },
            )
        }
    }
    if (list.friends.isEmpty()) {
        NoFriends(onAddFriend)
    } else {
        GroupLine(stringResource(R.string.friends_count, localDigits(list.friends.size)))
        if (state.searchable) PlayerSearchField(state.query, viewModel::search, stringResource(R.string.friends_search))
        val shown = state.shown
        shown.forEach { friend ->
            FriendRow(
                friend = friend,
                enabled = friend.userId !in state.busy,
                onOpen = { onOpenPlayer(friend.userId) },
                onDuel = { onDuel(friend.userId) },
                onMenu = { menuFor = friend },
            )
        }
        if (shown.isEmpty()) GroupLine(stringResource(R.string.add_friend_none))
    }
    if (list.sent.isNotEmpty()) {
        GroupLine(stringResource(R.string.friends_sent, localDigits(list.sent.size)))
        list.sent.forEach { asked ->
            SentRow(
                asked = asked,
                enabled = asked.userId !in state.busy,
                onOpen = { onOpenPlayer(asked.userId) },
                onCancel = { viewModel.remove(asked.userId) },
            )
        }
    }

    menuFor?.let { friend ->
        FriendMenu(
            friend = friend,
            onDismiss = { menuFor = null },
            onOpen = { onOpenPlayer(friend.userId) },
            onDuel = { onDuel(friend.userId) },
            onRemove = { removing = friend },
        )
    }
    removing?.let { friend ->
        ConfirmDialog(
            title = stringResource(R.string.player_remove_title, friend.displayName),
            body = stringResource(R.string.player_remove_body),
            confirm = stringResource(R.string.player_remove),
            onConfirm = {
                removing = null
                viewModel.remove(friend.userId)
            },
            onDismiss = { removing = null },
        )
    }
}

/** The small line over a group of rows. */
@Composable
private fun GroupLine(text: String) {
    Text(
        text,
        style = DeshTheme.typography.labelMedium,
        color = DeshTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp),
    )
}

/** What one can do with a friend. */
@Composable
private fun FriendMenu(friend: Friend, onDismiss: () -> Unit, onOpen: () -> Unit, onDuel: () -> Unit, onRemove: () -> Unit) {
    val pick = { action: () -> Unit ->
        onDismiss()
        action()
    }
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(
            friend.displayName,
            style = DeshTheme.typography.titleLarge,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        DeshListRow(DeshIcons.Person, stringResource(R.string.friends_open_profile), onClick = { pick(onOpen) })
        DeshListRow(DeshIcons.Swords, stringResource(R.string.player_duel), onClick = { pick(onDuel) })
        DeshListRow(
            DeshIcons.Remove,
            stringResource(R.string.player_remove),
            iconTint = DeshTheme.colors.dangerStrong,
            iconContainer = DeshTheme.colors.dangerSoft,
            onClick = { pick(onRemove) },
        )
    }
}

private val STATE_HEIGHT = 420.dp

/** A card with a player on top and what can be done under it. */
@Composable
private fun ActionCard(
    container: Color,
    onOpen: () -> Unit,
    top: @Composable RowScope.() -> Unit,
    buttons: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(FriendRowShape).background(container).clickable(role = Role.Button, onClick = onOpen).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), content = top)
        buttons?.invoke()
    }
}

/** The two lines beside a picture. */
@Composable
private fun RowScope.TwoLines(title: String, body: String, titleLines: Int = 1) {
    Column(Modifier.weight(1f)) {
        Text(
            title,
            style = DeshTheme.typography.titleSmall,
            color = DeshTheme.colors.textPrimary,
            maxLines = titleLines,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            body,
            style = DeshTheme.typography.bodySmall,
            color = DeshTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RequestCard(request: Friend, enabled: Boolean, onOpen: () -> Unit, onAccept: () -> Unit, onRemove: () -> Unit) {
    ActionCard(
        container = DeshTheme.colors.goldSoft,
        onOpen = onOpen,
        top = {
            PlayerAvatar(AvatarArt.of(request.avatar, request.userId), 44.dp, request.frame)
            TwoLines(stringResource(R.string.friends_request_title, request.displayName), handleLine(request), titleLines = 2)
        },
    ) {
        ButtonPair { half ->
            DeshButton(stringResource(R.string.friends_decline), onRemove, half, DeshButtonStyle.Neutral, DeshButtonSize.Medium, enabled)
            DeshButton(stringResource(R.string.friends_accept), onAccept, half, DeshButtonStyle.Success, DeshButtonSize.Medium, enabled)
        }
    }
}

/** A request of the player that the other one has yet to answer. */
@Composable
private fun SentRow(asked: Friend, enabled: Boolean, onOpen: () -> Unit, onCancel: () -> Unit) {
    ActionCard(
        container = DeshTheme.colors.surface,
        onOpen = onOpen,
        top = {
            PlayerAvatar(AvatarArt.of(asked.avatar, asked.userId), 44.dp, asked.frame)
            TwoLines(asked.displayName, handleLine(asked))
            DeshButton(stringResource(R.string.social_cancel), onCancel, style = DeshButtonStyle.Ghost, size = DeshButtonSize.Medium, enabled = enabled)
        },
    )
}

/** A duel that waits for one of the two players, or that has just been decided. */
@Composable
private fun DuelCard(
    duel: Duel,
    enabled: Boolean,
    onOpen: () -> Unit,
    onOpenPlayer: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val colors = DeshTheme.colors
    val rival = duel.opponent.displayName
    val body = when {
        duel.outcome == DuelOutcome.WON -> stringResource(R.string.friends_duel_won)
        duel.outcome == DuelOutcome.LOST -> stringResource(R.string.friends_duel_lost, rival)
        duel.outcome == DuelOutcome.DRAW -> stringResource(R.string.friends_duel_draw)
        duel.invited -> stringResource(R.string.friends_duel_terms)
        duel.calling -> stringResource(R.string.friends_duel_calling)
        duel.myTurn -> stringResource(R.string.friends_duel_your_turn)
        else -> stringResource(R.string.friends_duel_their_turn, rival)
    }
    ActionCard(
        container = colors.coralSoft,
        onOpen = onOpen,
        top = {
            PlayerAvatar(
                AvatarArt.of(duel.opponent.avatar, duel.opponent.userId),
                44.dp,
                duel.opponent.frame,
                Modifier.clip(Radius.full).clickable(onClickLabel = stringResource(R.string.friends_open_profile), onClick = onOpenPlayer),
            )
            TwoLines(stringResource(if (duel.invited) R.string.friends_duel_invited else R.string.friends_duel_with, rival), body, titleLines = 2)
            if (!duel.invited) {
                Box(Modifier.size(48.dp).background(colors.coral, Radius.full), contentAlignment = Alignment.Center) {
                    Icon(painterResource(DeshIcons.Swords), null, tint = colors.onStatus, modifier = Modifier.size(22.dp))
                }
            }
        },
        buttons = if (duel.invited) {
            {
                ButtonPair { half ->
                    DeshButton(stringResource(R.string.friends_duel_decline), onDecline, half, DeshButtonStyle.Neutral, DeshButtonSize.Medium, enabled)
                    DeshButton(stringResource(R.string.friends_accept), onAccept, half, DeshButtonStyle.Success, DeshButtonSize.Medium, enabled)
                }
            }
        } else {
            null
        },
    )
}

/** "@sadia.k · ঢাকা": the username and, when the player chose one, the district. */
@Composable
internal fun handleLine(player: Friend): String =
    listOfNotNull("@${player.username}", localName(player.districtBn, player.districtEn)).joinToString(" · ")

@Composable
private fun FriendRow(friend: Friend, enabled: Boolean, onOpen: () -> Unit, onDuel: () -> Unit, onMenu: () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FriendRowShape)
            .background(colors.surface)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            PlayerAvatar(AvatarArt.of(friend.avatar, friend.userId), 44.dp, friend.frame)
            if (friend.playedToday) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(12.dp)
                        .background(colors.surface, Radius.full)
                        .padding(2.dp)
                        .background(colors.success, Radius.full),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                friend.displayName,
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (friend.streakCurrent > 0) {
                    Icon(
                        painterResource(DeshIcons.LocalFireDepartmentFilled),
                        contentDescription = stringResource(R.string.profile_stat_streak),
                        tint = colors.coral,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(localDigits(friend.streakCurrent), style = DeshTheme.typography.bodySmall, color = colors.coral)
                    Text("·", style = DeshTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Text(
                    stringResource(R.string.friends_week_xp, localGrouped(friend.weekXp.toLong())),
                    style = DeshTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RoundAction(
            DeshIcons.Swords,
            stringResource(R.string.friends_duel, friend.displayName),
            colors.surfaceMuted,
            colors.textBrand,
            enabled = enabled,
            onClick = onDuel,
            iconSize = 20.dp,
        )
        RoundAction(
            DeshIcons.MoreVert,
            stringResource(R.string.player_more),
            Color.Transparent,
            colors.textSecondary,
            enabled = enabled,
            onClick = onMenu,
        )
    }
}

@Composable
private fun RoundAction(
    iconRes: Int,
    description: String,
    container: Color,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(Radius.full)
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), contentDescription = description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun NoFriends(onAddFriend: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Mascot(MascotPose.Wave, 160.dp)
        Text(
            stringResource(R.string.friends_empty_title),
            style = DeshTheme.typography.headline,
            color = DeshTheme.colors.textPrimary,
        )
        Text(
            stringResource(R.string.friends_empty_body),
            style = DeshTheme.typography.bodyLarge,
            color = DeshTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Tag(
            text = stringResource(R.string.friends_empty_pill),
            container = DeshTheme.colors.goldSoft,
            contentColor = DeshTheme.colors.textPrimary,
            iconRes = DeshIcons.Group,
            padding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        )
        DeshButton(
            text = stringResource(R.string.friends_add),
            onClick = onAddFriend,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        DeshButton(
            text = stringResource(R.string.friends_empty_share),
            onClick = onAddFriend,
            style = DeshButtonStyle.Ghost,
            size = DeshButtonSize.Medium,
        )
    }
}
