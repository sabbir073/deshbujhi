package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.smartlab.deshbujhi.core.designsystem.DeshMotion
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.LocalGameSounds
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.LocalCalmDay
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.StarRow
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.motionOn
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.LightGain
import com.smartlab.deshbujhi.core.model.RoundResult
import kotlinx.coroutines.launch

@Composable
fun ResultRoute(
    attemptId: String,
    onPlayRound: (level: Int, round: Int) -> Unit,
    onReview: () -> Unit,
    onBackToLevel: () -> Unit,
    onOpenLevel: (level: Int) -> Unit,
    onOpenMap: () -> Unit,
    onLightArrives: (added: Int, next: AfterLight) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<ResultViewModel, ResultViewModel.Factory>(
        key = attemptId,
        creationCallback = { factory -> factory.create(attemptId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableStateOf(ResultStep.Score) }

    // The first light of the day is watched on the map, on the way to wherever the player goes next.
    val arriving = (state as? ResultUiState.Ready)?.light?.takeIf { it.firstToday }?.added
    val backToLevel = { if (arriving != null) onLightArrives(arriving, AfterLight.Back) else onBackToLevel() }
    val openLevel = { level: Int -> if (arriving != null) onLightArrives(arriving, AfterLight.OpenLevel(level)) else onOpenLevel(level) }
    val playRound = { level: Int, round: Int ->
        if (arriving != null) onLightArrives(arriving, AfterLight.PlayRound(level, round)) else onPlayRound(level, round)
    }

    // The round is over, so back goes to the level and never into the round again.
    BackHandler { if (step == ResultStep.Share) step = ResultStep.Comment else backToLevel() }

    when (val s = state) {
        // The doyel stays away from a day of remembrance.
        is ResultUiState.Ready -> CompositionLocalProvider(LocalCalmDay provides s.calm) {
            val nextLevel = s.nextLevel
            val leave = { if (nextLevel != null) openLevel(nextLevel) else backToLevel() }
            val leaveLabel = stringResource(if (nextLevel != null) R.string.comment_next_level else R.string.result_back_to_level)
            val card = s.shareCard()
            when (step) {
                ResultStep.Score -> ResultContent(
                    s, playRound, onReview, backToLevel, onOpenMap, onCelebrate = { step = ResultStep.LevelUp }, modifier,
                )
                ResultStep.LevelUp -> LevelUpContent(
                    state = s,
                    continueLabel = if (card != null) stringResource(R.string.levelup_open_comment) else leaveLabel,
                    onContinue = { if (card != null) step = ResultStep.Comment else leave() },
                    modifier = modifier,
                )
                ResultStep.Comment -> if (card != null) {
                    CommentRevealContent(card, leaveLabel, onShare = { step = ResultStep.Share }, leave, backToLevel, modifier)
                }
                ResultStep.Share -> if (card != null) {
                    ShareContent(card, Shareable.Made(Shareable.Kind.LEVEL, s.result.levelNumber.toString()), onBack = { step = ResultStep.Comment }, modifier)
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

/** Where the player goes once the light of their round has arrived on the map. */
sealed interface AfterLight {
    data object Back : AfterLight

    data class OpenLevel(val level: Int) : AfterLight

    data class PlayRound(val level: Int, val round: Int) : AfterLight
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
        xp = player?.xpTotal,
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
    onOpenMap: () -> Unit,
    onCelebrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    val verdict = result.verdict()
    val nextRound = state.nextRound
    val score = localDigits("${result.correctCount}/${result.total}")

    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) {
        ShareSheet(
            Shareable.Made(Shareable.Kind.ROUND, result.attemptId),
            stringResource(R.string.result_share_text, localDigits(result.levelNumber), localDigits(result.roundNumber), score),
            onDismiss = { sharing = false },
        )
    }

    val dark = DeshTheme.colors.isDark
    val passed = verdict == Verdict.Passed

    // The result is told once: a turned phone or the way back from the answers finds it as it ended.
    var told by rememberSaveable(result.attemptId) { mutableStateOf(false) }
    val telling = remember(result.attemptId) { !told } && motionOn()
    val rise = remember { Animatable(if (telling && passed) 0f else 1f) }
    val count = remember { Animatable(if (telling && passed) 0f else 1f) }
    val tilt = remember { Animatable(0f) }
    val sounds = LocalGameSounds.current
    LaunchedEffect(result.attemptId) {
        if (told) return@LaunchedEffect
        told = true
        if (!state.calm) {
            if (passed) sounds?.right() else sounds?.wrong()
        }
        if (!telling) return@LaunchedEffect
        if (passed) {
            launch { rise.animateTo(1f, tween(RISE_MILLIS, easing = DeshMotion.Ease)) }
            launch { count.animateTo(1f, tween(COUNT_MILLIS, easing = LinearEasing)) }
        } else {
            tilt.animateTo(TILT, tween(TILT_MILLIS, delayMillis = TILT_WAIT_MILLIS, easing = DeshMotion.Ease))
            tilt.animateTo(0f, tween(TILT_MILLIS, easing = DeshMotion.Ease))
        }
    }
    // A pass is a new morning, whose light sky takes dark text. Anything else is still evening.
    val onSky = if (passed && !dark) Ink else Color.White

    ScenePage(
        sheetTop = 600.dp,
        modifier = modifier,
        maxShare = RESULT_SCENE_SHARE,
        darkHeader = onSky == Color.White,
        scene = {
            ScoreScene(
                palette = if (passed) ScenePalette.Dawn else ScenePalette.Dusk,
                pose = when (verdict) {
                    Verdict.Passed -> MascotPose.Cheer
                    Verdict.Close -> MascotPose.Think
                    Verdict.Failed -> MascotPose.Sad
                },
                level = result.levelNumber,
                poseModifier = Modifier.graphicsLayer {
                    rotationZ = tilt.value
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
                sunBelow = { (1f - rise.value) * SUNRISE },
            )
            if (telling && passed && !state.calm) ConfettiBurst(Modifier.fillMaxSize())
        },
        header = {
            ScoreHeader(
                title = stringResource(R.string.round_header, localDigits(result.levelNumber), localDigits(result.roundNumber)),
                closeLabel = stringResource(R.string.result_back_to_level),
                onClose = onBackToLevel,
                headline = stringResource(
                    when (verdict) {
                        Verdict.Passed -> R.string.result_passed_title
                        Verdict.Close -> R.string.result_close_title
                        Verdict.Failed -> R.string.result_failed_title
                    },
                ),
                score = score,
                shownScore = { localDigits("${countedScore(result.correctCount, count.value)}/${result.total}") },
                color = onSky,
                onShare = { sharing = true },
                stars = result.stars,
                starsPop = telling && passed,
            )
        },
        footer = {
            when {
                state.levelPassed ->
                    DeshButton(stringResource(R.string.result_continue), onCelebrate, Modifier.fillMaxWidth())
                !result.passed -> DeshButton(
                    text = stringResource(R.string.result_play_again),
                    onClick = { onPlayRound(result.levelNumber, result.roundNumber) },
                    modifier = Modifier.fillMaxWidth(),
                )
                nextRound != null -> DeshButton(
                    text = stringResource(R.string.result_play_round, localDigits(nextRound)),
                    onClick = { onPlayRound(result.levelNumber, nextRound) },
                    modifier = Modifier.fillMaxWidth(),
                )
                else -> DeshButton(stringResource(R.string.result_back_to_level), onBackToLevel, Modifier.fillMaxWidth())
            }
            DeshButton(stringResource(R.string.result_review), onReview, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        },
    ) {
        RewardRow(result, state.streak)
        Text(resultBody(state, verdict), style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textPrimary)
        Text(
            listOfNotNull(
                state.passMark?.let {
                    stringResource(
                        if (result.passed) R.string.result_needed_passed else R.string.result_needed_failed,
                        localDigits("$it/${result.total}"),
                    )
                },
                stringResource(R.string.result_time_taken, localDigits(clockTime(result.timeTakenSeconds))),
            ).joinToString(" · "),
            style = DeshTheme.typography.bodySmall,
            color = DeshTheme.colors.textSecondary,
        )
        state.light?.let { LightLine(it, onOpenMap) }
        if (state.shieldsUsed > 0) ShieldSavedNote(state.shieldsUsed)
        // A level pass shows its badges on the celebration that follows.
        if (!state.levelPassed) state.newBadges.forEach { NewBadgeRow(it) }
    }
}

/** The scene of a score: a sun as big as the score that stands on it, with the doyel in front. */
@Composable
internal fun BoxScope.ScoreScene(
    palette: ScenePalette,
    pose: MascotPose,
    level: Int? = null,
    poseModifier: Modifier = Modifier,
    sunBelow: () -> Float = { 0f },
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The scene runs on 40dp under the sheet, and the sun stands in the middle of what is seen.
        val seen = (maxHeight - 40.dp) / (maxWidth / SCENE_WIDTH)
        Box(Modifier.fillMaxSize()) {
            LandscapeScene(
                level = level,
                palette = scenePalette(palette),
                sunX = SCENE_WIDTH / 2,
                sunAbove = seen * (1 - SCORE_SUN),
                sunRadius = (seen * SCORE_SUN_SIZE).coerceAtMost(148f),
                // Low and to the side, so no roof stands in the score.
                landmarkX = 66f,
                landmarkScale = 0.55f,
                palmX = 398f,
                pose = pose,
                poseSize = 124.dp,
                poseModifier = poseModifier,
                sunBelow = sunBelow,
            )
        }
    }
}

/** The bar, the headline and the score over a [ScoreScene]. */
@Composable
internal fun BoxScope.ScoreHeader(
    title: String,
    closeLabel: String,
    onClose: () -> Unit,
    headline: String?,
    score: String,
    color: Color,
    stars: Int? = null,
    onShare: (() -> Unit)? = null,
    /** What stands on the sun while the score counts up. Screen readers get [score] at once. */
    shownScore: @Composable () -> String = { score },
    starsPop: Boolean = false,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        DeshTopBar(title, onClose, closeLabel, close = true, contentColor = color) {
            if (onShare != null) {
                DeshIconButton(DeshIcons.Share, stringResource(R.string.comment_share), onShare, container = Color.Transparent, tint = color)
            }
        }
        if (headline != null) {
            FittingText(
                headline,
                DeshTheme.typography.display,
                color,
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).semantics { heading() },
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
        if (stars != null) {
            val description = stringResource(R.string.result_stars, localDigits(stars))
            StarRow(
                stars,
                Modifier.semantics { contentDescription = description },
                starSize = 32.dp,
                earnedColor = color,
                emptyColor = color.copy(alpha = EMPTY_STAR_ALPHA),
                popping = starsPop,
            )
        }
    }
    // The score stands on the sun, whose middle is at the same share of the height.
    FittingText(
        shownScore(),
        DeshTheme.typography.score,
        Ink,
        Modifier.align(BiasAlignment(0f, 2 * SCORE_SUN - 1)).padding(top = 12.dp, start = 60.dp, end = 60.dp).clearAndSetSemantics {
            contentDescription = score
            heading()
        },
        maxLines = 1,
        textAlign = TextAlign.Center,
    )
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
            color = DeshTheme.colors.textSecondary,
        )
    }
}

/** The light a round or a challenge gave, and the way to the map. */
@Composable
internal fun LightLine(light: LightGain, onOpenMap: () -> Unit) {
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), onClick = onOpenMap) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(painterResource(DeshIcons.LocationOn), null, tint = DeshTheme.colors.goldStrong, modifier = Modifier.size(24.dp))
            Text(
                stringResource(if (light.districtId == null) R.string.result_light_waiting else R.string.result_light, localDigits(light.added)),
                style = DeshTheme.typography.labelMedium,
                color = DeshTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            RowChevron()
        }
    }
}

@Composable
private fun RewardRow(result: RoundResult, streak: Int?) {
    val colors = DeshTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        RewardTile(
            DeshIcons.BoltFilled,
            colors.textBrand,
            "+" + localDigits(result.xpAwarded),
            stringResource(R.string.result_xp),
            Modifier.weight(1f),
        )
        if (result.coinsAwarded > 0) {
            RewardTile(
                DeshIcons.PaidFilled,
                colors.goldStrong,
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

/** What a round brought: an icon, the number and what it counts. */
@Composable
internal fun RewardTile(@DrawableRes iconRes: Int, tint: Color, value: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        Column {
            Text(value, style = DeshTheme.typography.titleLarge, color = DeshTheme.colors.textPrimary, maxLines = 1)
            Text(
                label,
                style = DeshTheme.typography.bodySmall,
                color = DeshTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Seconds as minutes and seconds, for example 04:07. */
internal fun clockTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

// From seven in ten a failed round counts as a near miss.
private const val CLOSE_SCORE_TENTHS = 7
private const val RESULT_SCENE_SHARE = 0.68f
// Where the middle of the sun is and how big it is, as shares of the scene.
private const val SCORE_SUN = 0.55f
private const val SCORE_SUN_SIZE = 0.24f
private const val EMPTY_STAR_ALPHA = 0.25f
private const val SUNRISE = 90f
private const val RISE_MILLIS = 700
private const val COUNT_MILLIS = 500
private const val TILT = -9f
private const val TILT_MILLIS = 280
private const val TILT_WAIT_MILLIS = 400
