package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.Spacing
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshCard
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.QuestionType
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

    Box(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = state) {
            RoundUiState.Loading -> LoadingScreen()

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
        RoundUiState.Failed.Reason.OFFLINE -> MessageScreen(
            title = stringResource(R.string.round_error_offline_title),
            message = stringResource(R.string.round_error_offline_body),
            actionLabel = stringResource(R.string.round_retry),
            onAction = onRetry,
        )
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
private fun RoundContent(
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
    BackHandler(enabled = !confirmLeave) { confirmLeave = true }

    val submitFailedMessage = stringResource(R.string.round_submit_failed)
    LaunchedEffect(state.submitFailed) {
        if (state.submitFailed) {
            snackbar.showSnackbar(submitFailedMessage)
            onSubmitFailureShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            RoundTopBar(state, onClose = { confirmLeave = true })
            QuestionNavigator(state, onGoTo)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (state.lastMinute && state.unansweredCount > 0) {
                    LastMinuteBanner(state.unansweredCount)
                }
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
                Text(
                    stringResource(R.string.round_hint_changeable),
                    style = DeshTheme.typography.caption,
                    color = DeshTheme.colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.xs, end = Spacing.lg, top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(
                painterResource(DeshIcons.Close),
                contentDescription = stringResource(R.string.round_close),
                tint = DeshTheme.colors.textPrimary,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    R.string.round_header,
                    localDigits(state.attempt.levelNumber),
                    localDigits(state.attempt.roundNumber),
                ),
                style = DeshTheme.typography.caption,
                color = DeshTheme.colors.textSecondary,
            )
            Text(
                stringResource(
                    R.string.round_question_count,
                    localDigits(state.index + 1),
                    localDigits(state.attempt.questions.size),
                ),
                style = DeshTheme.typography.titleMedium,
                color = DeshTheme.colors.textPrimary,
            )
        }
        TimerPill(state.secondsLeft, state.attempt.timeLimitSeconds, state.lastMinute)
    }
}

@Composable
private fun TimerPill(secondsLeft: Long, timeLimitSeconds: Int, urgent: Boolean) {
    val colors = DeshTheme.colors
    val accent = if (urgent || secondsLeft <= 0) colors.danger else colors.success
    val track = colors.surfaceMuted
    val fraction = (secondsLeft.toFloat() / timeLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val time = localDigits("%02d:%02d".format(secondsLeft / SECONDS_PER_MINUTE, secondsLeft % SECONDS_PER_MINUTE))
    val description = stringResource(R.string.round_time_left, time)

    Row(
        modifier = Modifier
            .background(if (urgent) colors.dangerSoft else colors.surface, Radius.full)
            .border(1.dp, if (urgent) colors.danger else colors.border, Radius.full)
            .padding(horizontal = Spacing.md, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Canvas(Modifier.size(18.dp)) {
            val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, FULL_CIRCLE, false, Offset(inset, inset), arcSize, style = stroke)
            drawArc(accent, START_AT_TOP, FULL_CIRCLE * fraction, false, Offset(inset, inset), arcSize, style = stroke)
        }
        Text(time, style = DeshTheme.typography.labelLarge, color = if (urgent) colors.dangerStrong else colors.textPrimary)
    }
}

@Composable
private fun QuestionNavigator(state: RoundUiState.Playing, onGoTo: (Int) -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.attempt.questions.forEachIndexed { index, question ->
            val answered = question.isAnsweredBy(state.answers[question.id])
            val current = index == state.index
            val label = stringResource(R.string.round_go_to_question, localDigits(index + 1))
            Box(
                // Equal shares of the row, so all ten fit on a narrow phone.
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 40.dp)
                    .aspectRatio(1f)
                    .clip(Radius.sm)
                    .background(if (answered) colors.primary else colors.surface)
                    .border(
                        width = if (current) 2.dp else 1.dp,
                        color = if (current) colors.primaryStrong else colors.border,
                        shape = Radius.sm,
                    )
                    .clickable(role = Role.Button, onClickLabel = label) { onGoTo(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    localDigits(index + 1),
                    style = DeshTheme.typography.labelSmall,
                    color = if (answered) colors.textOnPrimary else colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun LastMinuteBanner(unanswered: Int) {
    Text(
        stringResource(R.string.round_last_minute, localDigits(unanswered)),
        style = DeshTheme.typography.labelMedium,
        color = DeshTheme.colors.dangerStrong,
        modifier = Modifier
            .fillMaxWidth()
            .background(DeshTheme.colors.dangerSoft, Radius.md)
            .border(1.dp, DeshTheme.colors.danger, Radius.md)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun QuestionCard(state: RoundUiState.Playing) {
    val hint = when (state.question.type) {
        QuestionType.MCQ, QuestionType.SCENARIO -> R.string.round_hint_choice
        QuestionType.TRUE_FALSE -> R.string.round_hint_true_false
        QuestionType.ORDER -> R.string.round_hint_order
        QuestionType.MATCH -> R.string.round_hint_match
    }
    DeshCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                stringResource(hint),
                style = DeshTheme.typography.labelSmall,
                color = DeshTheme.colors.textBrand,
                modifier = Modifier
                    .background(DeshTheme.colors.primarySoft, Radius.full)
                    .padding(horizontal = Spacing.sm, vertical = 2.dp),
            )
            Text(
                state.question.prompt,
                style = DeshTheme.typography.titleMedium,
                color = DeshTheme.colors.textPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubmitSheet(state: RoundUiState.Playing, onSubmit: () -> Unit, onDismiss: () -> Unit) {
    val total = state.attempt.questions.size
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = DeshTheme.colors.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.xl)
                .padding(bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.round_submit_title),
                style = DeshTheme.typography.headline,
                color = DeshTheme.colors.textPrimary,
            )
            Text(
                text = if (state.unansweredCount == 0) {
                    stringResource(R.string.round_submit_all_answered, localDigits(total))
                } else {
                    stringResource(
                        R.string.round_submit_some_left,
                        localDigits(state.answeredCount),
                        localDigits(state.unansweredCount),
                    )
                },
                style = DeshTheme.typography.bodyMedium,
                color = DeshTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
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
}

@Composable
private fun TimeUpDialog(busy: Boolean, onSeeResult: () -> Unit) {
    AlertDialog(
        // Not dismissible: the only way on is the result.
        onDismissRequest = {},
        title = { Text(stringResource(R.string.round_time_up_title), style = DeshTheme.typography.headline) },
        text = { Text(stringResource(R.string.round_time_up_body), style = DeshTheme.typography.bodyMedium) },
        confirmButton = {
            DeshButton(
                text = stringResource(R.string.round_see_result),
                onClick = onSeeResult,
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            )
        },
    )
}

@Composable
private fun LeaveDialog(onStay: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.round_leave_title), style = DeshTheme.typography.titleLarge) },
        text = { Text(stringResource(R.string.round_leave_body), style = DeshTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onStay) { Text(stringResource(R.string.round_leave_stay)) }
        },
        dismissButton = {
            TextButton(onClick = onLeave) {
                Text(stringResource(R.string.round_leave_confirm), color = DeshTheme.colors.danger)
            }
        },
    )
}

private const val SECONDS_PER_MINUTE = 60
private const val FULL_CIRCLE = 360f
private const val START_AT_TOP = -90f
