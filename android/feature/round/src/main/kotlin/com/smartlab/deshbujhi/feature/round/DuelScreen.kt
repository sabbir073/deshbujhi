package com.smartlab.deshbujhi.feature.round

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTile
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTileState
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.ButtonPair
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.StatTile
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.component.answerTextColor
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onStatus
import com.smartlab.deshbujhi.core.designsystem.rememberTick
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelOutcome
import com.smartlab.deshbujhi.core.model.DuelSide
import com.smartlab.deshbujhi.core.model.DuelSideState
import com.smartlab.deshbujhi.core.model.DuelState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One duel: the invitation and its answer, the player's two minutes and the result.
 * [acceptAtOnce]: the player said yes on the notification already.
 * [onOpenDuel] moves on to the duel a rematch opened.
 */
@Composable
fun DuelRoute(
    code: String,
    onClose: () -> Unit,
    onOpenDuel: (code: String) -> Unit,
    modifier: Modifier = Modifier,
    acceptAtOnce: Boolean = false,
) {
    val viewModel = hiltViewModel<DuelViewModel, DuelViewModel.Factory>(
        key = "duel-$code",
        creationCallback = { factory -> factory.create(code, acceptAtOnce) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rematch by viewModel.rematch.collectAsStateWithLifecycle()
    LaunchedEffect(rematch) { rematch?.let(onOpenDuel) }
    val left by viewModel.left.collectAsStateWithLifecycle()
    LaunchedEffect(left) { if (left) onClose() }

    when (val s = state) {
        DuelUiState.Loading -> PlainPage(modifier) {
            DeshTopBar(stringResource(R.string.duel_title), onClose, stringResource(R.string.duel_close), close = true)
            LoadingScreen()
        }

        is DuelUiState.Failed -> PlainPage(modifier) {
            DeshTopBar(stringResource(R.string.duel_title), onClose, stringResource(R.string.duel_close), close = true)
            DuelFailed(s.reason, onRetry = viewModel::load, onClose = onClose)
        }

        is DuelUiState.Waiting -> DuelWaiting(
            state = s,
            onPlay = viewModel::start,
            onAccept = viewModel::accept,
            onDecline = viewModel::decline,
            onRefresh = viewModel::refresh,
            onProblemShown = viewModel::problemShown,
            onClose = onClose,
            modifier = modifier,
        )

        is DuelUiState.Playing -> DuelPlaying(
            state = s,
            onAnswer = viewModel::answer,
            onAnswerFailureShown = viewModel::answerFailureShown,
            onLeave = onClose,
            modifier = modifier,
        )

        is DuelUiState.Over ->
            if (s.duel.state == DuelState.EXPIRED) {
                PlainPage(modifier) {
                    DeshTopBar(stringResource(R.string.duel_title), onClose, stringResource(R.string.duel_close), close = true)
                    DuelWithoutResult(s, onCallAgain = viewModel::rematch, onClose = onClose)
                }
            } else {
                DuelResult(
                    state = s,
                    onRematch = viewModel::rematch,
                    onRematchFailureShown = viewModel::rematchFailureShown,
                    onClose = onClose,
                    modifier = modifier,
                )
            }
    }
}

/** A duel that was turned down, never answered, or not played in time. */
@Composable
private fun DuelWithoutResult(state: DuelUiState.Over, onCallAgain: () -> Unit, onClose: () -> Unit) {
    val duel = state.duel
    val (title, body) = when {
        duel.declined -> R.string.duel_declined_title to R.string.duel_declined_body
        !duel.accepted -> R.string.duel_expired_title to R.string.duel_unanswered_body
        else -> R.string.duel_expired_title to R.string.duel_expired_body
    }
    StateScreen(
        pose = MascotPose.Think,
        title = stringResource(title),
        message = stringResource(if (state.rematchFailed) R.string.duel_problem_other else body),
        actionLabel = stringResource(R.string.duel_call_again),
        onAction = onCallAgain,
        secondaryLabel = stringResource(R.string.round_back),
        onSecondary = onClose,
    )
}

@Composable
private fun DuelFailed(reason: DuelUiState.Failed.Reason, onRetry: () -> Unit, onClose: () -> Unit) {
    when (reason) {
        DuelUiState.Failed.Reason.OFFLINE -> FailedScreen(offline = true, onRetry = onRetry)
        DuelUiState.Failed.Reason.GONE -> MessageScreen(
            title = stringResource(R.string.duel_gone_title),
            message = stringResource(R.string.duel_gone_body),
            actionLabel = stringResource(R.string.round_back),
            onAction = onClose,
        )
        DuelUiState.Failed.Reason.OTHER -> MessageScreen(
            title = stringResource(R.string.duel_problem_other),
            message = stringResource(R.string.round_error_body),
            actionLabel = stringResource(R.string.round_retry),
            onAction = onRetry,
        )
    }
}

// ---- Waiting --------------------------------------------------------------

@Composable
private fun DuelWaiting(
    state: DuelUiState.Waiting,
    onPlay: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onRefresh: () -> Unit,
    onProblemShown: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val duel = state.duel
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val problem = when (state.problem) {
        DuelUiState.Waiting.Problem.START -> stringResource(R.string.duel_start_failed)
        DuelUiState.Waiting.Problem.OFFLINE -> stringResource(R.string.duel_problem_offline)
        DuelUiState.Waiting.Problem.OTHER -> stringResource(R.string.duel_problem_other)
        null -> null
    }
    LaunchedEffect(problem) {
        if (problem != null) {
            snackbar.showSnackbar(problem)
            onProblemShown()
        }
    }
    // The yes and the result come from the other player; look for them now and then, only while on screen.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lookEvery = if (duel.accepted) REFRESH_MILLIS else ANSWER_REFRESH_MILLIS
    LaunchedEffect(lifecycle, duel.myTurn, lookEvery) {
        if (duel.myTurn) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(lookEvery)
                onRefresh()
            }
        }
    }

    val rival = duel.opponent.displayName
    val label = stringResource(
        when {
            duel.calling -> R.string.duel_sent_label
            duel.invited -> R.string.duel_invited_label
            duel.myTurn -> R.string.duel_ready_label
            else -> R.string.duel_wait_label
        },
    )
    val body = when {
        duel.calling -> stringResource(R.string.duel_calling_body, rival)
        duel.invited -> stringResource(R.string.duel_invited_body, rival)
        !duel.myTurn -> stringResource(R.string.duel_wait_body, rival)
        duel.opponent.state == DuelSideState.DONE -> stringResource(R.string.duel_their_turn_done_body, rival)
        else -> stringResource(R.string.duel_ready_body)
    }
    val linkCopied = stringResource(R.string.duel_link_copied)
    val copyLink = stringResource(R.string.duel_copy_link)
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) {
        ShareSheet(Shareable.Invitation(Duel.link(duel.code)), stringResource(R.string.duel_invite_text), onDismiss = { sharing = false })
    }

    DuelPage(
        title = label,
        duel = duel,
        myLine = stringResource(
            when {
                duel.invited -> R.string.duel_not_answered
                duel.me.state == DuelSideState.DONE -> R.string.duel_done
                else -> R.string.duel_ready
            },
        ),
        rivalLine = stringResource(
            when {
                duel.calling -> R.string.duel_not_answered
                duel.opponent.state == DuelSideState.PLAYING -> R.string.duel_playing
                duel.opponent.state == DuelSideState.DONE -> R.string.duel_done
                else -> R.string.duel_ready
            },
        ),
        snackbar = snackbar,
        onClose = onClose,
        modifier = modifier,
        footer = {
            when {
                duel.invited -> ButtonPair { half ->
                    DeshButton(stringResource(R.string.duel_decline), onDecline, half, style = DeshButtonStyle.Neutral, enabled = !state.busy)
                    DeshButton(stringResource(R.string.duel_accept), onAccept, half, enabled = !state.busy)
                }
                duel.calling -> {
                    DeshButton(stringResource(R.string.duel_send_link), { sharing = true }, Modifier.fillMaxWidth(), iconRes = DeshIcons.Share)
                    DeshButton(
                        stringResource(R.string.duel_cancel),
                        onDecline,
                        Modifier.fillMaxWidth(),
                        style = DeshButtonStyle.Neutral,
                        enabled = !state.busy,
                    )
                }
                duel.myTurn -> DeshButton(stringResource(R.string.duel_play_now), onPlay, Modifier.fillMaxWidth(), enabled = !state.busy)
                else -> DeshButton(stringResource(R.string.duel_ok), onClose, Modifier.fillMaxWidth())
            }
        },
    ) {
        Text(body, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textPrimary)
        // Only the one who called has someone to send the link to.
        if (duel.calling) SurfaceCard(
            Modifier.fillMaxWidth().semantics { contentDescription = copyLink },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            onClick = {
                context.copyText(Duel.link(duel.code))
                // Android 13 and later show their own note when something is copied.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) scope.launch { snackbar.showSnackbar(linkCopied) }
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(DeshIcons.Link), null, tint = DeshTheme.colors.textBrand, modifier = Modifier.size(22.dp))
                Text(
                    Duel.shortLink(duel.code),
                    style = DeshTheme.typography.latinLabel,
                    color = DeshTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(painterResource(DeshIcons.ContentCopy), null, tint = DeshTheme.colors.textBrand, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** The page of the waiting and result screens: both players under the evening sky, the rest on the sheet. */
@Composable
private fun DuelPage(
    title: String,
    duel: Duel,
    myLine: String,
    rivalLine: String,
    snackbar: SnackbarHostState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier) {
        ScenePage(
            sheetTop = 440.dp,
            scene = {
                LandscapeScene(level = null, palette = scenePalette(ScenePalette.Late), sunX = 206f, sunAbove = 170f, sunRadius = 90f, palmX = 384f)
            },
            header = {
                Column(Modifier.fillMaxSize()) {
                    DeshTopBar("", onClose, stringResource(R.string.duel_close), close = true, contentColor = Color.White)
                    FittingText(
                        title,
                        DeshTheme.typography.display,
                        Color.White,
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp).semantics { heading() },
                        textAlign = TextAlign.Center,
                    )
                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                        VersusRow(duel, myLine, rivalLine)
                    }
                }
            },
            footer = footer,
            sheet = content,
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

/** The two players face to face: the player in a gold ring, the rival in a white one. */
@Composable
private fun VersusRow(duel: Duel, myLine: String, rivalLine: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        VersusSide(duel.me, stringResource(R.string.duel_you), myLine, ring = DeshTheme.colors.gold)
        Box(Modifier.padding(top = 20.dp).size(56.dp).background(Ink, Radius.full), contentAlignment = Alignment.Center) {
            Text("VS", style = DeshTheme.typography.latinLabel, color = Color.White)
        }
        VersusSide(duel.opponent, duel.opponent.displayName, rivalLine, ring = Color.White)
    }
}

@Composable
private fun VersusSide(side: DuelSide, name: String, line: String, ring: Color) {
    Column(
        modifier = Modifier.width(132.dp).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FramedAvatar(AvatarArt.of(side.avatar, seed = side.userId), 92.dp, ring)
        Text(
            name,
            style = DeshTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            line,
            style = DeshTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.background(Ink, Radius.full).padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

// ---- Play -----------------------------------------------------------------

@Composable
private fun DuelPlaying(
    state: DuelUiState.Playing,
    onAnswer: (String) -> Unit,
    onAnswerFailureShown: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    BackHandler(enabled = !confirmLeave) { confirmLeave = true }

    val answerFailed = stringResource(R.string.duel_answer_failed)
    LaunchedEffect(state.answerFailed) {
        if (state.answerFailed) {
            snackbar.showSnackbar(answerFailed)
            onAnswerFailureShown()
        }
    }

    val duel = state.duel
    val tick = rememberTick()
    QuizPage(
        title = stringResource(R.string.duel_with, duel.opponent.displayName),
        closeLabel = stringResource(R.string.duel_close),
        onClose = { confirmLeave = true },
        route = QuizRoute(List(state.questions.size) { it < duel.me.marks.size }, state.index),
        clock = QuizClock(state.secondsLeft, duel.timeLimitSeconds, LAST_SECONDS),
        snackbar = snackbar,
        modifier = modifier,
    ) {
        ProgressCard(duel)
        QuestionText(state.question.prompt)
        val letters = stringResource(R.string.round_option_letters)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.question.items.forEachIndexed { index, item ->
                val locked = item.id == state.lockedItemId
                val tile = if (locked) AnswerTileState.Selected else AnswerTileState.Default
                key(item.id) {
                    AnswerTile(
                        state = tile,
                        badge = letters.getOrNull(index)?.toString().orEmpty(),
                        modifier = Modifier.selectable(
                            selected = locked,
                            enabled = state.lockedItemId == null,
                            role = Role.RadioButton,
                            interactionSource = null,
                            indication = null,
                            onClick = {
                                tick()
                                onAnswer(item.id)
                            },
                        ),
                    ) {
                        Text(
                            item.text,
                            style = DeshTheme.typography.titleSmall,
                            color = answerTextColor(tile),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (confirmLeave) {
        DeshDialog(onDismiss = { confirmLeave = false }) {
            Mascot(MascotPose.Shocked, 110.dp)
            Text(
                stringResource(R.string.duel_leave_title),
                style = DeshTheme.typography.headline,
                color = DeshTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.duel_leave_body),
                style = DeshTheme.typography.bodyLarge,
                color = DeshTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            DeshButton(stringResource(R.string.duel_leave_stay), { confirmLeave = false }, Modifier.fillMaxWidth())
            DeshButton(
                text = stringResource(R.string.duel_leave_confirm),
                onClick = onLeave,
                modifier = Modifier.width(160.dp),
                style = DeshButtonStyle.Ghost,
                size = DeshButtonSize.Medium,
            )
        }
    }
}

/** Both players' answers so far. The rival's row is their finished part, shown as a ghost to race against. */
@Composable
private fun ProgressCard(duel: Duel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(DeshTheme.colors.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ProgressRow(duel.me, stringResource(R.string.duel_you), duel.questionCount)
        if (duel.opponent.state == DuelSideState.DONE) {
            ProgressRow(duel.opponent, duel.opponent.displayName, duel.questionCount)
        }
    }
}

@Composable
private fun ProgressRow(side: DuelSide, name: String, total: Int) {
    val colors = DeshTheme.colors
    val right = side.marks.count { it }
    val description = stringResource(
        R.string.duel_marks,
        name,
        localDigits(right),
        localDigits(side.marks.size - right),
    )
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Avatar(AvatarArt.of(side.avatar, seed = side.userId), 32.dp)
        Text(
            name,
            style = DeshTheme.typography.labelMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        repeat(total) { index ->
            when (side.marks.getOrNull(index)) {
                true -> MarkDot(colors.success, DeshIcons.Check)
                false -> MarkDot(colors.danger, DeshIcons.Close)
                null -> Box(Modifier.size(26.dp).background(colors.surfaceMuted, Radius.full))
            }
        }
    }
}

@Composable
private fun MarkDot(color: Color, @DrawableRes iconRes: Int) {
    Box(Modifier.size(26.dp).background(color, Radius.full), contentAlignment = Alignment.Center) {
        Icon(painterResource(iconRes), null, tint = DeshTheme.colors.onStatus, modifier = Modifier.size(16.dp))
    }
}

// ---- Result ---------------------------------------------------------------

@Composable
private fun DuelResult(
    state: DuelUiState.Over,
    onRematch: () -> Unit,
    onRematchFailureShown: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val duel = state.duel
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val rematchFailed = stringResource(R.string.duel_problem_other)
    LaunchedEffect(state.rematchFailed) {
        if (state.rematchFailed) {
            snackbar.showSnackbar(rematchFailed)
            onRematchFailureShown()
        }
    }
    BackHandler(onBack = onClose)

    val rival = duel.opponent.displayName
    val title = when (duel.outcome) {
        DuelOutcome.WON -> stringResource(R.string.duel_won)
        DuelOutcome.LOST -> stringResource(R.string.duel_lost, rival)
        else -> stringResource(R.string.duel_draw)
    }
    val record = localDigits("${duel.wins}-${duel.losses}")
    val shareText = stringResource(
        if (duel.outcome == DuelOutcome.WON) R.string.duel_share_won else R.string.duel_share_other,
        rival,
        localDigits("${duel.me.correctCount}/${duel.questionCount}"),
    )
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) ShareSheet(Shareable.Made(Shareable.Kind.DUEL, duel.code), shareText, onDismiss = { sharing = false })

    DuelPage(
        title = title,
        duel = duel,
        myLine = scoreLine(duel.me, duel.questionCount),
        rivalLine = scoreLine(duel.opponent, duel.questionCount),
        snackbar = snackbar,
        onClose = onClose,
        modifier = modifier,
        footer = {
            DeshButton(stringResource(R.string.duel_rematch), onRematch, Modifier.fillMaxWidth(), enabled = !state.rematching)
            DeshButton(
                stringResource(R.string.duel_share),
                { sharing = true },
                Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Neutral,
            )
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("+" + localDigits(duel.me.xp), stringResource(R.string.duel_tile_xp), Modifier.weight(1f))
            StatTile("+" + localDigits(duel.me.coins), stringResource(R.string.duel_tile_coins), Modifier.weight(1f))
            StatTile(record, stringResource(R.string.duel_tile_record), Modifier.weight(1f))
        }
        if (duel.me.xp == 0 && duel.me.correctCount > 0) {
            Text(stringResource(R.string.duel_unpaid_note), style = DeshTheme.typography.bodyMedium, color = DeshTheme.colors.textSecondary)
        }
    }
}

/** "৫/৫ · ১:২০": the score and the time a part took. */
@Composable
private fun scoreLine(side: DuelSide, total: Int): String = stringResource(
    R.string.duel_score_line,
    localDigits(side.correctCount),
    localDigits(total),
    localDigits("%d:%02d".format(side.seconds / SECONDS_PER_MINUTE, side.seconds % SECONDS_PER_MINUTE)),
)

private fun Context.copyText(text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(text, text))
}

private val CardShape = RoundedCornerShape(20.dp)

private const val SECONDS_PER_MINUTE = 60
private const val LAST_SECONDS = 20L
private const val REFRESH_MILLIS = 15_000L
private const val ANSWER_REFRESH_MILLIS = 5_000L
