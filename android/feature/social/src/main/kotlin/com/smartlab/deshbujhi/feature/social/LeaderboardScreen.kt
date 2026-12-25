package com.smartlab.deshbujhi.feature.social

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshMotion
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.CountBadge
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.Kite
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.motionOn
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.drawSky
import com.smartlab.deshbujhi.core.designsystem.scene.drawTrees
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.model.Leader
import com.smartlab.deshbujhi.core.model.Leaderboard
import com.smartlab.deshbujhi.core.model.LeaderboardScope
import com.smartlab.deshbujhi.core.model.League

/** The Rank tab: the best three fly as kites in the sky, everyone else is in the list under them. */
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
    val waiting by viewModel.waitingRequests.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }

    var pickingDistrict by rememberSaveable { mutableStateOf(false) }
    val pickDistrict = {
        viewModel.loadDistricts()
        pickingDistrict = true
    }
    val friends = state.scope == LeaderboardScope.FRIENDS
    val board = (state.board as? BoardState.Ready)?.board?.takeIf { !friends }

    val weekEnd = board?.weekEndsAtEpochMillis

    ScenePage(
        sheetTop = if (board != null && board.entries.isNotEmpty()) KITE_SCENE else LOW_SCENE,
        modifier = modifier,
        maxShare = 0.66f,
        sheetPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        spacing = 8.dp,
        scene = {
            RankSky()
            if (board != null) Kites(board, onOpenPlayer)
        },
        header = {
            Column {
                ScopeTabs(state.scope, waiting, onSelect = viewModel::select)
                Row(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FittingText(
                        text = boardTitle(state.scope, board),
                        style = DeshTheme.typography.display,
                        color = Color.White,
                        modifier = Modifier.weight(1f).semantics { heading() },
                        maxLines = 1,
                        minSize = 16.sp,
                    )
                    if (friends) {
                        DeshIconButton(
                            iconRes = DeshIcons.PersonAdd,
                            description = stringResource(R.string.friends_add),
                            onClick = onAddFriend,
                            container = DeshTheme.colors.gold,
                            tint = Ink,
                        )
                    } else if (weekEnd != null) {
                        Text(
                            daysLeft(weekEnd),
                            style = DeshTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                }
            }
        },
        footer = board?.me?.let { me -> { MyRow(me, board) } },
    ) {
        if (friends) {
            FriendsPane(onOpenPlayer, onAddFriend, onDuel, onOpenDuel)
        } else when (val s = state.board) {
            BoardState.Loading -> LoadingScreen(Modifier.height(STATE_HEIGHT))
            is BoardState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::refresh, modifier = Modifier.height(STATE_HEIGHT))
            is BoardState.Ready -> Board(s.board, onOpenPlayer, pickDistrict)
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
private fun boardTitle(scope: LeaderboardScope, board: Leaderboard?): String = when (scope) {
    LeaderboardScope.WEEKLY ->
        board?.league?.let { stringResource(R.string.league_title, leagueName(it.tier)) } ?: stringResource(R.string.lb_week_title)
    LeaderboardScope.ALL_TIME -> stringResource(R.string.lb_all_time_title)
    LeaderboardScope.DISTRICT ->
        board?.district?.let { localName(it.nameBn, it.nameEn) } ?: stringResource(R.string.lb_tab_district)
    LeaderboardScope.FRIENDS -> stringResource(R.string.friends_title)
}

/** The boards as plain words over the sky; the chosen one is gold. */
@Composable
private fun ScopeTabs(selected: LeaderboardScope, waitingRequests: Int, onSelect: (LeaderboardScope) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp).selectableGroup()) {
        LeaderboardScope.entries.forEach { scope ->
            val chosen = scope == selected
            Row(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(Radius.full)
                    .selectable(chosen, role = Role.Tab) { onSelect(scope) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(scope.label()),
                    style = DeshTheme.typography.titleSmall,
                    color = if (chosen) DeshTheme.colors.gold else Color.White,
                )
                if (scope == LeaderboardScope.FRIENDS && waitingRequests > 0) {
                    CountBadge(waitingRequests, stringResource(R.string.friends_waiting, localDigits(waitingRequests)))
                }
            }
        }
    }
}

private fun LeaderboardScope.label(): Int = when (this) {
    LeaderboardScope.WEEKLY -> R.string.lb_tab_weekly
    LeaderboardScope.ALL_TIME -> R.string.lb_tab_all_time
    LeaderboardScope.DISTRICT -> R.string.lb_tab_district
    LeaderboardScope.FRIENDS -> R.string.lb_tab_friends
}

// ---- The sky ----------------------------------------------------------------

@Composable
private fun BoxScope.RankSky() {
    val palette = scenePalette(ScenePalette.Day)
    val cloud = Color.White.copy(alpha = if (DeshTheme.colors.isDark) NIGHT_CLOUD_ALPHA else CLOUD_ALPHA)
    SceneCanvas(Modifier.fillMaxSize()) {
        val sheet = sceneHeight - SHEET_OVERLAP_UNITS
        drawSky(palette, Offset(206f, sheet * 0.84f), 92f)
        cloud(cloud, 340f, sheet * 0.39f)
        cloud(cloud, -28f, sheet * 0.65f)
        drawTrees(palette.farGround, sheet - 34f)
    }
}

private fun DrawScope.cloud(color: Color, x: Float, y: Float) {
    drawRoundRect(color, Offset(x, y), Size(90f, 16f), CornerRadius(8f))
    drawRoundRect(color, Offset(x + 22f, y - 12f), Size(42f, 20f), CornerRadius(10f))
}

/** Where a kite hangs in the sky (as shares of it), how wide it is and its two colours. */
private class KitePlace(val x: Float, val y: Float, val width: Float, val top: Color, val bottom: Color)

@Composable
private fun BoxScope.Kites(board: Leaderboard, onOpenPlayer: (String) -> Unit) {
    val top = board.entries.take(KITES)
    val me = board.me?.takeIf { mine -> board.scope != LeaderboardScope.ALL_TIME && mine.xp > 0 && top.none { it.userId == mine.userId } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = maxWidth / SCENE_WIDTH
        val sky = maxHeight / unit - SHEET_OVERLAP_UNITS
        // On a short phone the kites get smaller, so they never cover each other.
        val size = (sky / KITE_SCENE.value).coerceIn(0.62f, 1f)
        val brand = Color(0xFF4326E8)
        // The first kite hangs just under the headline, however tall the status bar is.
        val headline = (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + HEADLINE) / unit
        val first = maxOf(0.44f, (headline + 74f * size) / sky)
        // A low sky has room for one row of kites only.
        val low = sky < LOW_SKY
        val step = if (low) 0f else 1f
        val places = listOf(
            KitePlace(206f, first, 132f * size, DeshTheme.colors.gold, Coral),
            KitePlace(78f, first + 0.09f * step, 110f * size, Peach, DeshTheme.colors.gold),
            KitePlace(334f, first + 0.13f * step, 110f * size, Mint, Color.White),
        )
        top.forEachIndexed { index, leader ->
            key(leader.userId) {
                LeaderKite(leader, leader.displayName, leader.kiteValue(board.scope), places[index], unit, sky, onClick = { onOpenPlayer(leader.userId) })
            }
        }
        if (me != null && !low) {
            // The own kite climbs with the points, up to just under the third place.
            val third = top.getOrNull(KITES - 1)?.xp ?: me.xp
            val climbed = (me.xp.toFloat() / third.coerceAtLeast(1)).coerceIn(0f, 1f)
            val place = KitePlace(206f, 0.84f - 0.06f * climbed, 92f * size, Color.White, brand)
            LeaderKite(me, stringResource(R.string.lb_you), me.kiteValue(board.scope), place, unit, sky, own = true, onClick = null)
        }
    }
}

@Composable
private fun LeaderKite(
    leader: Leader,
    name: String,
    value: String,
    place: KitePlace,
    unit: Dp,
    sky: Float,
    own: Boolean = false,
    onClick: (() -> Unit)?,
) {
    val label = stringResource(R.string.lb_rank_label, localDigits(leader.rank), "$name, $value")
    val sway = rememberSway(leader.rank)
    // A kite flies to its new place when the board changes.
    val x by animateFloatAsState(place.x, tween(FLY_MILLIS, easing = DeshMotion.Ease), label = "x")
    val y by animateFloatAsState(sky * place.y - place.width / 2 - 8f, tween(FLY_MILLIS, easing = DeshMotion.Ease), label = "height")
    val width = unit * place.width
    val slot = maxOf(width, unit * NAME_WIDTH)
    Column(
        modifier = Modifier
            .offset { IntOffset((unit * x - slot / 2).roundToPx(), (unit * y).roundToPx()) }
            .width(slot)
            .then(if (onClick != null) Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick) else Modifier)
            .clearAndSetSemantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.graphicsLayer { rotationZ = sway() }, contentAlignment = Alignment.TopCenter) {
            Kite(place.top, place.bottom, width)
            Avatar(AvatarArt.of(leader.avatar, leader.userId), width * KITE_FACE, Modifier.offset(y = width * (1 - KITE_FACE) / 2))
        }
        Row(
            modifier = Modifier
                .background(if (own) DeshTheme.colors.gold else Ink, Radius.full)
                .padding(horizontal = 12.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                name,
                style = DeshTheme.typography.labelMedium,
                color = if (own) Ink else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(value, style = DeshTheme.typography.labelMedium, color = if (own) Ink else DeshTheme.colors.gold, maxLines = 1)
        }
    }
}

