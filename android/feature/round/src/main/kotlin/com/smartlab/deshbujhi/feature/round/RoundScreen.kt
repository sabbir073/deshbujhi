package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.text.style.TextOverflow
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.QuestionDot
import com.smartlab.deshbujhi.core.designsystem.component.QuestionDotState
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.TimerPill
import com.smartlab.deshbujhi.core.designsystem.component.TimerState
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.isAnsweredBy

private const val SECONDS_PER_MINUTE = 60
private const val WARNING_SECONDS = 180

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

    Box(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = state) {
            RoundUiState.Loading -> Column {
                // A slow network must not leave the player on a spinner with no way out.
                DeshTopBar(
                    title = stringResource(R.string.round_loading_title, localDigits(roundNumber)),
                    onNavigate = onLeave,
                    navigateLabel = stringResource(R.string.round_close),
                    close = true,
                )
                LoadingScreen()
            }

            is RoundUiState.Failed -> RoundFailed(s.reason, onRetry = viewModel::open, onBack = onLeave)

            is RoundUiState.Finished -> {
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
                onLeave = onLeave,
            )
        }
    }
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
) {
    var confirmSubmit by rememberSaveable { mutableStateOf(false) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    // Leaving mid-round always asks first: the timer keeps running on the server.
    // A practice has nothing to lose, so it closes at once.
    val close = { if (state.timed) confirmLeave = true else onLeave() }
    BackHandler(enabled = !confirmLeave, onBack = close)

    val submitFailedMessage = stringResource(R.string.round_submit_failed)
    LaunchedEffect(state.submitFailed) {
        if (state.submitFailed) {
            snackbar.showSnackbar(submitFailedMessage)
            onSubmitFailureShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            RoundTopBar(state, onClose = close)
            QuestionNavigator(state, onGoTo)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.lastMinute && state.unansweredCount > 0) LastMinuteBanner(state)
                QuestionCard(state)
                AnswerArea(
                    question = state.question,
                    selected = state.answers[state.question.id].orEmpty(),
                    pendingMatchItem = state.pendingMatchItem,
                    enabled = !state.submitting && !state.timeUp,
                    onSelectOption = onSelectOption,
                    onMoveStep = onMoveStep,
                    onTapMatchItem = onTapMatchItem,
                )
            }

            HintRow(state.question.type)
            Row(
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DeshButton(
                    text = stringResource(R.string.round_previous),
                    onClick = onPrevious,
                    modifier = Modifier.weight(1f),
                    style = DeshButtonStyle.Neutral,
                    enabled = state.index > 0 && !state.submitting,
                )
                if (state.isLastQuestion) {
                    DeshButton(
                        text = stringResource(R.string.round_submit),
                        onClick = { confirmSubmit = true },
                        modifier = Modifier.weight(1f),
                        style = DeshButtonStyle.Success,
                        enabled = !state.submitting,
                    )
                } else {
                    DeshButton(
                        text = stringResource(R.string.round_next),
                        onClick = onNext,
                        modifier = Modifier.weight(1f),
                        enabled = !state.submitting,
                    )
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (state.timeUp) {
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
        LeaveDialog(onStay = { confirmLeave = false }, onLeave = onLeave)
    }
}

@Composable
private fun RoundTopBar(state: RoundUiState.Playing, onClose: () -> Unit) {
    val time = localDigits(
        "%02d:%02d".format(state.secondsLeft / SECONDS_PER_MINUTE, state.secondsLeft % SECONDS_PER_MINUTE),
    )
    val timeDescription = stringResource(R.string.round_time_left, time)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DeshIconButton(DeshIcons.Close, stringResource(R.string.round_close), onClose)
        Column(Modifier.weight(1f)) {
            Text(
                if (state.heading != null) {
                    state.heading
                } else if (state.timed) {
                    stringResource(
                        R.string.round_header,
                        localDigits(state.attempt.levelNumber),
                        localDigits(state.attempt.roundNumber),
                    )
                } else {
                    stringResource(R.string.practice_title)
                },
                style = DeshTheme.typography.labelMedium,
                color = DeshTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // One line each: a header that wraps pushes the last answer off a small screen.
            Text(
                stringResource(
                    R.string.round_question_count,
                    localDigits(state.index + 1),
                    localDigits(state.attempt.questions.size),
                ),
                style = DeshTheme.typography.titleMedium,
                color = DeshTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (state.timed) TimerPill(
            time = time,
            fractionLeft = state.secondsLeft.toFloat() / state.attempt.timeLimitSeconds.coerceAtLeast(1),
            state = when {
                state.secondsLeft <= RoundUiState.LAST_MINUTE_SECONDS -> TimerState.LastMinute
                state.secondsLeft <= WARNING_SECONDS -> TimerState.Warning
                else -> TimerState.Calm
            },
            modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = timeDescription },
        )
    }
}

@Composable
private fun QuestionNavigator(state: RoundUiState.Playing, onGoTo: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        state.attempt.questions.forEachIndexed { index, question ->
            val label = stringResource(R.string.round_go_to_question, localDigits(index + 1))
            QuestionDot(
                number = localDigits(index + 1),
                state = when {
                    index == state.index -> QuestionDotState.Current
                    question.isAnsweredBy(state.answers[question.id]) -> QuestionDotState.Answered
                    else -> QuestionDotState.Empty
                },
                // Equal shares of the row, so all ten fit on a narrow phone.
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 40.dp)
                    .aspectRatio(1f)
                    .clickable(role = Role.Button, onClickLabel = label) { onGoTo(index) },
            )
        }
    }
}

@Composable
private fun LastMinuteBanner(state: RoundUiState.Playing) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val questions = state.attempt.questions
    val firstOpen = questions.indexOfFirst { !it.isAnsweredBy(state.answers[it.id]) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.dangerSoft, shape)
            .border(1.5.dp, colors.danger, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painterResource(DeshIcons.TimerFilled),
            contentDescription = null,
            tint = colors.danger,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = if (state.unansweredCount == 1) {
                stringResource(R.string.round_last_minute_one, localDigits(firstOpen + 1))
            } else {
                stringResource(R.string.round_last_minute, localDigits(state.unansweredCount))
            },
            style = DeshTheme.typography.labelLarge,
            color = colors.dangerStrong,
        )
    }
}

