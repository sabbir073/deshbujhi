package com.smartlab.deshbujhi.feature.round

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.localDigits

/**
 * Practice of the player's mistakes: the round screen without a timer, then the
 * answers with their explanations. [levelNumber] 0 draws from every level.
 */
@Composable
fun PracticeRoute(levelNumber: Int, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = hiltViewModel<PracticeViewModel, PracticeViewModel.Factory>(
        creationCallback = { factory -> factory.create(levelNumber) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = state) {
            PracticeUiState.Loading -> {
                DeshTopBar(
                    title = stringResource(R.string.practice_title),
                    onNavigate = onClose,
                    navigateLabel = stringResource(R.string.review_close),
                    close = true,
                )
                LoadingScreen()
            }

            is PracticeUiState.Failed -> {
                DeshTopBar(
                    title = stringResource(R.string.practice_title),
                    onNavigate = onClose,
                    navigateLabel = stringResource(R.string.review_close),
                    close = true,
                )
                PracticeFailed(s.reason, onRetry = viewModel::start, onClose = onClose)
            }

            is PracticeUiState.Playing -> RoundContent(
                state = s.round,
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

            is PracticeUiState.Done -> ReviewPane(
                title = stringResource(R.string.practice_result_title),
                summary = ReviewSummary(
                    correct = s.result.correctCount,
                    total = s.result.total,
                    extraValue = localDigits(s.result.learned),
                    extraLabel = stringResource(R.string.practice_learned),
                ),
                questions = s.result.questions,
                onClose = onClose,
            )
        }
    }
}

@Composable
private fun PracticeFailed(reason: PracticeUiState.Failed.Reason, onRetry: () -> Unit, onClose: () -> Unit) {
    when (reason) {
        PracticeUiState.Failed.Reason.OFFLINE -> FailedScreen(offline = true, onRetry = onRetry)
        PracticeUiState.Failed.Reason.NOTHING_TO_PRACTISE -> MessageScreen(
            title = stringResource(R.string.mistakes_empty_title),
            message = stringResource(R.string.mistakes_empty_body),
            actionLabel = stringResource(R.string.round_back),
            onAction = onClose,
        )
        PracticeUiState.Failed.Reason.OTHER -> MessageScreen(
            title = stringResource(R.string.round_error_title),
            message = stringResource(R.string.round_error_body),
            actionLabel = stringResource(R.string.round_back),
            onAction = onClose,
        )
    }
}