/** The tilt of a kite in the wind. Each one starts at another point of its way; without animations they hang straight. */
@Composable
private fun rememberSway(rank: Int): () -> Float {
    if (!motionOn()) return { 0f }
    val sway = rememberInfiniteTransition(label = "kite").animateFloat(
        initialValue = -SWAY,
        targetValue = SWAY,
        animationSpec = infiniteRepeatable(
            tween(SWAY_MILLIS, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
            StartOffset(rank * SWAY_PHASE_MILLIS % (2 * SWAY_MILLIS), StartOffsetType.FastForward),
        ),
        label = "sway",
    )
    return { sway.value }
}

@Composable
private fun Leader.kiteValue(scope: LeaderboardScope): String =
    if (scope == LeaderboardScope.ALL_TIME) stringResource(R.string.lb_level_short, localDigits(level)) else localGrouped(xp)

// ---- The list ---------------------------------------------------------------

@Composable
private fun ColumnScope.Board(board: Leaderboard, onOpenPlayer: (String) -> Unit, onPickDistrict: () -> Unit) {
    when (board.scope) {
        LeaderboardScope.WEEKLY -> board.league?.let { BoardNote(leagueLine(it, board.xpToNextRank)) }
        LeaderboardScope.ALL_TIME -> BoardNote(stringResource(R.string.lb_all_time_body))
        LeaderboardScope.FRIENDS -> Unit
        LeaderboardScope.DISTRICT -> {
            DistrictPicker(board.district, onPickDistrict)
            if (board.districts.isNotEmpty()) DistrictComparison(board.districts, selectedId = board.district?.id)
        }
    }
    val promotePlaces = board.league?.promotePlaces ?: 0
    board.entries.drop(KITES).forEach { leader ->
        key(leader.userId) {
            RankRow(leader, board.scope, onOpenPlayer, movesUp = leader.rank <= promotePlaces, own = leader.userId == board.me?.userId)
        }
    }
    val district = board.scope == LeaderboardScope.DISTRICT
    if (board.entries.isEmpty() && (!district || board.district != null)) {
        EmptyBoard(stringResource(if (district) R.string.lb_empty_district_body else R.string.lb_empty_week_body))
    }
}

@Composable
private fun BoardNote(text: String) {
    Text(
        text,
        style = DeshTheme.typography.bodyMedium,
        color = DeshTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
    )
}

/** "The best 7 move up to Meghna, you need 61 more XP": what is at stake in the league. */
@Composable
private fun leagueLine(league: League, xpToNextRank: Int): String {
    val stake = if (league.promotePlaces > 0) {
        stringResource(R.string.league_promote_line, localDigits(league.promotePlaces), leagueName(league.tier + 1))
    } else {
        stringResource(R.string.league_top_line)
    }
    val next = if (xpToNextRank > 0) stringResource(R.string.lb_me_next, localDigits(xpToNextRank)) else null
    return listOfNotNull(stake, next).joinToString(". ")
}

/** How long the week still runs, in whole days. */
@Composable
private fun daysLeft(weekEndsAtEpochMillis: Long): String {
    val left = weekEndsAtEpochMillis - System.currentTimeMillis()
    val days = ((left + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt()
    return if (days > 1) stringResource(R.string.league_days_left, localDigits(days)) else stringResource(R.string.league_last_day)
}

@Composable
private fun Leader.rowValue(scope: LeaderboardScope): String =
    if (scope == LeaderboardScope.ALL_TIME) stringResource(R.string.lb_level_short, localDigits(level)) else localGrouped(xp)

@Composable
private fun RankRow(leader: Leader, scope: LeaderboardScope, onOpenPlayer: (String) -> Unit, movesUp: Boolean, own: Boolean) {
    val colors = DeshTheme.colors
    val content = if (own) colors.onGold else colors.textPrimary
    val value = leader.rowValue(scope)
    val label = stringResource(R.string.lb_rank_label, localDigits(leader.rank), "${leader.displayName}, $value")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.lg)
            .background(if (own) colors.gold else Color.Transparent)
            .clickable(role = Role.Button) { onOpenPlayer(leader.userId) }
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(localDigits(leader.rank), style = DeshTheme.typography.titleSmall, color = content, modifier = Modifier.widthIn(min = 24.dp))
        Avatar(AvatarArt.of(leader.avatar, leader.userId), 40.dp)
        Column(Modifier.weight(1f)) {
            Text(
                leader.displayName,
                style = DeshTheme.typography.titleSmall,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // On the district board everyone shares the district, so it is not repeated.
            val place = localName(leader.districtBn, leader.districtEn)
            if (scope != LeaderboardScope.DISTRICT && place != null) {
                Text(place, style = DeshTheme.typography.bodySmall, color = if (own) content else colors.textSecondary, maxLines = 1)
            }
        }
        if (movesUp) {
            Icon(painterResource(DeshIcons.ArrowUpward), null, tint = if (own) content else colors.success, modifier = Modifier.size(20.dp))
        }
        Text(value, style = DeshTheme.typography.titleSmall, color = content)
    }
}

/** The player's own row in gold, which stays in view under the list. */
@Composable
private fun MyRow(me: Leader, board: Leaderboard) {
    val colors = DeshTheme.colors
    val detail = when (board.scope) {
        LeaderboardScope.WEEKLY -> when {
            me.xp == 0L -> stringResource(R.string.lb_me_start)
            board.xpToNextRank > 0 -> stringResource(R.string.lb_me_next, localDigits(board.xpToNextRank))
            else -> stringResource(R.string.lb_me_top)
        }
        LeaderboardScope.ALL_TIME -> stringResource(R.string.lb_me_all_time, localDigits(me.level), localDigits(me.stars))
        LeaderboardScope.DISTRICT, LeaderboardScope.FRIENDS -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.gold, Radius.lg)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(localDigits(me.rank), style = DeshTheme.typography.titleSmall, color = colors.onGold)
        Avatar(AvatarArt.of(me.avatar, me.userId), 40.dp)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.lb_you), style = DeshTheme.typography.titleSmall, color = colors.onGold)
            if (detail != null) {
                Text(detail, style = DeshTheme.typography.bodySmall, color = colors.onGold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(me.rowValue(board.scope), style = DeshTheme.typography.titleSmall, color = colors.onGold)
    }
}

@Composable
private fun EmptyBoard(body: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Mascot(MascotPose.Trophy, 140.dp)
        Text(stringResource(R.string.lb_empty_title), style = DeshTheme.typography.headline, color = DeshTheme.colors.textPrimary)
        Text(
            body,
            style = DeshTheme.typography.bodyLarge,
            color = DeshTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

private const val KITES = 3
private val HEADLINE = 104.dp
private const val LOW_SKY = 360f
private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
private val KITE_SCENE = 500.dp
private val LOW_SCENE = 260.dp
private val STATE_HEIGHT = 420.dp
private const val SHEET_OVERLAP_UNITS = 40f
private const val CLOUD_ALPHA = 0.85f
private const val NIGHT_CLOUD_ALPHA = 0.14f
private const val KITE_FACE = 0.43f
private const val NAME_WIDTH = 128f
private const val SWAY = 3f
private const val SWAY_MILLIS = 4000
private const val SWAY_PHASE_MILLIS = 1700
private const val FLY_MILLIS = 600
private val Coral = Color(0xFFF27660)
private val Peach = Color(0xFFFF8A73)
private val Mint = Color(0xFF5CDFB0)
