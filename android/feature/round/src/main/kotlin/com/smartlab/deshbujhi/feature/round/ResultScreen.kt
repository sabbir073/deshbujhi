package com.smartlab.deshbujhi.feature.round

import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshOverlayIconButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.LocalGameSounds
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.StarRow
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.RoundResult

@Composable
fun ResultRoute(
    attemptId: String,
    onPlayRound: (level: Int, round: Int) -> Unit,
    onReview: () -> Unit,
    onBackToLevel: () -> Unit,
    onOpenLevel: (level: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<ResultViewModel, ResultViewModel.Factory>(
        key = attemptId,
        creationCallback = { factory -> factory.create(attemptId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableStateOf(ResultStep.Score) }

    // The round is over, so back goes to the level and never into the round again.
    BackHandler { if (step == ResultStep.Share) step = ResultStep.Comment else onBackToLevel() }

    when (val s = state) {
        is ResultUiState.Ready -> {
            val nextLevel = s.nextLevel
            val leave = { if (nextLevel != null) onOpenLevel(nextLevel) else onBackToLevel() }
            val leaveLabel = stringResource(if (nextLevel != null) R.string.comment_next_level else R.string.result_back_to_level)
            val card = s.shareCard()
            when (step) {
                ResultStep.Score -> ResultContent(
                    s, onPlayRound, onReview, onBackToLevel, onCelebrate = { step = ResultStep.LevelUp }, modifier,
                )
                ResultStep.LevelUp -> LevelUpContent(
                    state = s,
                    continueLabel = if (card != null) stringResource(R.string.levelup_open_comment) else leaveLabel,
                    onContinue = { if (card != null) step = ResultStep.Comment else leave() },
                    modifier = modifier,
                )
                ResultStep.Comment -> if (card != null) {
                    CommentRevealContent(card, leaveLabel, onShare = { step = ResultStep.Share }, leave, onBackToLevel, modifier)
                }
                ResultStep.Share -> if (card != null) {
                    ShareContent(card, onBack = { step = ResultStep.Comment }, modifier)
                }
            }
        }

        else -> Column(
            modifier
                .fillMaxSize()
                .background(DeshTheme.colors.canvas)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            DeshTopBar(
                title = stringResource(R.string.result_title),
                onNavigate = onBackToLevel,
                navigateLabel = stringResource(R.string.result_back_to_level),
                close = true,
            )
            if (s is ResultUiState.Failed) LoadFailed(s.offline, onRetry = viewModel::load) else LoadingScreen()
        }
    }
}

@Composable
internal fun LoadFailed(offline: Boolean, onRetry: () -> Unit) {
    FailedScreen(offline = offline, onRetry = onRetry)
}

/** The screens a finished round walks through. Only a level passed for the first time goes past the score. */
private enum class ResultStep { Score, LevelUp, Comment, Share }

/** The comment card of the level pass, or null when the round won none. */
private fun ResultUiState.Ready.shareCard(): ShareCardContent? {
    val comment = levelComment?.takeIf { levelPassed && it.isNotBlank() } ?: return null
    return ShareCardContent(
        playerName = player?.displayName.orEmpty(),
        avatar = AvatarArt.of(player?.avatar, seed = player?.id.orEmpty()),
        levelNumber = result.levelNumber,
        title = levelCommentTitle.orEmpty(),
        comment = comment,
    )
}

private enum class Verdict { Passed, Close, Failed }

private fun RoundResult.verdict() = when {
    passed -> Verdict.Passed
    correctCount * 10 >= total * CLOSE_SCORE_TENTHS -> Verdict.Close
    else -> Verdict.Failed
}

@Composable
private fun ResultContent(
    state: ResultUiState.Ready,
    onPlayRound: (Int, Int) -> Unit,
    onReview: () -> Unit,
    onBackToLevel: () -> Unit,
    onCelebrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    val verdict = result.verdict()
    val nextRound = state.nextRound

    // One sound for how the round went, when the score first shows.
    val sounds = LocalGameSounds.current
    LaunchedEffect(Unit) { if (verdict == Verdict.Passed) sounds?.right() else sounds?.wrong() }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(HeroBrush)
            .drawBehind {
                // The three soft circles that sit behind the result in the design.
                val tint = Color.White.copy(alpha = DECO_ALPHA)
                drawCircle(tint, 100.dp.toPx(), Offset(40.dp.toPx(), 180.dp.toPx()))
                drawCircle(tint, 90.dp.toPx(), Offset(size.width - 42.dp.toPx(), 130.dp.toPx()))
                drawCircle(tint, 70.dp.toPx(), Offset(size.width - 42.dp.toPx(), 590.dp.toPx()))
            }
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Fills the screen so the buttons rest at the bottom, and scrolls on a short screen.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The way back to the level, in the corner where every other screen has it.
            DeshOverlayIconButton(
                iconRes = DeshIcons.Close,
                description = stringResource(R.string.result_back_to_level),
                onClick = onBackToLevel,
                modifier = Modifier.align(Alignment.Start).offset(x = (-8).dp, y = (-6).dp),
            )
            Text(
                stringResource(
                    R.string.round_header,
                    localDigits(result.levelNumber),
                    localDigits(result.roundNumber),
                ),
                style = DeshTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .background(Color.White.copy(alpha = TAG_ALPHA), Radius.full)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Mascot(
                pose = when {
                    verdict == Verdict.Passed -> MascotPose.Cheer
                    verdict == Verdict.Close -> MascotPose.Think
                    else -> MascotPose.Sad
                },
                size = 170.dp,
            )
            Text(
                stringResource(
                    when (verdict) {
                        Verdict.Passed -> R.string.result_passed_title
                        Verdict.Close -> R.string.result_close_title
                        Verdict.Failed -> R.string.result_failed_title
                    },
                ),
                style = DeshTheme.typography.display,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                resultBody(state, verdict),
                style = DeshTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            ScoreCard(result, state.passMark)
            RewardRow(result, state.streak)
            if (state.shieldsUsed > 0) ShieldSavedNote(state.shieldsUsed)
            // A level pass shows its badges on the celebration that follows.
            if (!state.levelPassed) state.newBadges.forEach { NewBadgeRow(it) }

            Spacer(Modifier.weight(1f).heightIn(min = 8.dp))

            when {
                state.levelPassed -> DeshButton(
                    text = stringResource(R.string.result_continue),
                    onClick = onCelebrate,
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Gold,
                )
                !result.passed -> DeshButton(
                    text = stringResource(R.string.result_play_again),
                    onClick = { onPlayRound(result.levelNumber, result.roundNumber) },
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Gold,
                )
                nextRound != null -> DeshButton(
                    text = stringResource(R.string.result_next_round),
                    onClick = { onPlayRound(result.levelNumber, nextRound) },
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Gold,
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
        }
    }
}

@Composable
private fun resultBody(state: ResultUiState.Ready, verdict: Verdict): String {
    val result = state.result
    val missing = state.passMark?.let { it - result.correctCount }
    return when {
        state.levelPassed -> stringResource(R.string.result_level_passed_body, localDigits(result.levelNumber))
        verdict == Verdict.Passed && state.nextRound != null -> stringResource(
            R.string.result_passed_next_body,
            localDigits(result.roundNumber),
            localDigits(state.nextRound),
        )
        verdict == Verdict.Passed -> stringResource(R.string.result_passed_body, localDigits(result.roundNumber))
        verdict == Verdict.Close && missing != null && missing > 0 ->
            stringResource(R.string.result_close_body, localDigits(missing))
        else -> stringResource(R.string.result_failed_body)
    }
}

@Composable
private fun ScoreCard(result: RoundResult, passMark: Int?) {
    val colors = DeshTheme.colors
    val need = passMark?.let { localDigits("$it/${result.total}") }
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ScoreRing(result)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when {
                        result.passed && need != null -> stringResource(R.string.result_needed_passed, need)
                        result.passed -> stringResource(R.string.result_score_passed)
                        need != null -> stringResource(R.string.result_needed_failed, need)
                        else -> stringResource(R.string.result_score_failed)
                    },
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                StarRow(result.stars, starSize = 22.dp)
                Text(
                    stringResource(R.string.result_time_taken, localDigits(clockTime(result.timeTakenSeconds))),
                    style = DeshTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ScoreRing(result: RoundResult) {
    val colors = DeshTheme.colors
    val accent = if (result.passed) colors.success else colors.gold
    val track = colors.surfaceMuted
    val fraction = result.correctCount.toFloat() / result.total.coerceAtLeast(1)

    Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, FULL_TURN, false, Offset(inset, inset), arcSize, style = stroke)
            drawArc(accent, TOP_OF_RING, FULL_TURN * fraction, false, Offset(inset, inset), arcSize, style = stroke)
        }
        Text(
            stringResource(R.string.result_score, localDigits(result.correctCount), localDigits(result.total)),
            style = DeshTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
    }
}

/** Tells the player that shields covered the days they missed. */
@Composable
private fun ShieldSavedNote(shields: Int) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(DeshIcons.ShieldFilled), null, tint = DeshTheme.colors.info, modifier = Modifier.size(20.dp))
        Text(
            stringResource(R.string.result_shield_saved, localDigits(shields)),
            style = DeshTheme.typography.bodySmall,
            color = Color.White,
        )
    }
}

@Composable
private fun RewardRow(result: RoundResult, streak: Int?) {
    val colors = DeshTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RewardTile(
            DeshIcons.BoltFilled,
            colors.gold,
            "+" + localDigits(result.xpAwarded),
            stringResource(R.string.result_xp),
            Modifier.weight(1f),
        )
        if (result.coinsAwarded > 0) {
            RewardTile(
                DeshIcons.PaidFilled,
                colors.gold,
                "+" + localDigits(result.coinsAwarded),
                stringResource(R.string.result_coins),
                Modifier.weight(1f),
            )
        }
        if (streak != null) {
            RewardTile(
                DeshIcons.LocalFireDepartmentFilled,
                colors.coral,
                localDigits(streak),
                stringResource(R.string.result_streak),
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun RewardTile(@DrawableRes iconRes: Int, tint: Color, value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = REWARD_ALPHA), RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(value, style = DeshTheme.typography.titleMedium, color = Color.White)
        }
        Text(label, style = DeshTheme.typography.caption, color = Color.White)
    }
}

/** Seconds as minutes and seconds, for example 04:07. */
internal fun clockTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

// From seven in ten a failed round counts as a near miss.
private const val CLOSE_SCORE_TENTHS = 7
private const val FULL_TURN = 360f
private const val TOP_OF_RING = -90f
private const val DECO_ALPHA = 0.06f
private const val TAG_ALPHA = 0.14f
private const val REWARD_ALPHA = 0.12f
