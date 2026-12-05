package com.smartlab.deshbujhi.feature.round

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTile
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTileState
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.TimerPill
import com.smartlab.deshbujhi.core.designsystem.component.TimerState
import com.smartlab.deshbujhi.core.designsystem.component.cssGradient
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelOutcome
import com.smartlab.deshbujhi.core.model.DuelSide
import com.smartlab.deshbujhi.core.designsystem.component.DeshOverlayIconButton
import com.smartlab.deshbujhi.core.model.DuelSideState
import com.smartlab.deshbujhi.core.model.DuelState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One duel: the invitation, the player's two minutes and the result.
 * [onOpenDuel] moves on to the duel a rematch opened.
 */
@Composable
fun DuelRoute(
    code: String,
    onClose: () -> Unit,
    onOpenDuel: (code: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<DuelViewModel, DuelViewModel.Factory>(
        key = "duel-$code",
        creationCallback = { factory -> factory.create(code) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rematch by viewModel.rematch.collectAsStateWithLifecycle()
    LaunchedEffect(rematch) { rematch?.let(onOpenDuel) }

    when (val s = state) {
        DuelUiState.Loading -> PlainScreen(modifier) {
            DeshTopBar(stringResource(R.string.duel_title), onClose, stringResource(R.string.duel_close), close = true)
            LoadingScreen()
        }

        is DuelUiState.Failed -> PlainScreen(modifier) {
            DeshTopBar(stringResource(R.string.duel_title), onClose, stringResource(R.string.duel_close), close = true)
            DuelFailed(s.reason, onRetry = viewModel::load, onClose = onClose)
        }

        is DuelUiState.Waiting -> DuelWaiting(
            state = s,
            onPlay = viewModel::start,
            onRefresh = viewModel::refresh,
            onStartFailureShown = viewModel::startFailureShown,
            onClose = onClose,
            modifier = modifier,
        )

        is DuelUiState.Playing -> PlainScreen(modifier) {
            DuelPlaying(
                state = s,
                onAnswer = viewModel::answer,
                onAnswerFailureShown = viewModel::answerFailureShown,
                onLeave = onClose,
            )
        }

        is DuelUiState.Over ->
            if (s.duel.state == DuelState.EXPIRED) {
                PlainScreen(modifier) {
                    DeshTopBar(stringResource(R.string.duel_title), onClose, stringResource(R.string.duel_close), close = true)
                    MessageScreen(
                        title = stringResource(R.string.duel_expired_title),
                        message = stringResource(R.string.duel_expired_body),
                        actionLabel = stringResource(R.string.round_back),
                        onAction = onClose,
                    )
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

@Composable
private fun PlainScreen(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content,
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
    onRefresh: () -> Unit,
    onStartFailureShown: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val duel = state.duel
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val startFailed = stringResource(R.string.duel_start_failed)
    LaunchedEffect(state.startFailed) {
        if (state.startFailed) {
            snackbar.showSnackbar(startFailed)
            onStartFailureShown()
        }
    }
    // The result arrives when the other player finishes; look for it now and then.
    LaunchedEffect(duel.myTurn) {
        while (!duel.myTurn) {
            delay(REFRESH_MILLIS)
            onRefresh()
        }
    }

    val rival = duel.opponent.displayName
    val label = stringResource(
        when {
            !duel.myTurn -> R.string.duel_wait_label
            duel.sent -> R.string.duel_sent_label
            else -> R.string.duel_invited_label
        },
    )
    val body = when {
        !duel.myTurn -> stringResource(R.string.duel_wait_body, rival)
        duel.opponent.state == DuelSideState.DONE -> stringResource(R.string.duel_their_turn_done_body, rival)
        duel.sent -> stringResource(R.string.duel_sent_body, rival)
        else -> stringResource(R.string.duel_invited_body, rival)
    }
    val linkCopied = stringResource(R.string.duel_link_copied)
    val copyLink = stringResource(R.string.duel_copy_link)

    DuelPage(modifier, snackbar, onClose) {
        Text(label, style = DeshTheme.typography.labelLarge, color = DeshTheme.colors.gold)
        VersusRow(
            duel = duel,
            myLine = stringResource(if (duel.myTurn) R.string.duel_ready else R.string.duel_done),
            rivalLine = stringResource(
                when (duel.opponent.state) {
                    DuelSideState.WAITING -> R.string.duel_waiting
                    DuelSideState.PLAYING -> R.string.duel_playing
                    DuelSideState.DONE -> R.string.duel_done
                },
            ),
        )
        Mascot(MascotPose.Timer, 150.dp)
        Text(
            body,
            style = DeshTheme.typography.bodyLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        Row(
            modifier = Modifier
                .clip(Radius.full)
                .background(Color.White.copy(alpha = TILE_ALPHA))
                .clickable(role = Role.Button, onClickLabel = copyLink) {
                    context.copyText(Duel.link(duel.code))
                    // Android 13 and later show their own note when something is copied.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { snackbar.showSnackbar(linkCopied) }
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(DeshIcons.Link), null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(Duel.shortLink(duel.code), style = DeshTheme.typography.latinLabel, color = Color.White)
            Icon(painterResource(DeshIcons.ContentCopy), null, tint = DeshTheme.colors.gold, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
        if (duel.myTurn) {
            DeshButton(
                stringResource(R.string.duel_play_now),
                onPlay,
                Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Gold,
                enabled = !state.starting,
            )
        } else {
            DeshButton(stringResource(R.string.duel_ok), onClose, Modifier.fillMaxWidth(), style = DeshButtonStyle.Gold)
        }
    }
}

/** The purple page of the waiting and result screens, with the two soft circles of the design. */
@Composable
private fun DuelPage(
    modifier: Modifier,
    snackbar: SnackbarHostState,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    LightStatusBarIcons()
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(cssGradient(size, PAGE_GRADIENT_DEGREES, PageTop, PageBottom))
                // Placed on the 412 wide frame of the design.
                val unit = size.width / DESIGN_WIDTH
                val tint = Color.White.copy(alpha = CIRCLE_ALPHA)
                drawCircle(tint, 100f * unit, Offset(40f * unit, 200f * unit))
                drawCircle(tint, 90f * unit, Offset(370f * unit, 590f * unit))
            },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, top = 64.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
            // Stays in its corner while the page scrolls, so there is always a way out.
            DeshOverlayIconButton(
                iconRes = DeshIcons.Close,
                description = stringResource(R.string.duel_close),
                onClick = onClose,
                modifier = Modifier.padding(start = 16.dp, top = 10.dp),
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

/** The two players face to face: the player in a gold ring, the rival in a coral one. */
@Composable
private fun VersusRow(duel: Duel, myLine: String, rivalLine: String) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        VersusSide(duel.me, stringResource(R.string.duel_you), myLine, ring = colors.gold)
        Box(Modifier.padding(top = 14.dp).size(64.dp), contentAlignment = Alignment.TopCenter) {
            // The darker disc below is the shadow of the design, drawn hard like a button's.
            Box(Modifier.offset(y = 4.dp).size(64.dp).background(VersusShadow, Radius.full))
            Box(Modifier.size(64.dp).background(colors.coral, Radius.full), contentAlignment = Alignment.Center) {
                Text("VS", style = DeshTheme.typography.latinLabel, color = Color.White)
            }
        }
        VersusSide(duel.opponent, duel.opponent.displayName, rivalLine, ring = colors.coral)
    }
}

@Composable
private fun VersusSide(side: DuelSide, name: String, line: String, ring: Color) {
    Column(
        modifier = Modifier.widthIn(max = 120.dp).semantics(mergeDescendants = true) {},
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
        Text(line, style = DeshTheme.typography.bodySmall, color = Color.White.copy(alpha = LINE_ALPHA))
    }
}

// ---- Play -----------------------------------------------------------------

@Composable
private fun ColumnScope.DuelPlaying(
    state: DuelUiState.Playing,
    onAnswer: (String) -> Unit,
    onAnswerFailureShown: () -> Unit,
    onLeave: () -> Unit,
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

    val time = localDigits("%02d:%02d".format(state.secondsLeft / SECONDS_PER_MINUTE, state.secondsLeft % SECONDS_PER_MINUTE))
    val timeDescription = stringResource(R.string.round_time_left, time)
    val duel = state.duel

    Box(Modifier.weight(1f)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                DeshIconButton(DeshIcons.Close, stringResource(R.string.duel_close), { confirmLeave = true }, outlined = true)
                Spacer(Modifier.weight(1f))
                TimerPill(
                    time = time,
                    fractionLeft = state.secondsLeft.toFloat() / duel.timeLimitSeconds.coerceAtLeast(1),
                    state = when {
                        state.secondsLeft <= LAST_SECONDS -> TimerState.LastMinute
                        state.secondsLeft <= WARNING_SECONDS -> TimerState.Warning
                        else -> TimerState.Calm
                    },
                    modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = timeDescription },
                )
            }
            ProgressCard(duel)
            QuestionCard(
                number = state.index + 1,
                total = state.questions.size,
                prompt = state.question.prompt,
            )
            val letters = stringResource(R.string.round_option_letters)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                state.question.items.forEachIndexed { index, item ->
                    val locked = item.id == state.lockedItemId
                    AnswerTile(
                        state = if (locked) AnswerTileState.Selected else AnswerTileState.Default,
                        badge = letters.getOrNull(index)?.toString().orEmpty(),
                        modifier = Modifier.selectable(
                            selected = locked,
                            enabled = state.lockedItemId == null,
                            role = Role.RadioButton,
                            interactionSource = null,
                            indication = null,
                            onClick = { onAnswer(item.id) },
                        ),
                    ) {
                        Text(
                            item.text,
                            style = DeshTheme.typography.titleSmall,
                            color = DeshTheme.colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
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
            .softShadow(CardShape)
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
            modifier = Modifier.width(44.dp),
        )
        repeat(total) { index ->
            when (side.marks.getOrNull(index)) {
                true -> MarkDot(colors.success, DeshIcons.Check)
                false -> MarkDot(colors.danger, DeshIcons.Close)
                null -> Box(Modifier.size(30.dp).background(colors.surfaceMuted, Radius.full))
            }
        }
    }
}

@Composable
private fun MarkDot(color: Color, @DrawableRes iconRes: Int) {
    Box(Modifier.size(30.dp).background(color, Radius.full), contentAlignment = Alignment.Center) {
        Icon(painterResource(iconRes), null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun QuestionCard(number: Int, total: Int, prompt: String) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(CardShape)
            .clip(CardShape)
            .background(colors.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Tag(
            text = stringResource(R.string.duel_question, localDigits(number), localDigits(total)),
            container = colors.coralSoft,
            contentColor = colors.coral,
            iconRes = DeshIcons.Swords,
        )
        Text(prompt, style = DeshTheme.typography.titleLarge, color = colors.textPrimary)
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
        Duel.link(duel.code).substringBefore("/d/"),
    )
    val shareTitle = stringResource(R.string.duel_share)

    DuelPage(modifier, snackbar, onClose) {
        Icon(
            painterResource(if (duel.outcome == DuelOutcome.WON) DeshIcons.CrownFilled else DeshIcons.Swords),
            contentDescription = null,
            tint = DeshTheme.colors.gold,
            modifier = Modifier.size(48.dp),
        )
        Text(
            title,
            style = DeshTheme.typography.display,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        VersusRow(duel, myLine = scoreLine(duel.me, duel.questionCount), rivalLine = scoreLine(duel.opponent, duel.questionCount))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ResultTile(DeshIcons.BoltFilled, "+" + localDigits(duel.me.xp), stringResource(R.string.duel_tile_xp))
            ResultTile(DeshIcons.PaidFilled, "+" + localDigits(duel.me.coins), stringResource(R.string.duel_tile_coins))
            ResultTile(DeshIcons.Swords, record, stringResource(R.string.duel_tile_record))
        }
        if (duel.me.xp == 0 && duel.me.correctCount > 0) {
            Text(
                stringResource(R.string.duel_unpaid_note),
                style = DeshTheme.typography.bodySmall,
                color = Color.White.copy(alpha = LINE_ALPHA),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
        Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
        DeshButton(
            stringResource(R.string.duel_rematch),
            onRematch,
            Modifier.fillMaxWidth(),
            style = DeshButtonStyle.Gold,
            enabled = !state.rematching,
        )
        DeshButton(
            stringResource(R.string.duel_share),
            { context.shareText(shareText, shareTitle) },
            Modifier.fillMaxWidth(),
            style = DeshButtonStyle.Neutral,
        )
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

@Composable
private fun RowScope.ResultTile(@DrawableRes iconRes: Int, value: String, label: String) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(Color.White.copy(alpha = TILE_ALPHA), TileShape)
            .padding(vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(iconRes), null, tint = DeshTheme.colors.gold, modifier = Modifier.size(20.dp))
            Text(value, style = DeshTheme.typography.titleMedium, color = Color.White)
        }
        Text(label, style = DeshTheme.typography.caption, color = Color.White.copy(alpha = LABEL_ALPHA))
    }
}

private fun Context.copyText(text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(text, text))
}

private fun Context.shareText(text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, chooserTitle))
}

private val CardShape = RoundedCornerShape(20.dp)
private val TileShape = RoundedCornerShape(18.dp)
private val PageTop = Color(0xFF6A4BFF)
private val PageBottom = Color(0xFF2A1B7A)
private val VersusShadow = Color(0xFFC42036)

private const val PAGE_GRADIENT_DEGREES = 114.24
private const val DESIGN_WIDTH = 412f
private const val CIRCLE_ALPHA = 0.1f
private const val TILE_ALPHA = 0.12f
private const val LABEL_ALPHA = 0.8f
private const val LINE_ALPHA = 0.85f
private const val SECONDS_PER_MINUTE = 60
private const val WARNING_SECONDS = 90L
private const val LAST_SECONDS = 20L
private const val REFRESH_MILLIS = 15_000L
