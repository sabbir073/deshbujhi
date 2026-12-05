package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Alpona
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.EventBadge
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.ShaheedMinar
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.EventLeader
import com.smartlab.deshbujhi.core.model.EventResult
import com.smartlab.deshbujhi.core.model.EventTheme
import com.smartlab.deshbujhi.core.model.Player

/** What the result of an event quiz shows on top of itself. */
private enum class EventPane { Result, Answers, Share }

/** A national-day event: its page, the quiz against the clock, and the result. */
@Composable
fun EventRoute(onClose: () -> Unit, modifier: Modifier = Modifier, viewModel: EventViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pane by rememberSaveable { mutableStateOf(EventPane.Result) }

    when (val s = state) {
        is EventUiState.Page -> EventPage(s, onStart = viewModel::start, onStartFailureShown = viewModel::startFailureShown, onClose, modifier)

        is EventUiState.Playing -> Screen(modifier) {
            RoundContent(
                state = s.round.copy(heading = s.event.title()),
                onGoTo = viewModel::goTo,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onSelectOption = viewModel::selectOption,
                onMoveStep = viewModel::moveOrderStep,
                onTapMatchItem = viewModel::tapMatchItem,
                onSubmit = viewModel::submit,
                onSubmitFailureShown = viewModel::submitFailureShown,
                onLeave = onClose,
            )
        }

        is EventUiState.Done -> {
            // The result leads back to the event page, where the leaderboard has the new score.
            val backToEvent = {
                pane = EventPane.Result
                viewModel.load()
            }
            when (pane) {
                EventPane.Result -> {
                    BackHandler(onBack = backToEvent)
                    EventResultContent(
                        event = s.event,
                        result = s.result,
                        onSeeAnswers = { pane = EventPane.Answers },
                        onShare = { pane = EventPane.Share },
                        onBack = backToEvent,
                        modifier = modifier,
                    )
                }

                EventPane.Answers -> Screen(modifier) {
                    BackHandler { pane = EventPane.Result }
                    ReviewPane(
                        title = stringResource(R.string.event_review_title),
                        summary = ReviewSummary(
                            correct = s.result.correctCount,
                            total = s.result.total,
                            extraValue = localDigits("${s.result.best}/${s.result.total}"),
                            extraLabel = stringResource(R.string.event_result_best),
                        ),
                        questions = s.result.questions,
                        onClose = { pane = EventPane.Result },
                    )
                }

                EventPane.Share -> {
                    BackHandler { pane = EventPane.Result }
                    ShareContent(shareCard(s.event, s.result, s.player), onBack = { pane = EventPane.Result }, modifier)
                }
            }
        }

        else -> Screen(modifier) {
            DeshTopBar(
                title = stringResource(R.string.event_title),
                onNavigate = onClose,
                navigateLabel = stringResource(R.string.event_back),
            )
            when ((s as? EventUiState.Failed)?.reason) {
                null -> LoadingScreen()
                EventUiState.Failed.Reason.NO_EVENT -> MessageScreen(
                    title = stringResource(R.string.event_none_title),
                    message = stringResource(R.string.event_none_body),
                    actionLabel = stringResource(R.string.round_back),
                    onAction = onClose,
                )
                else -> LoadFailed(s.reason == EventUiState.Failed.Reason.OFFLINE, onRetry = viewModel::load)
            }
        }
    }
}

@Composable
private fun Screen(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content,
    )
}

/** The look the app draws for the event's theme. */
private val Event.art: EventArt get() = EventArt.of(theme.key)

@Composable
private fun english(): Boolean = LocalConfiguration.current.locales[0].language == "en"

@Composable
private fun local(bn: String, en: String): String = if (english() && en.isNotBlank()) en else bn

@Composable
private fun Event.title(): String = local(titleBn, titleEn)

