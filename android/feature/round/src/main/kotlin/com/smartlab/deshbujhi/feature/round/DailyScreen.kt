package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.StatTile
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.paleSkyText
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.DailyQuestion
import com.smartlab.deshbujhi.core.model.DailyResult
import com.smartlab.deshbujhi.core.model.isAnsweredBy
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** What the result of the daily challenge shows on top of itself. */
private enum class DailyPane { Result, Answers, Share }

/** The daily challenge: its intro, the five questions against the clock, and the result. */
@Composable
fun DailyRoute(
    onClose: () -> Unit,
    onOpenMap: () -> Unit,
    onLightArrives: (added: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DailyViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pane by rememberSaveable { mutableStateOf(DailyPane.Result) }

    // The first light of the day is watched on the map before the player goes on.
    val arriving = (state as? DailyUiState.Done)?.result?.light?.takeIf { it.firstToday }?.added
    val leave = { if (arriving != null) onLightArrives(arriving) else onClose() }
    BackHandler(enabled = arriving != null && pane == DailyPane.Result, onBack = leave)

    when (val s = state) {
        is DailyUiState.Intro -> DailyIntro(s, onStart = viewModel::start, onStartFailureShown = viewModel::startFailureShown, onClose, modifier)

        is DailyUiState.Playing -> DailyPlay(
            state = s,
            onSelectOption = viewModel::selectOption,
            onNext = viewModel::next,
            onSubmitFailureShown = viewModel::submitFailureShown,
            onLeave = onClose,
            modifier = modifier,
        )

        is DailyUiState.Done -> when (pane) {
            DailyPane.Result -> DailyResultContent(
                result = s.result,
                onSeeAnswers = { pane = DailyPane.Answers },
                onShare = { pane = DailyPane.Share },
                onOpenMap = onOpenMap,
                onClose = leave,
                modifier = modifier,
            )

            DailyPane.Answers -> PlainPage(modifier) {
                BackHandler { pane = DailyPane.Result }
                ReviewPane(
                    title = stringResource(R.string.daily_review_title),
                    summary = ReviewSummary(
                        correct = s.result.correctCount,
                        total = s.result.total,
                        extraValue = localGrouped(s.result.players.toLong()),
                        extraLabel = stringResource(R.string.daily_info_played),
                    ),
                    questions = s.result.questions.map { it.question },
                    onClose = { pane = DailyPane.Result },
                )
            }

            DailyPane.Share -> {
                BackHandler { pane = DailyPane.Result }
                ShareContent(s.shareCard(), Shareable.Made(Shareable.Kind.DAILY), onBack = { pane = DailyPane.Result }, modifier)
            }
        }

        else -> PlainPage(modifier) {
            DeshTopBar(
                title = stringResource(R.string.daily_title),
                onNavigate = onClose,
                navigateLabel = stringResource(R.string.daily_close),
                close = true,
            )
            when ((s as? DailyUiState.Failed)?.reason) {
                null -> LoadingScreen()
                DailyUiState.Failed.Reason.NOT_READY -> MessageScreen(
                    title = stringResource(R.string.daily_not_ready_title),
                    message = stringResource(R.string.daily_not_ready_body),
                    actionLabel = stringResource(R.string.round_retry),
                    onAction = viewModel::load,
                )
                else -> LoadFailed(s.reason == DailyUiState.Failed.Reason.OFFLINE, onRetry = viewModel::load)
            }
        }
    }
}

@Composable
private fun DailyUiState.Done.shareCard(): ShareCardContent {
    val score = localDigits(result.correctCount)
    val total = localDigits(result.total)
    val name = player?.displayName.orEmpty()
    return ShareCardContent(
        playerName = name,
        avatar = AvatarArt.of(player?.avatar, seed = player?.id.orEmpty()),
        levelNumber = 0,
        title = "$score/$total",
        comment = result.betterThanPercent?.takeIf { it > 0 }
            ?.let { stringResource(R.string.daily_better_than, localDigits(it)) }
            ?: stringResource(R.string.daily_share_score, score, total),
        headline = stringResource(R.string.daily_share_headline, name),
        shareText = stringResource(R.string.daily_share_text, score, total),
    )
}

// ---- Intro ----------------------------------------------------------------

@Composable
private fun DailyIntro(
    state: DailyUiState.Intro,
    onStart: () -> Unit,
    onStartFailureShown: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val daily = state.daily
    val snackbar = remember { SnackbarHostState() }
    val startFailed = stringResource(R.string.daily_start_failed)
    LaunchedEffect(state.startFailed) {
        if (state.startFailed) {
            snackbar.showSnackbar(startFailed)
            onStartFailureShown()
        }
    }

    Box(modifier) {
        ScenePage(
            sheetTop = 560.dp,
            darkHeader = DeshTheme.colors.isDark,
            maxShare = INTRO_SCENE_SHARE,
            // The challenge has a golden sky of its own, so it never looks like a level round.
            scene = { LandscapeScene(level = null, palette = scenePalette(DailySky), sunX = 206f, sunAbove = 190f, sunRadius = 148f, palmX = 372f) },
            header = {
                Column(Modifier.fillMaxSize()) {
                    DeshTopBar(
                        title = dayAndMonth(daily.date),
                        onNavigate = onClose,
                        navigateLabel = stringResource(R.string.daily_close),
                        close = true,
                        contentColor = paleSkyText,
                    )
                    Text(
                        stringResource(R.string.daily_title),
                        style = DeshTheme.typography.display,
                        color = paleSkyText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).semantics { heading() },
                    )
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Mascot(MascotPose.Timer, size = 236.dp, modifier = Modifier.padding(bottom = 18.dp))
                    }
                }
            },
            footer = {
                DeshButton(stringResource(R.string.daily_start), onStart, Modifier.fillMaxWidth(), enabled = !state.starting)
                Text(
                    stringResource(
                        R.string.daily_next_in,
                        localDigits((state.minutesToNext / MINUTES_PER_HOUR).toInt()),
                        localDigits((state.minutesToNext % MINUTES_PER_HOUR).toInt()),
                    ),
                    style = DeshTheme.typography.bodySmall,
                    color = DeshTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        ) {
            Text(
                stringResource(R.string.daily_intro_body, localDigits(daily.questionCount)),
                style = DeshTheme.typography.bodyLarge,
                color = DeshTheme.colors.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(localDigits(daily.questionCount), stringResource(R.string.daily_info_questions), Modifier.weight(1f))
                StatTile(
                    stringResource(R.string.daily_minutes, localDigits(daily.timeLimitSeconds / SECONDS_PER_MINUTE)),
                    stringResource(R.string.daily_info_time),
                    Modifier.weight(1f),
                )
                StatTile(localGrouped(daily.players.toLong()), stringResource(R.string.daily_info_played), Modifier.weight(1f))
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

/** "৪ ডিসেম্বর" in Bangla, "4 December" in English. */
@Composable
private fun dayAndMonth(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return localDigits(date.format(DateTimeFormatter.ofPattern("d MMMM", locale)))
}

// ---- Play -----------------------------------------------------------------

@Composable
private fun DailyPlay(
    state: DailyUiState.Playing,
    onSelectOption: (String) -> Unit,
    onNext: () -> Unit,
    onSubmitFailureShown: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    BackHandler(enabled = !confirmLeave) { confirmLeave = true }

    val submitFailed = stringResource(R.string.round_submit_failed)
    LaunchedEffect(state.submitFailed) {
        if (state.submitFailed) {
            snackbar.showSnackbar(submitFailed)
            onSubmitFailureShown()
        }
    }

    val questions = state.attempt.questions
    QuizPage(
        title = stringResource(R.string.daily_title),
        closeLabel = stringResource(R.string.daily_close),
        onClose = { confirmLeave = true },
        route = QuizRoute(questions.map { it.isAnsweredBy(state.answers[it.id]) }, state.index),
        clock = QuizClock(state.secondsLeft, state.attempt.timeLimitSeconds, LAST_SECONDS),
        snackbar = snackbar,
        modifier = modifier,
        footer = {
            DeshButton(
                text = stringResource(if (state.isLastQuestion) R.string.round_submit else R.string.round_next_question),
                onClick = onNext,
                modifier = Modifier.weight(1f),
                style = if (state.isLastQuestion) DeshButtonStyle.Primary else DeshButtonStyle.Strong,
                enabled = !state.submitting,
            )
        },
    ) {
        QuestionText(state.question.prompt)
        AnswerArea(
            question = state.question,
            selected = state.answers[state.question.id].orEmpty(),
            pendingMatchItem = null,
            enabled = !state.submitting,
            onSelectOption = onSelectOption,
            onMoveStep = { _, _ -> },
            onTapMatchItem = {},
        )
    }

    if (confirmLeave) {
        DeshDialog(onDismiss = { confirmLeave = false }) {
            Mascot(MascotPose.Shocked, 110.dp)
            Text(
                stringResource(R.string.daily_leave_title),
                style = DeshTheme.typography.headline,
                color = DeshTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.daily_leave_body),
                style = DeshTheme.typography.bodyLarge,
                color = DeshTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            DeshButton(stringResource(R.string.daily_leave_stay), { confirmLeave = false }, Modifier.fillMaxWidth())
            DeshButton(
                text = stringResource(R.string.daily_leave_confirm),
                onClick = onLeave,
                modifier = Modifier.width(160.dp),
                style = DeshButtonStyle.Ghost,
                size = DeshButtonSize.Medium,
            )
        }
    }
}

// ---- Result ---------------------------------------------------------------

@Composable
private fun DailyResultContent(
    result: DailyResult,
    onSeeAnswers: () -> Unit,
    onShare: () -> Unit,
    onOpenMap: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScenePage(
        sheetTop = 420.dp,
        modifier = modifier,
        darkHeader = DeshTheme.colors.isDark,
        scene = { ScoreScene(DailySky, MascotPose.Cheer) },
        header = {
            ScoreHeader(
                title = stringResource(R.string.daily_result_title),
                closeLabel = stringResource(R.string.daily_close),
                onClose = onClose,
                headline = null,
                score = localDigits("${result.correctCount}/${result.total}"),
                color = paleSkyText,
            )
        },
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeshButton(stringResource(R.string.daily_see_answers), onSeeAnswers, Modifier.weight(1f), style = DeshButtonStyle.Neutral)
                DeshButton(stringResource(R.string.daily_share), onShare, Modifier.weight(1f))
            }
        },
    ) {
        Text(
            when (val percent = result.betterThanPercent) {
                null -> stringResource(R.string.daily_first)
                0 -> stringResource(R.string.daily_tried)
                else -> stringResource(R.string.daily_better_than, localDigits(percent))
            },
            style = DeshTheme.typography.titleLarge,
            color = DeshTheme.colors.textPrimary,
        )
        Text(
            stringResource(R.string.daily_players, localGrouped(result.players.toLong())),
            style = DeshTheme.typography.bodyMedium,
            color = DeshTheme.colors.textSecondary,
        )
        result.light?.let { LightLine(it, onOpenMap) }
        Text(
            stringResource(R.string.daily_stats_title),
            style = DeshTheme.typography.titleMedium,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        result.questions.forEach { StatRow(it) }
    }
}

/** One question of the day: whether the player got it, and how many of all players did. */
@Composable
private fun StatRow(stat: DailyQuestion) {
    val colors = DeshTheme.colors
    val most = stat.rightPercent >= HALF
    val mark = stringResource(if (stat.question.correct) R.string.daily_your_right else R.string.daily_your_wrong)
    val share = stringResource(R.string.daily_right_percent, localDigits(stat.rightPercent))
    SurfaceCard(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "${stat.question.prompt}. $mark. $share" },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painterResource(if (stat.question.correct) DeshIcons.CheckCircleFilled else DeshIcons.CancelFilled),
                    contentDescription = null,
                    tint = if (stat.question.correct) colors.success else colors.danger,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    stat.question.prompt,
                    style = DeshTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    localDigits("${stat.rightPercent}%"),
                    style = DeshTheme.typography.titleSmall,
                    color = if (most) colors.textBrand else colors.coral,
                )
            }
            DeshProgressBar(
                fraction = stat.rightPercent / PERCENT,
                modifier = Modifier.fillMaxWidth(),
                height = 6.dp,
                color = if (most) colors.primary else colors.coral,
            )
        }
    }
}

/** The golden evening of the challenge. */
private val DailySky = ScenePalette.Dusk.copy(
    sky = listOf(Color(0xFFFFC21F), Color(0xFFFFD45C), Color(0xFFFFE08A), Color(0xFFFFF0CC), Color(0xFFFFF0CC)),
    farGround = Color(0xFFF2A20E),
    midGround = Color(0xFFD98300),
)

private const val INTRO_SCENE_SHARE = 0.6f
private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60
private const val LAST_SECONDS = 30L
private const val HALF = 50
private const val PERCENT = 100f
