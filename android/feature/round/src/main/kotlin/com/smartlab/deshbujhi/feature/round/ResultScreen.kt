package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.smartlab.deshbujhi.core.designsystem.component.StarRow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.RoundResult

@Composable
fun ResultRoute(
    attemptId: String,
    onPlayRound: (level: Int, round: Int) -> Unit,
    onReview: () -> Unit,
    onBackToLevel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<ResultViewModel, ResultViewModel.Factory>(
        key = attemptId,
        creationCallback = { factory -> factory.create(attemptId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The round is over, so back goes to the level and never into the round again.
    BackHandler(onBack = onBackToLevel)

    Box(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = state) {
            ResultUiState.Loading -> LoadingScreen()

            is ResultUiState.Failed -> LoadFailed(s.offline, onRetry = viewModel::load)

            is ResultUiState.Ready -> ResultContent(s, onPlayRound, onReview, onBackToLevel)
        }
    }
}

@Composable
internal fun LoadFailed(offline: Boolean, onRetry: () -> Unit) {
    MessageScreen(
        title = stringResource(if (offline) R.string.round_error_offline_title else R.string.result_error_title),
        message = stringResource(if (offline) R.string.round_error_offline_body else R.string.round_error_body),
        actionLabel = stringResource(R.string.round_retry),
        onAction = onRetry,
    )
}

@Composable
private fun ResultContent(
    state: ResultUiState.Ready,
    onPlayRound: (Int, Int) -> Unit,
    onReview: () -> Unit,
    onBackToLevel: () -> Unit,
) {
    val result = state.result
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        ResultHero(state)
        RewardRow(result, state.streak)
        if (state.levelPassed && !state.levelComment.isNullOrBlank()) {
            DeshCard(Modifier.fillMaxWidth(), color = DeshTheme.colors.goldSoft, borderColor = DeshTheme.colors.gold) {
                Text(
                    state.levelComment,
                    style = DeshTheme.typography.bodyLarge,
                    color = DeshTheme.colors.textPrimary,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            val nextRound = state.nextRound
            when {
                !result.passed -> DeshButton(
                    text = stringResource(R.string.result_play_again),
                    onClick = { onPlayRound(result.levelNumber, result.roundNumber) },
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Gold,
                    iconRes = DeshIcons.Refresh,
                )
                nextRound != null -> DeshButton(
                    text = stringResource(R.string.result_next_round),
                    onClick = { onPlayRound(result.levelNumber, nextRound) },
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Gold,
                    iconRes = DeshIcons.Play,
                )
                else -> DeshButton(
                    text = stringResource(R.string.result_back_to_level),
                    onClick = onBackToLevel,
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Gold,
                )
            }
            DeshButton(
                text = stringResource(R.string.result_review),
                onClick = onReview,
                modifier = Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Neutral,
            )
            if (!result.passed || nextRound != null) {
                TextButton(onClick = onBackToLevel, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(
                        stringResource(R.string.result_back_to_level),
                        style = DeshTheme.typography.labelMedium,
                        color = DeshTheme.colors.textBrand,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultHero(state: ResultUiState.Ready) {
    val result = state.result
    val colors = DeshTheme.colors
    val body = when {
        !result.passed -> stringResource(R.string.result_failed_body)
        state.levelPassed -> stringResource(R.string.result_level_passed_body, localDigits(result.levelNumber))
        state.nextRound != null -> stringResource(
            R.string.result_passed_next_body,
            localDigits(result.roundNumber),
            localDigits(state.nextRound),
        )
        else -> stringResource(R.string.result_passed_body, localDigits(result.roundNumber))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.hero, Radius.xl)
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            stringResource(
                when {
                    result.passed -> R.string.result_passed_title
                    result.correctCount * 10 >= result.total * CLOSE_SCORE_TENTHS -> R.string.result_close_title
                    else -> R.string.result_failed_title
                },
            ),
            style = DeshTheme.typography.headline,
            color = Color.White,
        )
        ScoreRing(result)
        if (result.passed) {
            StarRow(result.stars, starSize = 32.dp, emptyColor = Color.White.copy(alpha = EMPTY_STAR_ALPHA))
        }
        Text(body, style = DeshTheme.typography.bodyLarge, color = Color.White, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.result_time_taken, localDigits(clockTime(result.timeTakenSeconds))),
            style = DeshTheme.typography.caption,
            color = Color.White.copy(alpha = SECONDARY_ON_HERO_ALPHA),
        )
    }
}

@Composable
private fun ScoreRing(result: RoundResult) {
    val accent = if (result.passed) DeshTheme.colors.gold else DeshTheme.colors.coral
    val track = Color.White.copy(alpha = TRACK_ALPHA)
    val fraction = result.correctCount.toFloat() / result.total.coerceAtLeast(1)

    Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, FULL_TURN, false, Offset(inset, inset), arcSize, style = stroke)
            drawArc(accent, TOP_OF_RING, FULL_TURN * fraction, false, Offset(inset, inset), arcSize, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(R.string.result_score, localDigits(result.correctCount), localDigits(result.total)),
                style = DeshTheme.typography.numberLarge,
                color = Color.White,
            )
            Text(
                stringResource(if (result.passed) R.string.result_score_passed else R.string.result_score_failed),
                style = DeshTheme.typography.labelSmall,
                color = accent,
            )
        }
    }
}

@Composable
private fun RewardRow(result: RoundResult, streak: Int?) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        RewardTile(DeshIcons.Bolt, DeshTheme.colors.primary, "+" + localDigits(result.xpAwarded), stringResource(R.string.result_xp), Modifier.weight(1f))
        RewardTile(DeshIcons.Coin, DeshTheme.colors.goldStrong, "+" + localDigits(result.coinsAwarded), stringResource(R.string.result_coins), Modifier.weight(1f))
        if (streak != null) {
            RewardTile(DeshIcons.Flame, DeshTheme.colors.coral, localDigits(streak), stringResource(R.string.result_streak), Modifier.weight(1f))
        }
    }
}

@Composable
private fun RewardTile(iconRes: Int, tint: Color, value: String, label: String, modifier: Modifier = Modifier) {
    DeshCard(modifier, contentPadding = PaddingValues(Spacing.md)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(value, style = DeshTheme.typography.titleMedium, color = DeshTheme.colors.textPrimary)
            Text(label, style = DeshTheme.typography.caption, color = DeshTheme.colors.textSecondary)
        }
    }
}

/** Seconds as minutes and seconds, for example 04:07. */
internal fun clockTime(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

// From seven in ten a failed round counts as a near miss.
private const val CLOSE_SCORE_TENTHS = 7
private const val FULL_TURN = 360f
private const val TOP_OF_RING = -90f
private const val TRACK_ALPHA = 0.18f
private const val EMPTY_STAR_ALPHA = 0.25f
private const val SECONDARY_ON_HERO_ALPHA = 0.75f