@Composable
private fun shareCard(event: Event, result: EventResult, player: Player?): ShareCardContent {
    val context = LocalContext.current
    val score = localDigits(result.correctCount)
    val total = localDigits(result.total)
    val name = player?.displayName.orEmpty()
    val title = event.title()
    return ShareCardContent(
        playerName = name,
        avatar = AvatarArt.of(player?.avatar, seed = player?.id.orEmpty()),
        levelNumber = 0,
        title = stringResource(
            when (event.theme) {
                EventTheme.VICTORY_DAY -> R.string.event_share_title_victory_day
                EventTheme.EKUSHE -> R.string.event_share_title_ekushe
                EventTheme.INDEPENDENCE_DAY -> R.string.event_share_title_independence_day
                EventTheme.BOISHAKH -> R.string.event_share_title_boishakh
            },
        ),
        comment = stringResource(R.string.event_share_comment, title, score, total),
        headline = stringResource(R.string.event_share_headline, name, title),
        shareText = stringResource(R.string.event_share_text, title, score, total, context.appLink()),
        event = event.art,
    )
}

// ---- Page -----------------------------------------------------------------

@Composable
private fun EventPage(
    state: EventUiState.Page,
    onStart: () -> Unit,
    onStartFailureShown: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val art = state.event.art
    val snackbar = remember { SnackbarHostState() }
    val startFailed = stringResource(R.string.event_start_failed)
    LaunchedEffect(state.startFailed) {
        if (state.startFailed) {
            snackbar.showSnackbar(startFailed)
            onStartFailureShown()
        }
    }
    LightStatusBarIcons()

    Box(modifier.fillMaxSize().drawBehind { drawRect(art.brush(size, PAGE_GRADIENT_DEGREES)) }) {
        // The design places its backdrop from the top of a frame with a status bar of 36dp.
        val statusBar = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
        val shift = statusBar - DESIGN_STATUS_BAR
        if (art.calm) {
            ShaheedMinar(Modifier.fillMaxWidth().offset(y = MINAR_TOP + shift).aspectRatio(MINAR_RATIO))
        } else {
            // The disc hangs over the right edge, as wide as the design draws it.
            Box(Modifier.align(Alignment.TopEnd).offset(x = DISC_OVERHANG, y = DISC_TOP + shift)) {
                Box(Modifier.size(DISC_SIZE).background(art.disc, Radius.full))
                if (art.alpona) Alpona(DISC_SIZE)
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BackCircle(onClose, if (art.calm) CALM_BACK_ALPHA else BACK_ALPHA)
                if (art.calm) CalmBody(state.event) else FestiveBody(state)
                Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
                DeshButton(
                    text = stringResource(
                        when {
                            art.calm -> R.string.event_start_calm
                            state.event.me != null -> R.string.event_play_again
                            else -> R.string.event_play
                        },
                    ),
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth(),
                    style = if (art.calm) DeshButtonStyle.Neutral else DeshButtonStyle.Gold,
                    enabled = !state.starting,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

@Composable
private fun BackCircle(onBack: () -> Unit, alpha: Float) {
    Box(Modifier.padding(vertical = 10.dp)) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(Radius.full)
                .background(Color.White.copy(alpha = alpha))
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(DeshIcons.ArrowBack),
                contentDescription = stringResource(R.string.event_back),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** The page of a festive event: the countdown, the limited badge and the leaderboard. */
@Composable
private fun ColumnScope.FestiveBody(state: EventUiState.Page) {
    val event = state.event
    val colors = DeshTheme.colors
    // The title may run under the mascot, which the design lets hang over the right edge.
    Row(
        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.Start, unbounded = true),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.event_special),
                style = DeshTheme.typography.labelSmall,
                color = EventInk,
                modifier = Modifier.background(colors.gold, Radius.full).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Text(
                event.title(),
                style = DeshTheme.typography.display,
                color = Color.White,
                modifier = Modifier.widthIn(max = TITLE_WIDTH).semantics { heading() },
            )
            Text(
                local(event.introBn, event.introEn),
                style = DeshTheme.typography.bodyLarge,
                color = Color.White,
                modifier = Modifier.width(200.dp),
            )
        }
        Mascot(event.art.mascot, size = 150.dp)
    }
    Countdown(state.minutesLeft)
    LimitedBadgeCard(event)
    LeaderboardCard(event, state.player)
}

@Composable
private fun Countdown(minutesLeft: Long) {
    val days = localDigits("%02d".format(minutesLeft / MINUTES_PER_DAY))
    val hours = localDigits("%02d".format(minutesLeft % MINUTES_PER_DAY / MINUTES_PER_HOUR))
    val minutes = localDigits("%02d".format(minutesLeft % MINUTES_PER_HOUR))
    val description = stringResource(R.string.event_time_left, days, hours, minutes)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = PANEL_ALPHA), RoundedCornerShape(20.dp))
            .padding(14.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(R.string.event_ends), style = DeshTheme.typography.labelLarge, color = Color.White)
        TimeBox(days, stringResource(R.string.event_days))
        TimeBox(hours, stringResource(R.string.event_hours))
        TimeBox(minutes, stringResource(R.string.event_minutes))
    }
}

