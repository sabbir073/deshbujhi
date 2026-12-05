package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.StatKind
import com.smartlab.deshbujhi.core.designsystem.component.StatPill
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyState
import com.smartlab.deshbujhi.core.model.Player
import java.time.LocalTime

private val HeroShape = RoundedCornerShape(28.dp)
@Composable
fun HomeRoute(
    onOpenLevel: (level: Int) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenDaily: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Runs again when the player comes back from a round, so XP and rounds are fresh.
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier.fillMaxSize()) {
        when (val s = state) {
            HomeUiState.Loading -> LoadingScreen()

            HomeUiState.NoLevels -> MessageScreen(
                title = stringResource(R.string.home_no_levels_title),
                message = stringResource(R.string.home_no_levels_body),
                actionLabel = stringResource(R.string.home_retry),
                onAction = viewModel::load,
            )

            is HomeUiState.Failed -> MessageScreen(
                title = stringResource(if (s.offline) R.string.home_offline_title else R.string.home_error_title),
                message = stringResource(if (s.offline) R.string.home_offline_body else R.string.home_error_body),
                actionLabel = stringResource(R.string.home_retry),
                onAction = viewModel::load,
            )

            is HomeUiState.Ready -> HomeContent(
                state = s,
                onOpenLevel = { onOpenLevel(s.level.number) },
                onOpenSignIn = onOpenSignIn,
                onOpenShop = onOpenShop,
                onOpenStreak = onOpenStreak,
                onOpenDaily = onOpenDaily,
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Ready,
    onOpenLevel: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenDaily: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlayerHeader(state.player)
            StatRow(state.player, onOpenShop, onOpenStreak)

            if (state.allLevelsPassed) {
                NewLevelsComing(onReplay = onOpenLevel)
            } else {
                ContinueCard(state.level, state.player.playedToday, onContinue = onOpenLevel)
                DailyGoalCard(state.player)
            }
            state.daily?.let { DailyChallengeCard(it, onOpenDaily) }

            if (state.canSignIn) {
                SaveProgressCard(onSignIn = onOpenSignIn)
            }
        }
    }
}

@Composable
private fun PlayerHeader(player: Player) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlayerAvatar(AvatarArt.of(player.avatar, seed = player.id), 48.dp, player.frame)
        Column(Modifier.weight(1f)) {
            Text(greeting(), style = DeshTheme.typography.bodySmall, color = DeshTheme.colors.textSecondary)
            Text(
                player.displayName,
                style = DeshTheme.typography.titleMedium,
                color = DeshTheme.colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun greeting(): String {
    val hour = remember { LocalTime.now().hour }
    return stringResource(
        when (hour) {
            in MORNING -> R.string.home_greeting_morning
            in NOON -> R.string.home_greeting_noon
            in AFTERNOON -> R.string.home_greeting_afternoon
            in EVENING -> R.string.home_greeting_evening
            else -> R.string.home_greeting_night
        },
    )
}

private val MORNING = 5..11
private val NOON = 12..14
private val AFTERNOON = 15..17
private val EVENING = 18..20

@Composable
private fun StatRow(player: Player, onOpenShop: () -> Unit, onOpenStreak: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        StatPill(StatKind.Streak, localDigits(player.streakCurrent), stringResource(R.string.home_streak), onClick = onOpenStreak)
        // Coins are spent in the shop, and shields come from it.
        StatPill(StatKind.Coins, localGrouped(player.coins.toLong()), stringResource(R.string.home_coins), onClick = onOpenShop)
        StatPill(StatKind.Xp, localGrouped(player.xpTotal), stringResource(R.string.home_xp))
        StatPill(StatKind.Shield, localDigits(player.shields), stringResource(R.string.home_shields), onClick = onOpenShop)
    }
}

/** The purple card that takes the player straight back to their level. */
@Composable
private fun ContinueCard(level: Level, playedToday: Boolean, onContinue: () -> Unit) {
    val next = level.nextRound?.number
    Box(
        Modifier
            .fillMaxWidth()
            .softShadow(HeroShape, raised = true)
            .clip(HeroShape)
            .background(HeroBrush),
    ) {
        HeroBubbles()
        Mascot(MascotPose.Point, 150.dp, Modifier.align(Alignment.BottomEnd).offset(y = 8.dp))
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Tag(
                text = stringResource(R.string.home_level_chip, localDigits(level.number), level.titleBn),
                container = Color.White.copy(alpha = CHIP_ALPHA),
                contentColor = Color.White,
                iconRes = DeshIcons.WorkspacePremiumFilled,
                iconTint = DeshTheme.colors.gold,
            )
            Text(
                text = when {
                    next == null -> stringResource(R.string.home_continue_replay)
                    playedToday -> stringResource(R.string.home_continue_next, localDigits(next))
                    else -> stringResource(R.string.home_continue_waiting, localDigits(next))
                },
                style = DeshTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.width(200.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DeshProgressBar(
                    fraction = level.passedRounds.toFloat() / level.rounds.size.coerceAtLeast(1),
                    modifier = Modifier.width(110.dp),
                    track = Color.White.copy(alpha = TRACK_ALPHA),
                )
                Text(
                    stringResource(
                        R.string.home_rounds_passed_long,
                        localDigits(level.passedRounds),
                        localDigits(level.rounds.size),
                    ),
                    style = DeshTheme.typography.caption,
                    color = Color.White,
                )
            }
            DeshButton(
                text = stringResource(R.string.home_continue),
                onClick = onContinue,
                modifier = Modifier.width(168.dp),
                style = DeshButtonStyle.Gold,
                size = DeshButtonSize.Medium,
            )
        }
    }
}

/** The two faint circles that decorate a hero card. */
@Composable
internal fun HeroBubbles() {
    Box(Modifier.offset(x = 250.dp, y = (-40).dp).size(140.dp).background(Color.White.copy(alpha = BUBBLE_ALPHA), Radius.full))
    Box(Modifier.offset(x = (-30).dp, y = 150.dp).size(90.dp).background(Color.White.copy(alpha = BUBBLE_ALPHA), Radius.full))
}

private const val CHIP_ALPHA = 0.16f
private const val TRACK_ALPHA = 0.22f
private const val BUBBLE_ALPHA = 0.08f

@Composable
private fun DailyGoalCard(player: Player) {
    val colors = DeshTheme.colors
    val done = player.playedToday
    SurfaceCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (done) {
                IconTile(DeshIcons.Check, colors.successSoft, colors.success)
            } else {
                IconTile(DeshIcons.LocalFireDepartmentFilled, colors.coralSoft, colors.coral)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (done) R.string.home_goal_done_title else R.string.home_goal_title),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (done) {
                        stringResource(R.string.home_goal_done_body, localDigits(player.streakCurrent))
                    } else {
                        stringResource(R.string.home_goal_body, localDigits(player.streakCurrent + 1))
                    },
                    style = DeshTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Text(
                localDigits(if (done) "1/1" else "0/1"),
                style = DeshTheme.typography.titleMedium,
                color = if (done) colors.success else colors.textTertiary,
            )
        }
    }
}

