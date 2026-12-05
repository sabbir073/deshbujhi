package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.smartlab.deshbujhi.core.designsystem.component.StatChip
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.Round
import com.smartlab.deshbujhi.core.model.RoundStatus

private const val SECONDS_PER_MINUTE = 60

@Composable
fun HomeRoute(
    onPlayRound: (level: Int, round: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Runs again when the player comes back from a round, so XP and rounds are fresh.
    LaunchedEffect(Unit) { viewModel.load() }

    Box(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = state) {
            HomeUiState.Loading -> LoadingScreen()

            HomeUiState.NoLevels -> MessageScreen(
                title = stringResource(R.string.home_no_levels_title),
                message = stringResource(R.string.home_no_levels_body),
                actionLabel = stringResource(R.string.home_retry),
                onAction = viewModel::load,
            )

            is HomeUiState.Failed -> MessageScreen(
                title = stringResource(if (s.offline) R.string.home_offline_title else R.string.home_error_title),
                message = stringResource(if (s.offline) R.string.home_offline_body else R.string.home_error_body),
                actionLabel = stringResource(R.string.home_retry),
                onAction = viewModel::load,
            )

            is HomeUiState.Ready -> HomeContent(
                state = s,
                onPlayRound = { round -> onPlayRound(s.level.number, round) },
                onResetLevel = viewModel::resetLevel,
                onResetFailureShown = viewModel::resetFailureShown,
                onGoogleToken = viewModel::signInWithGoogle,
                onGoogleUnavailable = viewModel::signInUnavailable,
                onSignInMessageShown = viewModel::signInMessageShown,
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Ready,
    onPlayRound: (Int) -> Unit,
    onResetLevel: () -> Unit,
    onResetFailureShown: () -> Unit,
    onGoogleToken: (String) -> Unit,
    onGoogleUnavailable: (noAccount: Boolean) -> Unit,
    onSignInMessageShown: () -> Unit,
) {
    var roundToStart by rememberSaveable { mutableStateOf<Int?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    val resetFailedMessage = stringResource(R.string.home_reset_failed)
    LaunchedEffect(state.resetFailed) {
        if (state.resetFailed) {
            snackbar.showSnackbar(resetFailedMessage)
            onResetFailureShown()
        }
    }

    val signInText = state.signInMessage?.let { message ->
        stringResource(
            when (message) {
                SignInMessage.SAVED -> R.string.home_sign_in_saved
                SignInMessage.SWITCHED -> R.string.home_sign_in_switched
                SignInMessage.NO_ACCOUNT -> R.string.home_sign_in_no_account
                SignInMessage.OFFLINE -> R.string.home_sign_in_offline
                SignInMessage.FAILED -> R.string.home_sign_in_failed
            },
        )
    }
    LaunchedEffect(signInText) {
        if (signInText != null) {
            snackbar.showSnackbar(signInText)
            onSignInMessageShown()
        }
    }

    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlayerHeader(state.player)
            if (state.canSignIn) {
                SaveProgressCard(
                    busy = state.signingIn,
                    onSignIn = {
                        val host = activity ?: return@SaveProgressCard
                        scope.launch {
                            when (val answer = askGoogleForIdToken(host, state.googleClientId)) {
                                is GoogleAnswer.Token -> onGoogleToken(answer.idToken)
                                GoogleAnswer.Cancelled -> Unit
                                GoogleAnswer.NoAccount -> onGoogleUnavailable(true)
                                GoogleAnswer.Failed -> onGoogleUnavailable(false)
                            }
                        }
                    },
                )
            }
            LevelCard(state.level, resetEnabled = !state.resetting, onReset = { confirmReset = true })

            if (state.allLevelsPassed) {
                NoticeCard(
                    title = stringResource(R.string.home_all_levels_passed_title),
                    body = stringResource(R.string.home_all_levels_passed_body),
                )
            } else if (state.level.passed) {
                NoticeCard(
                    title = stringResource(R.string.home_level_passed),
                    body = state.level.commentBn.orEmpty(),
                )
            }

            RoundPath(
                level = state.level,
                onRoundClick = { round -> roundToStart = round.number },
            )
            Spacer(Modifier.height(Spacing.lg))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    roundToStart?.let { round ->
        StartRoundSheet(
            level = state.level,
            round = round,
            onStart = {
                roundToStart = null
                onPlayRound(round)
            },
            onDismiss = { roundToStart = null },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = {
                Text(
                    stringResource(R.string.home_reset_title, localDigits(state.level.number)),
                    style = DeshTheme.typography.titleLarge,
                )
            },
            text = { Text(stringResource(R.string.home_reset_body), style = DeshTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onResetLevel()
                }) {
                    Text(stringResource(R.string.home_reset_confirm), color = DeshTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.home_cancel)) }
            },
        )
    }
}

@Composable
private fun PlayerHeader(player: Player) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Column {
            Text(
                stringResource(R.string.home_greeting),
                style = DeshTheme.typography.caption,
                color = DeshTheme.colors.textSecondary,
            )
            Text(player.displayName, style = DeshTheme.typography.titleLarge, color = DeshTheme.colors.textPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatChip(
                iconRes = DeshIcons.Flame,
                iconTint = DeshTheme.colors.coral,
                value = localDigits(player.streakCurrent),
                description = stringResource(R.string.home_streak),
            )
            StatChip(
                iconRes = DeshIcons.Coin,
                iconTint = DeshTheme.colors.goldStrong,
                value = localGrouped(player.coins.toLong()),
                description = stringResource(R.string.home_coins),
            )
            StatChip(
                iconRes = DeshIcons.Bolt,
                iconTint = DeshTheme.colors.primary,
                value = localGrouped(player.xpTotal),
                description = stringResource(R.string.home_xp),
            )
        }
    }
}

/** Shown to guests: their progress lives only on this phone until they sign in. */
@Composable
private fun SaveProgressCard(busy: Boolean, onSignIn: () -> Unit) {
    DeshCard(Modifier.fillMaxWidth(), color = DeshTheme.colors.primarySoft, borderColor = DeshTheme.colors.primarySoft) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    stringResource(R.string.home_sign_in_title),
                    style = DeshTheme.typography.titleSmall,
                    color = DeshTheme.colors.textPrimary,
                )
                Text(
                    stringResource(R.string.home_sign_in_body),
                    style = DeshTheme.typography.bodySmall,
                    color = DeshTheme.colors.textSecondary,
                )
            }
            DeshButton(
                text = stringResource(R.string.home_sign_in_google),
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Neutral,
                enabled = !busy,
            )
        }
    }
}