@Composable
private fun TimeBox(value: String, unit: String) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier.background(colors.surface, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = DeshTheme.typography.titleMedium, color = colors.textPrimary)
        Text(unit, style = DeshTheme.typography.caption, color = colors.textSecondary)
    }
}

@Composable
private fun LimitedBadgeCard(event: Event) {
    val colors = DeshTheme.colors
    val badge = event.badge
    SurfaceCard(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EventBadge(event.art, 56.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.event_badge_title, local(badge.titleBn, badge.titleEn)),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (badge.earnedAtEpochMillis != null) {
                        stringResource(R.string.event_badge_earned)
                    } else {
                        stringResource(R.string.event_badge_rule, localDigits(event.badgeScore), localDigits(event.questionCount))
                    },
                    style = DeshTheme.typography.bodySmall,
                    color = if (badge.earnedAtEpochMillis != null) colors.successStrong else colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun LeaderboardCard(event: Event, player: Player?) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.event_leaderboard),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (event.leaders.isEmpty()) {
                Text(
                    stringResource(R.string.event_leaderboard_empty),
                    style = DeshTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            event.leaders.forEach { leader ->
                LeaderRow(event, leader, own = leader.userId == player?.id)
            }
            // A player below the top rows gets a row of their own under them.
            val me = event.me
            if (me != null && player != null && event.leaders.none { it.userId == player.id }) {
                val own = EventLeader(me.rank, player.id, player.displayName, player.avatar, null, null, me.score)
                LeaderRow(event, own, own = true)
            }
        }
    }
}

@Composable
private fun LeaderRow(event: Event, leader: EventLeader, own: Boolean) {
    val colors = DeshTheme.colors
    val name = when {
        own -> stringResource(R.string.event_you)
        else -> listOfNotNull(leader.displayName, local(leader.districtBn.orEmpty(), leader.districtEn.orEmpty()).takeIf { it.isNotBlank() })
            .joinToString(" · ")
    }
    val rank = localDigits(leader.rank)
    val score = stringResource(R.string.event_score, localDigits(leader.score), localDigits(event.questionCount))
    val description = stringResource(R.string.event_row, rank, name, score)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (own) colors.primarySoft else Color.Transparent, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(rank, style = DeshTheme.typography.labelLarge, color = if (own) colors.textBrand else colors.textSecondary)
        Avatar(AvatarArt.of(leader.avatar, seed = leader.userId), 32.dp)
        Text(
            name,
            style = DeshTheme.typography.labelMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(score, style = DeshTheme.typography.labelLarge, color = colors.successStrong)
    }
}

/** The page of 21 February: quiet, centred under the Shaheed Minar, with no countdown and no ranks. */
@Composable
private fun ColumnScope.CalmBody(event: Event) {
    val centred = Modifier.align(Alignment.CenterHorizontally)
    Spacer(Modifier.height(MINAR_SPACE))
    Text(
        event.title(),
        style = DeshTheme.typography.display,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = centred.semantics { heading() },
    )
    Text(
        stringResource(R.string.event_ekushe_subtitle),
        style = DeshTheme.typography.titleSmall,
        color = Color.White.copy(alpha = SUBTITLE_ALPHA),
        textAlign = TextAlign.Center,
        modifier = centred,
    )
    Text(
        local(event.introBn, event.introEn),
        style = DeshTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = BODY_ALPHA),
        textAlign = TextAlign.Center,
        modifier = centred.widthIn(max = 320.dp),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CalmTile(DeshIcons.Quiz, localDigits(event.questionCount), stringResource(R.string.event_info_questions))
        CalmTile(
            DeshIcons.WorkspacePremiumFilled,
            stringResource(R.string.event_info_badge_count, localDigits(1)),
            stringResource(R.string.event_info_badge),
        )
        CalmTile(DeshIcons.Group, localGrouped(event.players.toLong()), stringResource(R.string.event_info_played))
    }
    Row(
        modifier = centred,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Mascot(event.art.mascot, size = 84.dp)
        Text(
            stringResource(R.string.event_ekushe_note),
            style = DeshTheme.typography.bodySmall,
            color = Color.White.copy(alpha = NOTE_ALPHA),
            modifier = Modifier.width(220.dp),
        )
    }
}