@Composable
private fun QuestionCard(state: RoundUiState.Playing) {
    val (icon, label) = when (state.question.type) {
        QuestionType.MCQ -> DeshIcons.Quiz to R.string.round_hint_choice
        QuestionType.SCENARIO -> DeshIcons.Help to R.string.round_tag_scenario
        QuestionType.TRUE_FALSE -> DeshIcons.Help to R.string.round_hint_true_false
        QuestionType.ORDER -> DeshIcons.DragIndicator to R.string.round_hint_order
        QuestionType.MATCH -> DeshIcons.Link to R.string.round_hint_match
    }
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Tag(
                text = stringResource(label),
                container = DeshTheme.colors.primarySoft,
                contentColor = DeshTheme.colors.textBrand,
                iconRes = icon,
            )
            Text(
                state.question.prompt,
                style = DeshTheme.typography.titleLarge,
                color = DeshTheme.colors.textPrimary,
            )
        }
    }
}

/** One line above the buttons that says how this kind of question is answered. */
@Composable
private fun HintRow(type: QuestionType) {
    val hint = when (type) {
        QuestionType.MCQ, QuestionType.SCENARIO -> R.string.round_hint_changeable
        QuestionType.TRUE_FALSE -> R.string.round_hint_tap_other
        QuestionType.ORDER -> R.string.round_hint_drag
        QuestionType.MATCH -> R.string.round_hint_pair
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            painterResource(DeshIcons.Info),
            contentDescription = null,
            tint = DeshTheme.colors.textTertiary,
            modifier = Modifier.size(16.dp),
        )
        Text(stringResource(hint), style = DeshTheme.typography.bodySmall, color = DeshTheme.colors.textTertiary)
    }
}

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
                style = DeshButtonStyle.Success,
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

@Composable
private fun LeaveDialog(onStay: () -> Unit, onLeave: () -> Unit) {
    DeshDialog(onDismiss = onStay) {
        Mascot(MascotPose.Shocked, 110.dp)
        DialogText(R.string.round_leave_title, R.string.round_leave_body)
        DeshButton(stringResource(R.string.round_leave_stay), onStay, Modifier.fillMaxWidth())
        DeshButton(
            text = stringResource(R.string.round_leave_confirm),
            onClick = onLeave,
            modifier = Modifier.width(160.dp),
            style = DeshButtonStyle.Ghost,
            size = DeshButtonSize.Medium,
        )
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
