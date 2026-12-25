package com.smartlab.deshbujhi.feature.round

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.DeshSwitch
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.QuestionDot
import com.smartlab.deshbujhi.core.designsystem.component.QuestionDotState
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.answeredCount
import com.smartlab.deshbujhi.core.model.isAnsweredBy

@Composable
fun RoundRoute(
    levelNumber: Int,
    roundNumber: Int,
    launchId: String,
    onFinished: (attemptId: String) -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<RoundViewModel, RoundViewModel.Factory>(
        creationCallback = { factory -> factory.create(levelNumber, roundNumber, launchId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lockScreenTimer by viewModel.lockScreenTimer.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // The answer needs no handling: without the permission the round works as before.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onLeave() }
    val leave = {
        val mustAsk = lockScreenTimer && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (mustAsk) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) else onLeave()
    }

    when (val s = state) {
        RoundUiState.Loading -> PlainPage(modifier) {
            // A slow network must not leave the player on a spinner with no way out.
            DeshTopBar(
                title = stringResource(R.string.round_loading_title, localDigits(roundNumber)),
                onNavigate = onLeave,
                navigateLabel = stringResource(R.string.round_close),
                close = true,
            )
            LoadingScreen()
        }

        is RoundUiState.Failed -> PlainPage(modifier) { RoundFailed(s.reason, onRetry = viewModel::open, onBack = onLeave) }

        is RoundUiState.Finished -> PlainPage(modifier) {
            LoadingScreen()
            LaunchedEffect(s.attemptId) { onFinished(s.attemptId) }
        }

        is RoundUiState.Playing -> RoundContent(
            state = s,
            onGoTo = viewModel::goTo,
            onPrevious = viewModel::previous,
            onNext = viewModel::next,
            onSelectOption = viewModel::selectOption,
            onMoveStep = viewModel::moveOrderStep,
            onTapMatchItem = viewModel::tapMatchItem,
            onSubmit = viewModel::submit,
            onSubmitFailureShown = viewModel::submitFailureShown,
            onLeave = leave,
            modifier = modifier,
            lockScreenTimer = lockScreenTimer,
            onLockScreenTimer = viewModel::setLockScreenTimer,
            onLeaveWaiting = onLeave,
        )
    }
}

/** A page without a scene: it keeps clear of the bars of the phone. */
@Composable
internal fun PlainPage(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content,
    )
}

@Composable
private fun RoundFailed(reason: RoundUiState.Failed.Reason, onRetry: () -> Unit, onBack: () -> Unit) {
    when (reason) {
        RoundUiState.Failed.Reason.OFFLINE -> FailedScreen(offline = true, onRetry = onRetry)
        RoundUiState.Failed.Reason.ANOTHER_ROUND_RUNNING -> MessageScreen(
            title = stringResource(R.string.round_error_busy_title),
            message = stringResource(R.string.round_error_busy_body),
            actionLabel = stringResource(R.string.round_back),
            onAction = onBack,
        )
        RoundUiState.Failed.Reason.OTHER -> MessageScreen(
            title = stringResource(R.string.round_error_title),
            message = stringResource(R.string.round_error_body),
            actionLabel = stringResource(R.string.round_back),
            onAction = onBack,
        )
    }
}


@Composable
internal fun RoundContent(
    state: RoundUiState.Playing,
    onGoTo: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelectOption: (String) -> Unit,
    onMoveStep: (Int, Int) -> Unit,
    onTapMatchItem: (String) -> Unit,
    onSubmit: () -> Unit,
    onSubmitFailureShown: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null where the time is not shown outside the app. */
    lockScreenTimer: Boolean? = null,
    onLockScreenTimer: (Boolean) -> Unit = {},
    /** Leaves a round that is handed in and only waits for a network. */
    onLeaveWaiting: () -> Unit = onLeave,
    /** Set for the quiz of a special day: its picture takes the place of the sky. */
    event: EventArt? = null,
) {
    var confirmSubmit by rememberSaveable { mutableStateOf(false) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    // Leaving mid-round always asks first: the timer keeps running on the server.
    // A practice has nothing to lose, so it closes at once.
    val close = { if (state.timed) confirmLeave = true else onLeave() }
    BackHandler(enabled = !confirmLeave && state.wait == null, onBack = close)

    val submitFailedMessage = stringResource(R.string.round_submit_failed)
    LaunchedEffect(state.submitFailed) {
        if (state.submitFailed) {
            snackbar.showSnackbar(submitFailedMessage)
            onSubmitFailureShown()
        }
    }

    val questions = state.attempt.questions
    QuizPage(
        title = state.heading ?: when {
            state.timed -> stringResource(R.string.round_title, localDigits(state.attempt.roundNumber))
            else -> stringResource(R.string.practice_title)
        },
        closeLabel = stringResource(R.string.round_close),
        onClose = close,
        route = QuizRoute(questions.map { it.isAnsweredBy(state.answers[it.id]) }, state.index),
        clock = if (state.timed) {
            QuizClock(state.secondsLeft, state.attempt.timeLimitSeconds, RoundUiState.LAST_MINUTE_SECONDS)
        } else {
            null
        },
        snackbar = snackbar,
        modifier = modifier,
        level = state.attempt.levelNumber.coerceAtLeast(1),
        alarmNote = lastMinuteNote(state),
        event = event,
        onGoTo = onGoTo,
        footer = {
            DeshButton(
                text = stringResource(R.string.round_previous),
                onClick = onPrevious,
                modifier = Modifier.weight(PREVIOUS_WEIGHT),
                style = DeshButtonStyle.Neutral,
                enabled = state.index > 0 && !state.submitting,
            )
            if (state.isLastQuestion) {
                DeshButton(
                    text = stringResource(R.string.round_submit),
                    onClick = { confirmSubmit = true },
                    modifier = Modifier.weight(1f),
                    enabled = !state.submitting,
                )
            } else {
                DeshButton(
                    text = stringResource(R.string.round_next_question),
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                    style = DeshButtonStyle.Strong,
                    enabled = !state.submitting,
                )
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QuestionHint(state.question.type)
            QuestionText(state.question.prompt)
        }
        AnswerArea(
            question = state.question,
            selected = state.answers[state.question.id].orEmpty(),
            pendingMatchItem = state.pendingMatchItem,
            enabled = !state.locked,
            onSelectOption = onSelectOption,
            onMoveStep = onMoveStep,
            onTapMatchItem = onTapMatchItem,
        )
    }

    if (state.wait != null) {
        WaitingDialog(state.wait, busy = state.submitting, onRetry = onSubmit, onLeave = onLeaveWaiting)
    } else if (state.timeUp) {
        TimeUpDialog(busy = state.submitting, onSeeResult = onSubmit)
    } else if (confirmSubmit) {
        SubmitSheet(
            state = state,
            onSubmit = {
                confirmSubmit = false
                onSubmit()
            },
            onDismiss = { confirmSubmit = false },
        )
    } else if (confirmLeave) {
        LeaveSheet(lockScreenTimer, onLockScreenTimer, onStay = { confirmLeave = false }, onLeave = onLeave)
    }
}

/** What still has to be done when the last minute runs. */
@Composable
private fun lastMinuteNote(state: RoundUiState.Playing): String {
    val firstOpen = state.attempt.questions.indexOfFirst { !it.isAnsweredBy(state.answers[it.id]) }
    return when (state.unansweredCount) {
        0 -> stringResource(R.string.round_last_minute_all)
        1 -> stringResource(R.string.round_last_minute_one, localDigits(firstOpen + 1))
        else -> stringResource(R.string.round_last_minute, localDigits(state.unansweredCount))
    }
}

/** One line over a question that is not answered by picking an option, on how to answer it. */
@Composable
private fun QuestionHint(type: QuestionType) {
    val (icon, hint) = when (type) {
        QuestionType.MCQ, QuestionType.TRUE_FALSE -> return
        QuestionType.SCENARIO -> DeshIcons.Help to R.string.round_tag_scenario
        QuestionType.ORDER -> DeshIcons.DragIndicator to R.string.round_hint_drag
        QuestionType.MATCH -> DeshIcons.Link to R.string.round_hint_pair
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = DeshTheme.colors.textBrand, modifier = Modifier.size(20.dp))
        Text(stringResource(hint), style = DeshTheme.typography.labelMedium, color = DeshTheme.colors.textBrand)
    }
}

private const val PREVIOUS_WEIGHT = 0.47f

@Composable
private fun SubmitSheet(state: RoundUiState.Playing, onSubmit: () -> Unit, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    val questions = state.attempt.questions
    DeshBottomSheet(onDismiss) {
        Mascot(MascotPose.Think, 96.dp)
        Text(
            stringResource(R.string.round_submit_title),
            style = DeshTheme.typography.headline,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (state.unansweredCount == 0) {
                stringResource(R.string.round_submit_all_answered, localDigits(questions.size))
            } else {
                stringResource(
                    R.string.round_submit_some_left,
                    localDigits(state.answeredCount),
                    localDigits(state.unansweredCount),
                )
            },
            style = DeshTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            questions.forEachIndexed { index, question ->
                QuestionDot(
                    number = localDigits(index + 1),
                    state = if (question.isAnsweredBy(state.answers[question.id])) {
                        QuestionDotState.Answered
                    } else {
                        QuestionDotState.Empty
                    },
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 36.dp)
                        .aspectRatio(1f),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeshButton(
                text = stringResource(R.string.round_submit_back),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = DeshButtonStyle.Neutral,
            )
            DeshButton(
                text = stringResource(R.string.round_submit),
                onClick = onSubmit,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TimeUpDialog(busy: Boolean, onSeeResult: () -> Unit) {
    // Not dismissible: the only way on is the result.
    DeshDialog(onDismiss = {}, dismissible = false) {
        Mascot(MascotPose.Timer, 120.dp)
        DialogText(R.string.round_time_up_title, R.string.round_time_up_body)
        DeshButton(
            text = stringResource(R.string.round_see_result),
            onClick = onSeeResult,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
    }
}

/** The answers are handed in, but have not arrived. They are safe, so the player may also go. */
@Composable
internal fun WaitingDialog(wait: SubmitWait, busy: Boolean, onRetry: () -> Unit, onLeave: () -> Unit) {
    DeshDialog(onDismiss = {}, dismissible = false) {
        Mascot(MascotPose.Sleep, 120.dp)
        when (wait) {
            SubmitWait.NO_NETWORK -> DialogText(R.string.round_waiting_title, R.string.round_waiting_body)
            SubmitWait.SLOW -> DialogText(R.string.round_slow_title, R.string.round_slow_body)
        }
        DeshButton(
            text = stringResource(if (busy) R.string.round_waiting_busy else R.string.round_waiting_retry),
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        DeshButton(stringResource(R.string.round_leave_confirm), onLeave, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
    }
}

@Composable
private fun LeaveSheet(
    lockScreenTimer: Boolean?,
    onLockScreenTimer: (Boolean) -> Unit,
    onStay: () -> Unit,
    onLeave: () -> Unit,
) {
    val colors = DeshTheme.colors
    DeshBottomSheet(onStay, horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.round_leave_title),
                style = DeshTheme.typography.headline,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Mascot(MascotPose.Shocked, 84.dp)
        }
        Text(stringResource(R.string.round_leave_body), style = DeshTheme.typography.bodyLarge, color = colors.textSecondary)
        if (lockScreenTimer != null) {
            DeshListRow(
                iconRes = DeshIcons.Schedule,
                title = stringResource(R.string.round_clock),
                subtitle = stringResource(R.string.round_clock_body),
                modifier = Modifier.clip(Radius.xl).background(colors.surface),
                onClick = { onLockScreenTimer(!lockScreenTimer) },
            ) { DeshSwitch(lockScreenTimer, onCheckedChange = null) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DeshButton(stringResource(R.string.round_leave_stay), onStay, Modifier.fillMaxWidth())
            DeshButton(stringResource(R.string.round_leave_confirm), onLeave, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
}

@Composable
private fun DialogText(@StringRes title: Int, @StringRes body: Int) {
    Text(
        stringResource(title),
        style = DeshTheme.typography.headline,
        color = DeshTheme.colors.textPrimary,
        textAlign = TextAlign.Center,
    )
    Text(
        stringResource(body),
        style = DeshTheme.typography.bodyLarge,
        color = DeshTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}
