package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.DeshSegmentedTabs
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Leader
import com.smartlab.deshbujhi.core.model.Leaderboard
import com.smartlab.deshbujhi.core.model.League
import com.smartlab.deshbujhi.core.model.LeaderboardScope

private const val PODIUM_PLACES = 3
private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L

private val RowShape = RoundedCornerShape(16.dp)
private val PodiumShape = RoundedCornerShape(24.dp)
private val MyRowShape = RoundedCornerShape(18.dp)

// The rings of second and third place; first place wears the gold of the theme.
private val SilverRing = Color(0xFFD9D5EE)
private val BronzeRing = Color(0xFFFF9D5C)

/** The Rank tab: the weekly, all-time and district leaderboards. */
@Composable
fun LeaderboardRoute(
    onOpenPlayer: (String) -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (String) -> Unit,
    onOpenDuel: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LeaderboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }

    var pickingDistrict by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        val friends = state.scope == LeaderboardScope.FRIENDS
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (friends) R.string.friends_title else R.string.lb_title),
                style = DeshTheme.typography.titleMedium,
                color = DeshTheme.colors.textPrimary,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (friends) {
                DeshIconButton(
                    iconRes = DeshIcons.PersonAdd,
                    description = stringResource(R.string.friends_add),
                    onClick = onAddFriend,
                    container = DeshTheme.colors.primary,
                    tint = Color.White,
                    outlined = false,
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScopeTabs(state.scope, onSelect = viewModel::select)
            if (friends) {
                FriendsPane(onOpenPlayer, onAddFriend, onDuel, onOpenDuel)
            } else when (val board = state.board) {
                BoardState.Loading -> LoadingScreen()
                is BoardState.Failed -> MessageScreen(
                    title = stringResource(if (board.offline) R.string.social_offline_title else R.string.social_error_title),
                    message = stringResource(if (board.offline) R.string.social_offline_body else R.string.social_error_body),
                    actionLabel = stringResource(R.string.social_retry),
                    onAction = viewModel::refresh,
                )
                is BoardState.Ready -> Board(
                    board = board.board,
                    onOpenPlayer = onOpenPlayer,
                    onPickDistrict = {
                        viewModel.loadDistricts()
                        pickingDistrict = true
                    },
                )
            }
        }
    }

    if (pickingDistrict) {
        DistrictSheet(
            districts = state.districts,
            selectedId = (state.board as? BoardState.Ready)?.board?.district?.id,
            onPick = {
                pickingDistrict = false
                viewModel.pickDistrict(it)
            },
            onDismiss = { pickingDistrict = false },
        )
    }
}

@Composable
private fun ScopeTabs(selected: LeaderboardScope, onSelect: (LeaderboardScope) -> Unit) {
    DeshSegmentedTabs(
        labels = LeaderboardScope.entries.map { stringResource(it.label()) },
        selected = selected.ordinal,
        onSelect = { onSelect(LeaderboardScope.entries[it]) },
    )
}

private fun LeaderboardScope.label(): Int = when (this) {
    LeaderboardScope.WEEKLY -> R.string.lb_tab_weekly
    LeaderboardScope.ALL_TIME -> R.string.lb_tab_all_time
    LeaderboardScope.DISTRICT -> R.string.lb_tab_district
    LeaderboardScope.FRIENDS -> R.string.lb_tab_friends
}