@Composable
private fun RowScope.CalmTile(@DrawableRes iconRes: Int, value: String, label: String) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(Color.White.copy(alpha = CALM_TILE_ALPHA), RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(value, style = DeshTheme.typography.titleSmall, color = Color.White)
        }
        Text(label, style = DeshTheme.typography.caption, color = Color.White.copy(alpha = NOTE_ALPHA))
    }
}

// ---- Result ---------------------------------------------------------------

@Composable
private fun EventResultContent(
    event: Event,
    result: EventResult,
    onSeeAnswers: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val art = event.art
    val gold = DeshTheme.colors.gold
    LightStatusBarIcons()
    Box(modifier.fillMaxSize().drawBehind { drawRect(art.brush(size, PAGE_GRADIENT_DEGREES)) }) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.align(Alignment.Start)) { BackCircle(onBack, if (art.calm) CALM_BACK_ALPHA else BACK_ALPHA) }
                Mascot(art.mascot, size = 170.dp)
                Text(event.title(), style = DeshTheme.typography.labelLarge, color = gold, textAlign = TextAlign.Center)
                Text(
                    localDigits("${result.correctCount}/${result.total}"),
                    style = DeshTheme.typography.display,
                    color = Color.White,
                    modifier = Modifier.semantics {
                        heading()
                    },
                )
                Text(
                    stringResource(R.string.event_result_right, localDigits(result.correctCount), localDigits(result.total)),
                    style = DeshTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                val newBadge = result.newBadge
                when {
                    newBadge != null -> NewBadgeRow(newBadge)
                    event.badge.earnedAtEpochMillis != null -> ResultNote(stringResource(R.string.event_result_badge_have))
                    else -> ResultNote(
                        stringResource(R.string.event_result_badge_missed, localDigits(event.badgeScore), localDigits(result.total)),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RewardTile(
                        DeshIcons.TrophyFilled,
                        gold,
                        localDigits("${result.best}/${result.total}"),
                        stringResource(R.string.event_result_best),
                        Modifier.weight(1f),
                    )
                    RewardTile(
                        DeshIcons.Leaderboard,
                        gold,
                        localGrouped(result.rank.toLong()),
                        stringResource(R.string.event_result_rank),
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DeshButton(
                        stringResource(R.string.daily_see_answers),
                        onSeeAnswers,
                        Modifier.weight(1f),
                        style = DeshButtonStyle.Neutral,
                    )
                    DeshButton(stringResource(R.string.daily_share), onShare, Modifier.weight(1f), style = DeshButtonStyle.Gold)
                }
            }
        }
    }
}

@Composable
private fun ResultNote(text: String) {
    Text(
        text,
        style = DeshTheme.typography.bodySmall,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .background(Color.White.copy(alpha = PANEL_ALPHA), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

// The event screens keep their own colours in both themes, like the pictures they are drawn around.
private val EventInk = Color(0xFF1B1640)

private const val PAGE_GRADIENT_DEGREES = 114.24
private val DESIGN_STATUS_BAR = 36.dp
private val DISC_SIZE = 260.dp
private val DISC_TOP = 40.dp
private val DISC_OVERHANG = 38.dp
private val MINAR_TOP = 40.dp
private const val MINAR_RATIO = 412f / 300f
private val MINAR_SPACE = 250.dp
private val TITLE_WIDTH: Dp = 300.dp
private const val BACK_ALPHA = 0.18f
private const val CALM_BACK_ALPHA = 0.14f
private const val PANEL_ALPHA = 0.12f
private const val CALM_TILE_ALPHA = 0.08f
private const val SUBTITLE_ALPHA = 0.8f
private const val BODY_ALPHA = 0.85f
private const val NOTE_ALPHA = 0.75f
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * 60
