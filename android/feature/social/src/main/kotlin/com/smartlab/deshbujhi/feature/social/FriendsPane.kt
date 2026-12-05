package com.smartlab.deshbujhi.feature.social

import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelOutcome
import com.smartlab.deshbujhi.core.model.Friend
import com.smartlab.deshbujhi.core.model.FriendList

private val FriendRowShape = RoundedCornerShape(20.dp)

/** The friends view of the Rank tab: requests on top, then the friends by the XP of this week. */
@Composable
internal fun ColumnScope.FriendsPane(
    onOpenPlayer: (String) -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (String) -> Unit,
    onOpenDuel: (String) -> Unit,
    viewModel: FriendsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    when (val s = state) {
        FriendsUiState.Loading -> LoadingScreen()
        is FriendsUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load)
        is FriendsUiState.Ready -> FriendRows(
            list = s.list,
            duels = s.duels,
            answering = s.answering,
            onOpenPlayer = onOpenPlayer,
            onAddFriend = onAddFriend,
            onDuel = onDuel,
            onOpenDuel = onOpenDuel,
            onAccept = viewModel::accept,
            onDecline = viewModel::decline,
        )
    }
}

@Composable
private fun ColumnScope.FriendRows(
    list: FriendList,
    duels: List<Duel>,
    answering: Set<String>,
    onOpenPlayer: (String) -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (String) -> Unit,
    onOpenDuel: (String) -> Unit,
    onAccept: (String) -> Unit,
    onDecline: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        // Room for the shadows of the cards, which the list would otherwise clip.
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        items(duels, key = { "duel-${it.code}" }) { duel ->
            DuelCard(duel, onOpen = { onOpenDuel(duel.code) })
        }
        items(list.requests, key = { "request-${it.userId}" }) { request ->
            RequestCard(
                request = request,
                enabled = request.userId !in answering,
                onOpen = { onOpenPlayer(request.userId) },
                onAccept = { onAccept(request.userId) },
                onDecline = { onDecline(request.userId) },
            )
        }
        if (list.friends.isEmpty()) {
            item(key = "empty") { NoFriends(onAddFriend) }
        } else {
            item(key = "count") {
                Text(
                    stringResource(R.string.friends_count, localDigits(list.friends.size)),
                    style = DeshTheme.typography.labelMedium,
                    color = DeshTheme.colors.textTertiary,
                )
            }
            items(list.friends, key = { it.userId }) { friend ->
                FriendRow(friend, onOpen = { onOpenPlayer(friend.userId) }, onDuel = { onDuel(friend.userId) })
            }
        }
    }
}

@Composable
private fun RequestCard(
    request: Friend,
    enabled: Boolean,
    onOpen: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FriendRowShape)
            .background(colors.goldSoft)
            .border(1.5.dp, colors.gold, FriendRowShape)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlayerAvatar(AvatarArt.of(request.avatar, request.userId), 44.dp, request.frame)
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.friends_request_title, request.displayName),
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                handleLine(request),
                style = DeshTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RoundAction(
            DeshIcons.Close,
            stringResource(R.string.friends_decline),
            colors.surface,
            colors.textSecondary,
            enabled,
            onDecline,
        )
        RoundAction(
            DeshIcons.Check,
            stringResource(R.string.friends_accept),
            colors.success,
            Color.White,
            enabled,
            onAccept,
        )
    }
}

/** A duel that waits for one of the two players, or that has just been decided. */
@Composable
private fun DuelCard(duel: Duel, onOpen: () -> Unit) {
    val colors = DeshTheme.colors
    val rival = duel.opponent.displayName
    val title = stringResource(
        if (duel.myTurn && !duel.sent) R.string.friends_duel_invited else R.string.friends_duel_with,
        rival,
    )
    val body = when {
        duel.outcome == DuelOutcome.WON -> stringResource(R.string.friends_duel_won)
        duel.outcome == DuelOutcome.LOST -> stringResource(R.string.friends_duel_lost, rival)
        duel.outcome == DuelOutcome.DRAW -> stringResource(R.string.friends_duel_draw)
        duel.myTurn -> stringResource(R.string.friends_duel_your_turn)
        else -> stringResource(R.string.friends_duel_their_turn, rival)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FriendRowShape)
            .background(colors.coralSoft)
            .border(1.5.dp, colors.coral, FriendRowShape)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlayerAvatar(AvatarArt.of(duel.opponent.avatar, duel.opponent.userId), 44.dp, duel.opponent.frame)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                body,
                style = DeshTheme.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.size(40.dp).background(colors.coral, Radius.full), contentAlignment = Alignment.Center) {
            Icon(painterResource(DeshIcons.Swords), null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

/** "@sadia.k · ঢাকা": the username and, when the player chose one, the district. */
@Composable
internal fun handleLine(player: Friend): String =
    listOfNotNull("@${player.username}", localName(player.districtBn, player.districtEn)).joinToString(" · ")

@Composable
private fun FriendRow(friend: Friend, onOpen: () -> Unit, onDuel: () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(FriendRowShape)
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
                style = DeshTheme.typography.labelLarge,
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
                    Text(localDigits(friend.streakCurrent), style = DeshTheme.typography.caption, color = colors.coral)
                    Text("·", style = DeshTheme.typography.caption, color = colors.textSecondary)
                }
                Text(
                    stringResource(R.string.friends_week_xp, localGrouped(friend.weekXp.toLong())),
                    style = DeshTheme.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RoundAction(
            DeshIcons.Swords,
            stringResource(R.string.friends_duel, friend.displayName),
            colors.primarySoft,
            colors.textBrand,
            enabled = true,
            onClick = onDuel,
            iconSize = 20.dp,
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
            .size(40.dp)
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
            contentColor = DeshTheme.colors.goldStrong,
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