@Composable
private fun ColumnScope.Board(board: Leaderboard, onOpenPlayer: (String) -> Unit, onPickDistrict: () -> Unit) {
    val district = board.scope == LeaderboardScope.DISTRICT
    // The district board is a plain list; the others lift the first three onto a podium.
    val onPodium = if (district) emptyList() else board.entries.take(PODIUM_PLACES)
    val inRows = board.entries.drop(onPodium.size)

    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        // Room for the shadows of the cards, which the list would otherwise clip.
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        when (board.scope) {
            LeaderboardScope.WEEKLY -> item(key = "strip") {
                val league = board.league
                if (league == null) {
                    InfoStrip(stringResource(R.string.lb_week_title), weekLine(board.weekEndsAtEpochMillis))
                } else {
                    InfoStrip(
                        title = stringResource(R.string.league_title, leagueName(league.tier)),
                        body = leagueLine(league, board.weekEndsAtEpochMillis),
                        disc = leagueBrush(league.tier),
                    )
                }
            }
            LeaderboardScope.ALL_TIME -> item(key = "strip") {
                InfoStrip(stringResource(R.string.lb_all_time_title), stringResource(R.string.lb_all_time_body))
            }
            LeaderboardScope.FRIENDS -> Unit
            LeaderboardScope.DISTRICT -> {
                item(key = "picker") { DistrictPicker(board.district, onPickDistrict) }
                if (board.districts.isNotEmpty()) {
                    item(key = "districts") { DistrictComparison(board.districts, selectedId = board.district?.id) }
                }
            }
        }
        if (onPodium.isNotEmpty()) {
            item(key = "podium") { Podium(onPodium, board.scope, onOpenPlayer) }
        }
        val promotePlaces = board.league?.promotePlaces ?: 0
        items(inRows, key = { it.userId }) { leader ->
            RankRow(leader, board.scope, onOpenPlayer, movesUp = leader.rank <= promotePlaces)
        }
        if (board.entries.isEmpty() && (!district || board.district != null)) {
            item(key = "empty") {
                EmptyBoard(
                    stringResource(if (district) R.string.lb_empty_district_body else R.string.lb_empty_week_body),
                )
            }
        }
    }
    board.me?.let { MyRow(it, board) }
}

/** "The best 7 move up to Meghna · 2 days left": what is at stake in the league, and for how long. */
@Composable
private fun leagueLine(league: League, weekEndsAtEpochMillis: Long?): String {
    val left = (weekEndsAtEpochMillis ?: 0L) - System.currentTimeMillis()
    val days = ((left + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt()
    val time = if (days > 1) {
        stringResource(R.string.league_days_left, localDigits(days))
    } else {
        stringResource(R.string.league_last_day)
    }
    val stake = if (league.promotePlaces > 0) {
        stringResource(R.string.league_promote_line, localDigits(league.promotePlaces), leagueName(league.tier + 1))
    } else {
        stringResource(R.string.league_top_line)
    }
    return "$stake · $time"
}

/** How long the week still runs, in whole days. */
@Composable
private fun weekLine(weekEndsAtEpochMillis: Long?): String {
    val left = (weekEndsAtEpochMillis ?: 0L) - System.currentTimeMillis()
    val days = ((left + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt()
    return if (days > 1) {
        stringResource(R.string.lb_week_days_left, localDigits(days))
    } else {
        stringResource(R.string.lb_week_last_day)
    }
}

@Composable
private fun InfoStrip(title: String, body: String, disc: Brush? = null) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(RowShape)
            .clip(RowShape)
            .background(colors.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(disc ?: Brush.linearGradient(listOf(colors.surfaceMuted, colors.borderStrong)), Radius.full),
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
            Text(body, style = DeshTheme.typography.caption, color = colors.textSecondary)
        }
    }
}

@Composable
private fun Podium(leaders: List<Leader>, scope: LeaderboardScope, onOpenPlayer: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PodiumShape)
            .background(HeroBrush)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Second, first, third: the winner stands in the middle.
        PodiumPlace(leaders.getOrNull(1), scope, onOpenPlayer, avatarSize = 62, stepHeight = 60, ring = SilverRing)
        PodiumPlace(
            leaders.getOrNull(0),
            scope,
            onOpenPlayer,
            avatarSize = 72,
            stepHeight = 84,
            ring = DeshTheme.colors.gold,
            crowned = true,
        )
        PodiumPlace(leaders.getOrNull(2), scope, onOpenPlayer, avatarSize = 62, stepHeight = 44, ring = BronzeRing)
    }
}

@Composable
private fun RowScope.PodiumPlace(
    leader: Leader?,
    scope: LeaderboardScope,
    onOpenPlayer: (String) -> Unit,
    avatarSize: Int,
    stepHeight: Int,
    ring: Color,
    crowned: Boolean = false,
) {
    if (leader == null) {
        Spacer(Modifier.weight(1f))
        return
    }
    val colors = DeshTheme.colors
    val value = leader.podiumValue(scope)
    val label = stringResource(R.string.lb_rank_label, localDigits(leader.rank), "${leader.displayName}, $value")
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button) { onOpenPlayer(leader.userId) }
            .clearAndSetSemantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (crowned) {
            Icon(painterResource(DeshIcons.CrownFilled), null, tint = colors.gold, modifier = Modifier.size(26.dp))
        }
        FramedAvatar(AvatarArt.of(leader.avatar, leader.userId), avatarSize.dp, ring)
        Text(
            leader.displayName,
            style = DeshTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(value, style = DeshTheme.typography.caption, color = colors.gold, maxLines = 1)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(stepHeight.dp)
                .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                .padding(top = 8.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(localDigits(leader.rank), style = DeshTheme.typography.headline, color = Color.White)
        }
    }
}