/** The way into the daily challenge: the same questions for every player, once a day. */
@Composable
private fun DailyChallengeCard(daily: Daily, onOpen: () -> Unit) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(DeshIcons.BoltFilled, colors.goldSoft, colors.goldStrong)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.home_daily_title),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = when (daily.state) {
                        DailyState.READY -> stringResource(
                            R.string.home_daily_ready,
                            localDigits(daily.questionCount),
                            localDigits(daily.timeLimitSeconds / SECONDS_PER_MINUTE),
                        )
                        DailyState.RUNNING -> stringResource(R.string.home_daily_running)
                        DailyState.DONE -> stringResource(R.string.home_daily_done)
                    },
                    style = DeshTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Icon(
                painterResource(if (daily.state == DailyState.DONE) DeshIcons.Check else DeshIcons.ChevronRight),
                contentDescription = null,
                tint = if (daily.state == DailyState.DONE) colors.success else colors.textTertiary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private const val SECONDS_PER_MINUTE = 60

/** Shown to guests: their progress lives only on this phone until they sign in. */
@Composable
private fun SaveProgressCard(onSignIn: () -> Unit) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconTile(DeshIcons.ShieldFilled, colors.infoSoft, colors.info)
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.home_sign_in_title),
                        style = DeshTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        stringResource(R.string.home_sign_in_body),
                        style = DeshTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            DeshButton(
                text = stringResource(R.string.home_sign_in_google),
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Neutral,
                size = DeshButtonSize.Medium,
                iconRes = DeshIcons.Google,
                tintIcon = false,
            )
        }
    }
}

/** What the player sees once every published level is passed. */
@Composable
private fun NewLevelsComing(onReplay: () -> Unit) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(HeroBrush),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Tag(
                text = stringResource(R.string.home_new_levels_tag),
                container = Color.White.copy(alpha = CHIP_ALPHA),
                contentColor = Color.White,
                iconRes = DeshIcons.Construction,
                padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            )
            Mascot(MascotPose.Book, 210.dp)
        }
        Text(
            stringResource(R.string.home_all_levels_passed_title),
            style = DeshTheme.typography.headline,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.home_all_levels_passed_body),
            style = DeshTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(0.dp))
        DeshButton(
            text = stringResource(R.string.home_replay_levels),
            onClick = onReplay,
            modifier = Modifier.fillMaxWidth(),
            style = DeshButtonStyle.Neutral,
        )
    }
}
