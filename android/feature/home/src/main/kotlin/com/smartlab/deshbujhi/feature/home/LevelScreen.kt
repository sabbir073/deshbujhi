package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.RoundNode
import com.smartlab.deshbujhi.core.designsystem.component.RoundNodeState
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.component.TopicArt
import com.smartlab.deshbujhi.core.designsystem.component.dashedBorder
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Round
import com.smartlab.deshbujhi.core.model.RoundStatus

@Composable
fun LevelRoute(
    levelNumber: Int,
    onBack: () -> Unit,
    onPlayRound: (level: Int, round: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LevelViewModel = hiltViewModel<LevelViewModel, LevelViewModel.Factory>(
        key = "level-$levelNumber",
    ) { it.create(levelNumber) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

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

    Box(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(Modifier.fillMaxSize()) {
            DeshTopBar(
                title = stringResource(R.string.home_level_number, localDigits(levelNumber)),
                onNavigate = onBack,
                navigateLabel = stringResource(R.string.home_back),
            ) {
                if (ready != null) ResetChip(enabled = !ready.resetting, onClick = { confirmReset = true })
            }
            when (val s = state) {
                LevelUiState.Loading -> LoadingScreen()
                is LevelUiState.Failed -> MessageScreen(
                    title = stringResource(if (s.offline) R.string.home_offline_title else R.string.home_error_title),
                    message = stringResource(if (s.offline) R.string.home_offline_body else R.string.home_error_body),
                    actionLabel = stringResource(R.string.home_retry),
                    onAction = viewModel::load,
                )
                is LevelUiState.Ready -> LevelContent(
                    level = s.level,
                    // A passed round offers a choice first: that round again, or the whole level.
                    onRoundClick = { round ->
                        if (round.status == RoundStatus.PASSED) roundToReplay = round.number else roundToStart = round.number
                    },
                    onNextLevelClick = { showNextLevel = true },
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (ready != null) {
        roundToStart?.let { round ->
            StartRoundSheet(
                level = ready.level,
                round = round,
                onStart = {
                    roundToStart = null
                    onPlayRound(levelNumber, round)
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
                    onPlayRound(levelNumber, round)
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

@Composable
private fun ResetChip(enabled: Boolean, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .clip(Radius.full)
            .background(colors.surface)
            .border(1.5.dp, colors.border, Radius.full)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(DeshIcons.RestartAlt),
            contentDescription = null,
            tint = colors.textBrand,
            modifier = Modifier.size(18.dp),
        )
        Text(stringResource(R.string.home_reset), style = DeshTheme.typography.labelMedium, color = colors.textBrand)
    }
}

@Composable
private fun LevelContent(level: Level, onRoundClick: (Round) -> Unit, onNextLevelClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LevelHeader(level)
        if (level.passed && !level.commentBn.isNullOrBlank()) PassedNote(level.commentBn.orEmpty())
        RoundPath(level, onRoundClick)
        NextLevelTeaser(level, onNextLevelClick)
    }
}

@Composable
private fun LevelHeader(level: Level) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TopicArt(level.number, 76.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(level.titleBn, style = DeshTheme.typography.titleMedium, color = colors.textPrimary)
                if (level.subtitleBn.isNotBlank()) {
                    Text(level.subtitleBn, style = DeshTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeshProgressBar(
                        fraction = level.passedRounds.toFloat() / level.rounds.size.coerceAtLeast(1),
                        modifier = Modifier.weight(1f, fill = false).width(140.dp),
                    )
                    Text(
                        stringResource(
                            R.string.home_rounds_passed,
                            localDigits(level.passedRounds),
                            localDigits(level.rounds.size),
                        ),
                        style = DeshTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}

/** The comment the player won by passing the level. */
@Composable
private fun PassedNote(comment: String) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), color = colors.goldSoft) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(DeshIcons.TrophyFilled, colors.gold, colors.textOnPrimary)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.home_level_passed),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(comment, style = DeshTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}

private val NODE = 84.dp
private val STEP = 100.dp
private val SIDE_INSET = 20.dp
private val LAST_NODE_HEIGHT = 140.dp
private val MASCOT = 96.dp

private enum class Lane { Centre, Left, Right }

// Centre, left, centre, right and round again, as on the design's level screen.
private fun laneOf(index: Int): Lane = when (index % 4) {
    1 -> Lane.Left
    3 -> Lane.Right
    else -> Lane.Centre
}

/** The rounds of the level on a winding dotted trail. */
@Composable
private fun RoundPath(level: Level, onRoundClick: (Round) -> Unit) {
    val colors = DeshTheme.colors
    val rounds = level.rounds
    BoxWithConstraints(
        Modifier
            .widthIn(max = 364.dp)
            .fillMaxWidth()
            .height(STEP * (rounds.size - 1).coerceAtLeast(0) + LAST_NODE_HEIGHT),
    ) {
        val width = maxWidth
        fun nodeX(index: Int): Dp = when (laneOf(index)) {
            Lane.Centre -> (width - NODE) / 2
            Lane.Left -> SIDE_INSET
            Lane.Right -> width - NODE - SIDE_INSET
        }

        Canvas(Modifier.fillMaxSize()) {
            val dots = PathEffect.dashPathEffect(floatArrayOf(0f, 12.dp.toPx()))
            for (index in 0 until rounds.lastIndex) {
                drawLine(
                    color = colors.borderStrong,
                    start = Offset((nodeX(index) + NODE / 2).toPx(), (STEP * index + NODE / 2).toPx()),
                    end = Offset((nodeX(index + 1) + NODE / 2).toPx(), (STEP * (index + 1) + NODE / 2).toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = dots,
                )
            }
        }

        rounds.forEachIndexed { index, round ->
            val x = nodeX(index)
            val y = STEP * index
            val label = stringResource(R.string.home_round_number, localDigits(round.number))
            val locked = round.status == RoundStatus.LOCKED

            RoundNode(
                label = label,
                state = when (round.status) {
                    RoundStatus.PASSED -> RoundNodeState.Passed
                    RoundStatus.OPEN -> RoundNodeState.Open
                    RoundStatus.LOCKED -> RoundNodeState.Locked
                },
                stars = round.bestStars,
                hint = when (round.status) {
                    RoundStatus.OPEN -> stringResource(R.string.home_round_play)
                    RoundStatus.LOCKED -> stringResource(R.string.home_round_locked)
                    RoundStatus.PASSED -> null
                },
                modifier = Modifier
                    .offset(x = x, y = y)
                    .width(NODE)
                    .clickable(
                        enabled = !locked,
                        role = Role.Button,
                        onClickLabel = label,
                        interactionSource = null,
                        indication = null,
                    ) { onRoundClick(round) },
            )

            val open = round.status == RoundStatus.OPEN
            val lane = laneOf(index)

            // After a reset the round is open again, but the best score it earned before stays.
            if (round.bestScore > 0 && !locked) {
                val tag = localDigits("${round.bestScore}/${level.questionsPerRound}")
                val tagModifier = when {
                    lane != Lane.Centre -> Modifier.offset(x = x + 16.dp, y = y + LAST_NODE_HEIGHT + 2.dp)
                    open -> Modifier.offset(x = x - 60.dp, y = y + 30.dp)
                    else -> Modifier.offset(x = x + NODE + 8.dp, y = y + 30.dp)
                }
                ScoreTag(tag, tagModifier)
            }

            if (open) {
                val mascotX = if (lane == Lane.Right) x - MASCOT - 12.dp else width - MASCOT - 10.dp
                Mascot(MascotPose.Point, MASCOT, Modifier.offset(x = mascotX, y = (y - 50.dp).coerceAtLeast(0.dp)))
            }
        }
    }
}

@Composable
private fun ScoreTag(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = DeshTheme.typography.labelSmall,
        color = DeshTheme.colors.textPrimary,
        modifier = modifier
            .softShadow(Radius.full)
            .background(DeshTheme.colors.surface, Radius.full)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun NextLevelTeaser(level: Level, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceMuted)
            .dashedBorder(colors.borderStrong, 1.5.dp, 20.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(
            iconRes = if (level.passed) DeshIcons.CheckCircleFilled else DeshIcons.LockFilled,
            container = colors.surface,
            tint = if (level.passed) colors.success else colors.textTertiary,
            size = 40.dp,
            corner = 12.dp,
            iconSize = 22.dp,
        )
        Column {
            Text(
                stringResource(R.string.home_next_level),
                style = DeshTheme.typography.titleSmall,
                color = colors.textSecondary,
            )
            Text(
                text = if (level.passed) {
                    stringResource(R.string.home_next_level_open)
                } else {
                    stringResource(R.string.home_next_level_hint, localDigits(level.rounds.size))
                },
                style = DeshTheme.typography.bodySmall,
                color = colors.textTertiary,
            )
        }
    }
}