@Composable
private fun Leader.podiumValue(scope: LeaderboardScope): String =
    if (scope == LeaderboardScope.ALL_TIME) {
        stringResource(R.string.lb_level, localDigits(level))
    } else {
        stringResource(R.string.lb_xp, localGrouped(xp))
    }

@Composable
private fun Leader.rowValue(scope: LeaderboardScope): String =
    if (scope == LeaderboardScope.ALL_TIME) {
        stringResource(R.string.lb_level_short, localDigits(level))
    } else {
        localGrouped(xp)
    }

@Composable
private fun RankRow(leader: Leader, scope: LeaderboardScope, onOpenPlayer: (String) -> Unit, movesUp: Boolean = false) {
    val colors = DeshTheme.colors
    val value = leader.rowValue(scope)
    val label = stringResource(R.string.lb_rank_label, localDigits(leader.rank), "${leader.displayName}, $value")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.surface)
            .clickable(role = Role.Button) { onOpenPlayer(leader.userId) }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(localDigits(leader.rank), style = DeshTheme.typography.labelLarge, color = colors.textSecondary)
        Avatar(AvatarArt.of(leader.avatar, leader.userId), 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                leader.displayName,
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // On the district board everyone shares the district, so it is not repeated.
            val place = localName(leader.districtBn, leader.districtEn)
            if (scope != LeaderboardScope.DISTRICT && place != null) {
                Text(place, style = DeshTheme.typography.caption, color = colors.textTertiary, maxLines = 1)
            }
        }
        if (movesUp) {
            Icon(painterResource(DeshIcons.ArrowUpward), null, tint = colors.success, modifier = Modifier.size(18.dp))
        }
        Text(value, style = DeshTheme.typography.labelLarge, color = colors.textBrand)
    }
}

/** The player's own row, pinned under the list. */
@Composable
private fun MyRow(me: Leader, board: Leaderboard) {
    val colors = DeshTheme.colors
    val place = localName(me.districtBn, me.districtEn)
    val detail = when (board.scope) {
        LeaderboardScope.WEEKLY -> when {
            me.xp == 0L -> stringResource(R.string.lb_me_start)
            board.xpToNextRank > 0 -> stringResource(R.string.lb_me_next, localDigits(board.xpToNextRank))
            else -> stringResource(R.string.lb_me_top)
        }
        LeaderboardScope.ALL_TIME -> stringResource(R.string.lb_me_all_time, localDigits(me.level), localDigits(me.stars))
        LeaderboardScope.DISTRICT, LeaderboardScope.FRIENDS -> null
    }
    // The district board already names the district at the top.
    val line = listOfNotNull(place.takeIf { board.scope != LeaderboardScope.DISTRICT }, detail).joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(MyRowShape, raised = true)
            .clip(MyRowShape)
            .background(colors.primary)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(localDigits(me.rank), style = DeshTheme.typography.labelLarge, color = colors.textOnPrimary)
        Avatar(AvatarArt.of(me.avatar, me.userId), 36.dp)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.lb_you), style = DeshTheme.typography.labelLarge, color = colors.textOnPrimary)
            if (line.isNotEmpty()) {
                Text(
                    line,
                    style = DeshTheme.typography.caption,
                    color = colors.textOnPrimary.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(me.rowValue(board.scope), style = DeshTheme.typography.labelLarge, color = colors.gold)
    }
}

@Composable
private fun EmptyBoard(body: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Mascot(MascotPose.Trophy, 120.dp)
        Text(
            stringResource(R.string.lb_empty_title),
            style = DeshTheme.typography.titleLarge,
            color = DeshTheme.colors.textPrimary,
        )
        Text(body, style = DeshTheme.typography.bodyMedium, color = DeshTheme.colors.textSecondary)
    }
}
