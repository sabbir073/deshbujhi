package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.EventBadge
import com.smartlab.deshbujhi.core.designsystem.component.EventFront
import com.smartlab.deshbujhi.core.designsystem.component.EventScene
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.LocalCalmDay
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.StatTile
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.EventLeader
import com.smartlab.deshbujhi.core.model.EventResult
import com.smartlab.deshbujhi.core.model.Player

/** What the result of an event quiz shows on top of itself. */
private enum class EventPane { Result, Answers }

/** A special day: its page, the quiz against the clock, and the result. */
@Composable
fun EventRoute(
    onClose: () -> Unit,
    onOpenPlayer: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EventViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // No doyel on a day of remembrance, not even in the dialogs of its quiz.
    CompositionLocalProvider(LocalCalmDay provides (state.event?.art?.calm == true)) {
        EventStates(state, viewModel, onClose, onOpenPlayer, modifier)
    }
}

private val EventUiState.event: Event?
    get() = when (this) {
        is EventUiState.Page -> event
        is EventUiState.Playing -> event
        is EventUiState.Done -> event
        EventUiState.Loading, is EventUiState.Failed -> null
    }

@Composable
private fun EventStates(
    state: EventUiState,
    viewModel: EventViewModel,
    onClose: () -> Unit,
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier,
) {
    var pane by rememberSaveable { mutableStateOf(EventPane.Result) }
    var sharing by rememberSaveable { mutableStateOf(false) }

    when (val s = state) {
        is EventUiState.Page -> EventPage(
            state = s,
            onStart = viewModel::start,
            onStartFailureShown = viewModel::startFailureShown,
            onClose = onClose,
            onOpenPlayer = onOpenPlayer,
            modifier = modifier,
        )

        is EventUiState.Playing -> RoundContent(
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
            modifier = modifier,
            event = s.event.art,
        )

        is EventUiState.Done -> {
            // The result leads back to the event page, where the leaderboard has the new score.
            val backToEvent = {
                pane = EventPane.Result
                viewModel.load()
            }
            if (sharing) {
                ShareSheet(
                    Shareable.Made(Shareable.Kind.EVENT, s.event.key),
                    stringResource(R.string.event_share_text, s.event.title(), localDigits(s.result.correctCount), localDigits(s.result.total)),
                    onDismiss = { sharing = false },
                )
            }
            when (pane) {
                EventPane.Result -> {
                    BackHandler(onBack = backToEvent)
                    EventResultContent(
                        event = s.event,
                        result = s.result,
                        onSeeAnswers = { pane = EventPane.Answers },
                        onShare = { sharing = true },
                        onBack = backToEvent,
                        modifier = modifier,
                    )
                }

                EventPane.Answers -> PlainPage(modifier) {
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
            }
        }

        else -> PlainPage(modifier) {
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

/** The look the team gave the day. */
private val Event.art: EventArt get() = EventArt.of(this)

@Composable
private fun english(): Boolean = LocalConfiguration.current.locales[0].language == "en"

@Composable
private fun local(bn: String, en: String): String = if (english() && en.isNotBlank()) en else bn

@Composable
private fun Event.title(): String = local(titleBn, titleEn)

// ---- Page -----------------------------------------------------------------

@Composable
private fun EventPage(
    state: EventUiState.Page,
    onStart: () -> Unit,
    onStartFailureShown: () -> Unit,
    onClose: () -> Unit,
    onOpenPlayer: (String) -> Unit,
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
    val event = state.event
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) {
        ShareSheet(
            Shareable.Made(Shareable.Kind.EVENT, event.key),
            stringResource(R.string.event_invite_text, event.title()),
            onDismiss = { sharing = false },
        )
    }

    Box(modifier) {
        ScenePage(
            sheetTop = 390.dp,
            headerShade = art.shade,
            scene = {
                EventScene(art, Modifier.fillMaxSize())
                EventFront(art, bottom = 44.dp)
            },
            header = {
                DeshTopBar("", onClose, stringResource(R.string.event_back), contentColor = art.onImage) {
                    DeshIconButton(
                        DeshIcons.Share,
                        stringResource(R.string.event_share),
                        onClick = { sharing = true },
                        container = Color.Transparent,
                        tint = art.onImage,
                    )
                }
                // A day of remembrance has no countdown.
                if (!art.calm) Countdown(state.minutesLeft, Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 20.dp))
            },
            footer = {
                DeshButton(
                    text = stringResource(
                        when {
                            art.calm -> R.string.event_start_calm
                            event.me != null -> R.string.event_play_again
                            else -> R.string.event_play
                        },
                    ),
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.starting,
                    containerColor = art.accent,
                    contentColor = art.onAccent,
                )
            },
        ) {
            Text(
                event.title(),
                style = DeshTheme.typography.headline,
                color = DeshTheme.colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
            val intro = local(event.introBn, event.introEn)
            if (intro.isNotBlank()) {
                Text(intro, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textSecondary)
            }
            LimitedBadgeCard(event)
            if (art.calm) CalmNumbers(event) else Leaderboard(event, state.player, onOpenPlayer)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

/** How long the day still runs, in its two biggest units. */
@Composable
private fun Countdown(minutesLeft: Long, modifier: Modifier = Modifier) {
    val days = localDigits((minutesLeft / MINUTES_PER_DAY).toInt())
    val hours = localDigits((minutesLeft % MINUTES_PER_DAY / MINUTES_PER_HOUR).toInt())
    val minutes = localDigits((minutesLeft % MINUTES_PER_HOUR).toInt())
    Text(
        if (minutesLeft >= MINUTES_PER_DAY) {
            stringResource(R.string.event_left_days, days, hours)
        } else {
            stringResource(R.string.event_left_hours, hours, minutes)
        },
        style = DeshTheme.typography.labelMedium,
        color = Color.White,
        modifier = modifier.background(Ink, Radius.full).padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun LimitedBadgeCard(event: Event) {
    val colors = DeshTheme.colors
    val badge = event.badge
    val earned = badge.earnedAtEpochMillis != null
    SurfaceCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            EventBadge(event.art, 72.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.event_badge_title, local(badge.titleBn, badge.titleEn)),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (earned) {
                        stringResource(R.string.event_badge_earned)
                    } else {
                        stringResource(R.string.event_badge_rule, localDigits(event.badgeScore), localDigits(event.questionCount))
                    },
                    style = DeshTheme.typography.bodySmall,
                    color = if (earned) colors.successStrong else colors.textSecondary,
                )
            }
        }
    }
}

/** What a day of remembrance shows in place of a ranking. */
@Composable
private fun CalmNumbers(event: Event) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(localDigits(event.questionCount), stringResource(R.string.event_info_questions), Modifier.weight(1f))
        StatTile(localGrouped(event.players.toLong()), stringResource(R.string.event_info_played), Modifier.weight(1f))
    }
}

@Composable
private fun Leaderboard(event: Event, player: Player?, onOpenPlayer: (String) -> Unit) {
    val colors = DeshTheme.colors
    Column {
        Text(
            stringResource(R.string.event_leaderboard),
            style = DeshTheme.typography.titleMedium,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp).semantics { heading() },
        )
        if (event.leaders.isEmpty()) {
            Text(stringResource(R.string.event_leaderboard_empty), style = DeshTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        event.leaders.forEach { leader ->
            LeaderRow(event, leader, own = leader.userId == player?.id, onOpen = { onOpenPlayer(leader.userId) })
        }
        // A player below the top rows gets a row of their own under them.
        val me = event.me
        if (me != null && player != null && event.leaders.none { it.userId == player.id }) {
            LeaderRow(
                event = event,
                leader = EventLeader(me.rank, player.id, player.displayName, player.avatar, null, null, me.score),
                own = true,
                onOpen = { onOpenPlayer(player.id) },
            )
        }
    }
}

@Composable
private fun LeaderRow(event: Event, leader: EventLeader, own: Boolean, onOpen: () -> Unit) {
    val colors = DeshTheme.colors
    val content = if (own) colors.onGold else colors.textPrimary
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
            .clip(Radius.lg)
            .background(if (own) colors.gold else Color.Transparent)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = if (own) 12.dp else 4.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(rank, style = DeshTheme.typography.titleSmall, color = content, modifier = Modifier.widthIn(min = 22.dp))
        Avatar(AvatarArt.of(leader.avatar, seed = leader.userId), 40.dp)
        Text(
            name,
            style = DeshTheme.typography.titleSmall,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(score, style = DeshTheme.typography.titleSmall, color = content)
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
    val colors = DeshTheme.colors
    ScenePage(
        sheetTop = 390.dp,
        modifier = modifier,
        headerShade = art.shade,
        scene = {
            EventScene(art, Modifier.fillMaxSize())
            EventFront(art, bottom = 44.dp)
            if (art.mascot != null) {
                Mascot(MascotPose.Cheer, 150.dp, Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 44.dp))
            }
        },
        header = {
            DeshTopBar(event.title(), onBack, stringResource(R.string.event_back), contentColor = art.onImage)
            // On a disc of its own, so the score can be read on any picture.
            Box(
                Modifier.align(Alignment.CenterStart).padding(start = 24.dp).size(172.dp).background(colors.gold, Radius.full),
                contentAlignment = Alignment.Center,
            ) {
                FittingText(
                    localDigits("${result.correctCount}/${result.total}"),
                    DeshTheme.typography.brand,
                    Ink,
                    Modifier.padding(horizontal = 14.dp).semantics { heading() },
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        },
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeshButton(stringResource(R.string.daily_see_answers), onSeeAnswers, Modifier.weight(1f), style = DeshButtonStyle.Neutral)
                DeshButton(
                    stringResource(R.string.daily_share),
                    onShare,
                    Modifier.weight(1f),
                    containerColor = art.accent,
                    contentColor = art.onAccent,
                )
            }
        },
    ) {
        Text(
            stringResource(R.string.event_result_right, localDigits(result.correctCount), localDigits(result.total)),
            style = DeshTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(localDigits("${result.best}/${result.total}"), stringResource(R.string.event_result_best), Modifier.weight(1f))
            if (!art.calm) {
                StatTile(localGrouped(result.rank.toLong()), stringResource(R.string.event_result_rank), Modifier.weight(1f))
            }
        }
        val newBadge = result.newBadge
        when {
            newBadge != null -> NewBadgeRow(newBadge)
            event.badge.earnedAtEpochMillis != null -> ResultNote(stringResource(R.string.event_result_badge_have))
            else -> ResultNote(
                stringResource(R.string.event_result_badge_missed, localDigits(event.badgeScore), localDigits(result.total)),
            )
        }
    }
}

@Composable
private fun ResultNote(text: String) {
    Text(text, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textSecondary)
}

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * 60