@Composable
private fun LevelCard(level: Level, resetEnabled: Boolean, onReset: () -> Unit) {
    DeshCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.home_level_number, localDigits(level.number)),
                        style = DeshTheme.typography.labelSmall,
                        color = DeshTheme.colors.textBrand,
                    )
                    Text(level.titleBn, style = DeshTheme.typography.titleMedium, color = DeshTheme.colors.textPrimary)
                }
                ResetChip(enabled = resetEnabled, onClick = onReset)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                LinearProgressIndicator(
                    progress = { level.passedRounds.toFloat() / level.rounds.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(Radius.full),
                    color = DeshTheme.colors.gold,
                    trackColor = DeshTheme.colors.surfaceMuted,
                    drawStopIndicator = {},
                )
                Text(
                    stringResource(
                        R.string.home_rounds_passed,
                        localDigits(level.passedRounds),
                        localDigits(level.rounds.size),
                    ),
                    style = DeshTheme.typography.caption,
                    color = DeshTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ResetChip(enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(Radius.full)
            .border(1.dp, DeshTheme.colors.border, Radius.full)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(
            painterResource(DeshIcons.Refresh),
            contentDescription = null,
            tint = DeshTheme.colors.textBrand,
            modifier = Modifier.size(16.dp),
        )
        Text(stringResource(R.string.home_reset), style = DeshTheme.typography.labelMedium, color = DeshTheme.colors.textBrand)
    }
}

@Composable
private fun NoticeCard(title: String, body: String) {
    DeshCard(
        modifier = Modifier.fillMaxWidth(),
        color = DeshTheme.colors.goldSoft,
        borderColor = DeshTheme.colors.gold,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(title, style = DeshTheme.typography.titleMedium, color = DeshTheme.colors.textPrimary)
            if (body.isNotBlank()) {
                Text(body, style = DeshTheme.typography.bodyMedium, color = DeshTheme.colors.textSecondary)
            }
        }
    }
}

