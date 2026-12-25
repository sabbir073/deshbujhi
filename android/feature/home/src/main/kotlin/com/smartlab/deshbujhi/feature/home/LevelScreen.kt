package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.smartlab.deshbujhi.core.designsystem.CappedFontScale
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onBrandMuted
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.drawHeavens
import com.smartlab.deshbujhi.core.designsystem.scene.drawHill
import com.smartlab.deshbujhi.core.designsystem.scene.drawLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.drawPalm
import com.smartlab.deshbujhi.core.designsystem.scene.drawTrees
import com.smartlab.deshbujhi.core.designsystem.scene.drawWeather
import com.smartlab.deshbujhi.core.designsystem.scene.liveSkyLook
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.rememberSkyClock
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Round
import com.smartlab.deshbujhi.core.model.RoundStatus

@Composable
fun LevelRoute(
    levelNumber: Int,
    onBack: () -> Unit,
    onPlayRound: (level: Int, round: Int, minutes: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LevelViewModel = hiltViewModel<LevelViewModel, LevelViewModel.Factory>(
        key = "level-$levelNumber",
    ) { it.create(levelNumber) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.load() } }

    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var roundToStart by rememberSaveable { mutableStateOf<Int?>(null) }
    var roundToReplay by rememberSaveable { mutableStateOf<Int?>(null) }
    var showNextLevel by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val ready = state as? LevelUiState.Ready

    val resetFailedMessage = stringResource(R.string.home_reset_failed)
    LaunchedEffect(ready?.resetFailed) {
        if (ready?.resetFailed == true) {
            snackbar.showSnackbar(resetFailedMessage)
            viewModel.resetFailureShown()
        }
    }

    Box(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        when (val s = state) {
            // Every word here stands on the painted scene.
            is LevelUiState.Ready -> CappedFontScale {
                LevelScene(
                    level = s.level,
                    runningRound = s.runningRound,
                    resetting = s.resetting,
                    onBack = onBack,
                    onReset = { confirmReset = true },
                    // A round that still runs goes on at once. A passed one offers a choice first:
                    // that round again, or the whole level.
                    onRoundClick = { round ->
                        val minutesLeft = if (round.number == s.runningRound) viewModel.minutesLeft() else null
                        when {
                            minutesLeft != null -> onPlayRound(levelNumber, round.number, minutesLeft)
                            round.status == RoundStatus.PASSED -> roundToReplay = round.number
                            else -> roundToStart = round.number
                        }
                    },
                    onNextLevelClick = { showNextLevel = true },
                )
            }
            else -> Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                DeshTopBar(
                    title = stringResource(R.string.home_level_number, localDigits(levelNumber)),
                    onNavigate = onBack,
                    navigateLabel = stringResource(R.string.home_back),
                )
                if (s is LevelUiState.Failed) FailedScreen(offline = s.offline, onRetry = viewModel::load) else LoadingScreen()
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }

    if (ready != null) {
        roundToStart?.let { round ->
            StartRoundSheet(
                level = ready.level,
                round = round,
                onStart = {
                    roundToStart = null
                    onPlayRound(levelNumber, round, ready.level.timeLimitSeconds / 60)
                },
                onDismiss = { roundToStart = null },
            )
        }
        if (showNextLevel) NextLevelSheet(ready.level, onDismiss = { showNextLevel = false })
        roundToReplay?.let { round ->
            ReplayOrResetSheet(
                level = ready.level,
                round = round,
                onReplay = {
                    roundToReplay = null
                    onPlayRound(levelNumber, round, ready.level.timeLimitSeconds / 60)
                },
                onReset = {
                    roundToReplay = null
                    confirmReset = true
                },
                onDismiss = { roundToReplay = null },
            )
        }
        if (confirmReset) {
            ResetLevelDialog(
                level = ready.level,
                onConfirm = {
                    confirmReset = false
                    viewModel.reset()
                },
                onDismiss = { confirmReset = false },
            )
        }
    }
}

/** The level as a landscape: the road winds from round one, close by, to the landmark at sunset. */
@Composable
private fun LevelScene(
    level: Level,
    runningRound: Int?,
    resetting: Boolean,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onRoundClick: (Round) -> Unit,
    onNextLevelClick: () -> Unit,
) {
    LightStatusBarIcons()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = maxWidth / SCENE_WIDTH
        val height = maxHeight / unit
        val road = remember(level.rounds.size, height) { LevelRoad(level.rounds.size, height) }
        // The first round that is not passed yet; none when the level is done.
        val current = level.rounds.indexOfFirst { it.status != RoundStatus.PASSED }

        LevelLandscape(level.number, road, if (current < 0) level.rounds.lastIndex else current, passed = current < 0)

        val doyel = level.rounds.getOrNull(current) ?: level.rounds.lastOrNull()
        level.rounds.forEachIndexed { index, round ->
            RoundStop(
                level = level,
                round = round,
                point = road.stops[index],
                unit = unit,
                isCurrent = index == current,
                onClick = { onRoundClick(round) },
            )
        }
        doyel?.let { round ->
            val point = road.stops[level.rounds.indexOf(round)]
            val size = DOYEL * (0.55f + 0.45f * point.scale)
            val above = STOP_RADIUS * point.scale + 2f
            Mascot(
                if (current < 0) MascotPose.Cheer else MascotPose.Wave,
                unit * size,
                Modifier.offset(x = unit * (point.x - size / 2), y = unit * (point.y - size - above + 8f)),
            )
        }
        // The landmark is the way out of the level: it tells what opens the next one.
        val nextLabel = stringResource(R.string.home_next_level)
        Box(
            Modifier
                .offset(x = unit * (road.end.x - 90f), y = unit * (road.end.y - 90f))
                .size(unit * 180f, unit * 96f)
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onNextLevelClick)
                .semantics { contentDescription = nextLabel },
        )

        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)) {
            DeshTopBar(
                title = stringResource(R.string.home_level_number, localDigits(level.number)),
                onNavigate = onBack,
                navigateLabel = stringResource(R.string.home_back),
                contentColor = Color.White,
            ) {
                DeshIconButton(
                    iconRes = DeshIcons.RestartAlt,
                    description = stringResource(R.string.home_reset),
                    onClick = { if (!resetting) onReset() },
                    container = Color.Transparent,
                    tint = Color.White,
                )
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FittingText(
                    local(level.titleBn, level.titleEn),
                    DeshTheme.typography.display,
                    Color.White,
                    Modifier.semantics { heading() },
                    maxLines = 1,
                    minSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                // A passed level shows the comment it gave the player.
                val comment = level.commentBn.takeIf { level.passed && !it.isNullOrBlank() }
                Text(
                    comment ?: level.subtitleBn,
                    style = DeshTheme.typography.bodyLarge,
                    color = if (comment != null) DeshTheme.colors.gold else Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        val running = level.rounds.firstOrNull { it.number == runningRound }
        val next = running ?: level.rounds.getOrNull(current)
        DeshButton(
            text = when {
                running != null -> stringResource(R.string.home_continue_round, localDigits(running.number))
                next != null -> stringResource(R.string.home_round_start, localDigits(next.number))
                else -> stringResource(R.string.home_next_level)
            },
            onClick = { if (next != null) onRoundClick(next) else onNextLevelClick() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                // A dark edge, so the button stands apart from the golden road behind it.
                .background(Ink, Radius.full)
                .padding(4.dp),
            style = DeshButtonStyle.Gold,
        )
    }
}

@Composable
private fun LevelLandscape(level: Int, road: LevelRoad, current: Int, passed: Boolean) {
    val look = liveSkyLook()
    val clock = rememberSkyClock(look)
    val palette = look.palette
    val landmark = rememberLandmark(level)
    val gold = DeshTheme.colors.gold
    val done = remember(road, current, passed) { if (passed) road.pathFrom(-1) else road.pathTo(current) }
    val ahead = remember(road, current) { road.pathFrom(current) }
    SceneCanvas(Modifier.fillMaxSize()) {
        val foot = road.end.y
        fun ground(share: Float) = foot + (sceneHeight - foot) * share
        drawHeavens(look, clock.longValue, horizon = foot - 22f, center = Offset(212f, foot - 58f), radius = 72f)
        drawTrees(look, palette.farGround, foot - 22f)
        // Hill behind hill, darker the nearer it is.
        drawHill(look, lerp(palette.farGround, palette.midGround, 0.45f), foot + 26f)
        drawTrees(look, lerp(palette.farGround, palette.midGround, 0.75f), ground(0.17f), phase = 2)
        drawHill(look, palette.midGround, ground(0.26f))
        drawHill(look, lerp(palette.midGround, palette.nearGround, 0.5f), ground(0.44f))
        drawHill(look, palette.nearGround, ground(0.7f))
        drawLandmark(landmark, palette, road.end.x, foot, LANDMARK_SCALE)
        drawPalm(palette.nearGround, 372f, ground(0.44f), 1f, mirrored = true)
        drawPalm(palette.nearGround, 30f, ground(0.68f), 1.35f)
        drawWeather(look, clock.longValue, top = 0f, bottom = foot + 64f, rainBottom = sceneHeight)
        if (!passed) drawPath(ahead, RoadAhead)
        drawPath(done, gold)
    }
}

/** A round on the road with its name and score beside it. */
@Composable
private fun RoundStop(level: Level, round: Round, point: RoadPoint, unit: Dp, isCurrent: Boolean, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val passed = round.status == RoundStatus.PASSED
    val open = round.status == RoundStatus.OPEN
    val name = stringResource(R.string.home_round_number, localDigits(round.number))
    // After a reset the round is open again, but the best score it earned before stays.
    val score = if (round.bestScore > 0) {
        stringResource(
            R.string.home_round_result,
            localDigits("${round.bestScore}/${level.questionsPerRound}"),
            localDigits(round.bestStars),
        )
    } else {
        null
    }
    val radius = unit * (STOP_RADIUS * point.scale).coerceAtLeast(10f)
    val touch = maxOf(radius * 2, 48.dp)
    val description = listOfNotNull(
        name,
        score,
        stringResource(if (open) R.string.home_round_play else R.string.home_round_locked).takeIf { !passed },
    ).joinToString(", ")

    val ink = if (DeshTheme.colors.isDark) colors.canvas else Ink
    Box(
        modifier = Modifier
            .offset(x = unit * point.x - touch / 2, y = unit * point.y - touch / 2)
            .size(touch)
            .clickable(interactionSource = null, indication = null, enabled = passed || open, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (passed || open) onClick { onClick(); true } else disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        val ring = when {
            passed -> Color.White
            isCurrent -> colors.gold
            else -> RoadAhead
        }
        val inside = when {
            passed -> ink
            isCurrent -> Color.White
            else -> StopAhead
        }
        Box(Modifier.size(radius * 2).background(ring, Radius.full), contentAlignment = Alignment.Center) {
            Box(Modifier.size(radius * 1.44f).background(inside, Radius.full), contentAlignment = Alignment.Center) {
                val icon = if (passed) DeshIcons.Check else DeshIcons.PlayArrowFilled
                if (passed || isCurrent) {
                    Icon(painterResource(icon), null, tint = if (passed) colors.gold else Ink, modifier = Modifier.size(radius))
                }
            }
        }
    }

    // Names of rounds still ahead stand outside the road, the others inside the bend, where there is room.
    val onLeft = point.x < SCENE_WIDTH / 2
    val toRight = if (passed || isCurrent) onLeft else !onLeft
    val gap = radius + 10.dp
    Column(
        modifier = Modifier
            .offset(
                x = if (toRight) unit * point.x + gap else 0.dp,
                y = unit * point.y - LABEL_HEIGHT / 2,
            )
            .width(if (toRight) unit * (SCENE_WIDTH - point.x) - gap else unit * point.x - gap)
            .height(LABEL_HEIGHT)
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = if (toRight) Alignment.Start else Alignment.End,
    ) {
        Text(
            name,
            style = when {
                isCurrent -> DeshTheme.typography.titleLarge
                passed -> DeshTheme.typography.titleMedium
                else -> DeshTheme.typography.labelMedium
            },
            color = when {
                isCurrent -> colors.gold
                passed -> Color.White
                else -> colors.onBrandMuted
            },
            maxLines = 1,
        )
        if (score != null) Text(score, style = DeshTheme.typography.bodySmall, color = colors.onBrandMuted, maxLines = 1)
    }
}

/** The road and the stops the player has not reached yet. */
private val RoadAhead = Color(0xFFA698FF)
private val StopAhead = Color(0xFF3A1E93)

private const val STOP_RADIUS = 28f
private const val DOYEL = 96f
private const val LANDMARK_SCALE = 0.62f
private val LABEL_HEIGHT = 76.dp