/** The rounds of the level as a winding path, like the design's level screen. */
@Composable
private fun RoundPath(level: Level, onRoundClick: (Round) -> Unit) {
    Column(
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        level.rounds.forEachIndexed { index, round ->
            // Left, centre, right, centre and so on.
            val alignment = when (index % 4) {
                0 -> Alignment.CenterHorizontally
                1 -> Alignment.Start
                2 -> Alignment.CenterHorizontally
                else -> Alignment.End
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.xl), horizontalAlignment = alignment) {
                RoundNode(round, level.questionsPerRound, onClick = { onRoundClick(round) })
            }
        }
    }
}

@Composable
private fun RoundNode(round: Round, questionsPerRound: Int, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val locked = round.status == RoundStatus.LOCKED
    val (fill, edge, iconTint) = when (round.status) {
        RoundStatus.PASSED -> Triple(colors.gold, colors.goldStrong, Color.White)
        RoundStatus.OPEN -> Triple(colors.primary, colors.primaryStrong, Color.White)
        RoundStatus.LOCKED -> Triple(colors.surfaceMuted, colors.borderStrong, colors.textTertiary)
    }
    val icon = when (round.status) {
        RoundStatus.PASSED -> DeshIcons.Check
        RoundStatus.OPEN -> DeshIcons.Play
        RoundStatus.LOCKED -> DeshIcons.Lock
    }
    val label = stringResource(R.string.home_round_number, localDigits(round.number))

    Column(
        modifier = Modifier
            .clip(Radius.lg)
            .clickable(enabled = !locked, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(Modifier.size(76.dp), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.padding(top = 4.dp).size(72.dp).background(edge, Radius.full))
            Box(Modifier.size(72.dp).background(fill, Radius.full), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(32.dp))
            }
        }
        Text(label, style = DeshTheme.typography.labelMedium, color = colors.textPrimary)
        // After a reset the round is open again, but the stars it earned before stay.
        if (round.status != RoundStatus.PASSED && round.bestStars > 0) StarRow(round.bestStars)
        when (round.status) {
            RoundStatus.PASSED -> {
                StarRow(round.bestStars)
                Text(
                    stringResource(R.string.home_round_best, localDigits(round.bestScore), localDigits(questionsPerRound)),
                    style = DeshTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            RoundStatus.OPEN -> Text(
                stringResource(R.string.home_round_play),
                style = DeshTheme.typography.caption,
                color = colors.textBrand,
            )
            RoundStatus.LOCKED -> Text(
                stringResource(R.string.home_round_locked),
                style = DeshTheme.typography.caption,
                color = colors.textTertiary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartRoundSheet(level: Level, round: Int, onStart: () -> Unit, onDismiss: () -> Unit) {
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
                stringResource(R.string.home_start_title, localDigits(round)),
                style = DeshTheme.typography.headline,
                color = DeshTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                RuleRow(
                    stringResource(
                        R.string.home_start_rule_time,
                        localDigits(level.timeLimitSeconds / SECONDS_PER_MINUTE),
                    ),
                )
                RuleRow(
                    stringResource(
                        R.string.home_start_rule_pass,
                        localDigits(level.questionsPerRound),
                        localDigits(level.passMark),
                    ),
                )
                RuleRow(stringResource(R.string.home_start_rule_change))
            }
            DeshButton(stringResource(R.string.home_start_confirm), onStart, Modifier.fillMaxWidth())
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_start_later), style = DeshTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RuleRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).background(DeshTheme.colors.primarySoft, Radius.sm),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(DeshIcons.Check),
                contentDescription = null,
                tint = DeshTheme.colors.textBrand,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(Spacing.md))
        Text(text, style = DeshTheme.typography.bodyMedium, color = DeshTheme.colors.textPrimary)
    }
}
