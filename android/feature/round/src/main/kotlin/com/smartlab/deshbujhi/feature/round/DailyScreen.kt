package com.smartlab.deshbujhi.feature.round

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.TimerPill
import com.smartlab.deshbujhi.core.designsystem.component.TimerState
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.DailyQuestion
import com.smartlab.deshbujhi.core.model.DailyResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What the result of the daily challenge shows on top of itself. */
private enum class DailyPane { Result, Answers, Share }

/** The daily challenge: its intro, the five questions against the clock, and the result. */
@Composable
fun DailyRoute(onClose: () -> Unit, modifier: Modifier = Modifier, viewModel: DailyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pane by rememberSaveable { mutableStateOf(DailyPane.Result) }

    when (val s = state) {
        is DailyUiState.Intro -> DailyIntro(s, onStart = viewModel::start, onStartFailureShown = viewModel::startFailureShown, onClose, modifier)

        is DailyUiState.Playing -> Screen(modifier) {
            DailyPlay(
                state = s,
                onSelectOption = viewModel::selectOption,
                onNext = viewModel::next,
                onSubmitFailureShown = viewModel::submitFailureShown,
                onLeave = onClose,
            )
        }

        is DailyUiState.Done -> when (pane) {
            DailyPane.Result -> Screen(modifier) {
                DailyResultContent(
                    result = s.result,
                    onSeeAnswers = { pane = DailyPane.Answers },
                    onShare = { pane = DailyPane.Share },
                    onClose = onClose,
                )
            }

            DailyPane.Answers -> Screen(modifier) {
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
                ShareContent(s.shareCard(), onBack = { pane = DailyPane.Result }, modifier)
            }
        }

        else -> Screen(modifier) {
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
private fun Screen(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        content = content,
    )
}

@Composable
private fun DailyUiState.Done.shareCard(): ShareCardContent {
    val context = LocalContext.current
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
        shareText = stringResource(R.string.daily_share_text, score, total, context.appLink()),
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

    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(angledBrush(size, INTRO_GRADIENT_DEGREES))
                // The two soft circles of the design, placed on its 412 wide frame.
                val unit = size.width / DESIGN_WIDTH
                val tint = Color.White.copy(alpha = CIRCLE_ALPHA)
                drawCircle(tint, 100f * unit, Offset(360f * unit, 160f * unit))
                drawCircle(tint, 90f * unit, Offset(20f * unit, 510f * unit))
            },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Start)
                        .size(44.dp)
                        .clip(Radius.full)
                        .background(Color.White.copy(alpha = CLOSE_ALPHA))
                        .clickable(role = Role.Button, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(DeshIcons.Close),
                        contentDescription = stringResource(R.string.daily_close),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Mascot(MascotPose.Point, size = 190.dp)
                Tag(
                    text = dayAndMonth(daily.date),
                    container = Color.White.copy(alpha = CHIP_ALPHA),
                    contentColor = Color.White,
                    iconRes = DeshIcons.CalendarMonth,
                    padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                )
                Text(
                    stringResource(R.string.daily_title),
                    style = DeshTheme.typography.display,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.daily_intro_body, localDigits(daily.questionCount)),
                    style = DeshTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp),
                )
                SurfaceCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    Row {
                        InfoColumn(DeshIcons.Quiz, localDigits(daily.questionCount), stringResource(R.string.daily_info_questions))
                        InfoColumn(
                            DeshIcons.TimerFilled,
                            stringResource(R.string.daily_minutes, localDigits(daily.timeLimitSeconds / SECONDS_PER_MINUTE)),
                            stringResource(R.string.daily_info_time),
                        )
                        InfoColumn(DeshIcons.Group, localGrouped(daily.players.toLong()), stringResource(R.string.daily_info_played))
                    }
                }
                Spacer(Modifier.weight(1f).heightIn(min = 8.dp))
                DeshButton(stringResource(R.string.daily_start), onStart, Modifier.fillMaxWidth(), enabled = !state.starting)
                Text(
                    stringResource(
                        R.string.daily_next_in,
                        localDigits((state.minutesToNext / MINUTES_PER_HOUR).toInt()),
                        localDigits((state.minutesToNext % MINUTES_PER_HOUR).toInt()),
                    ),
                    style = DeshTheme.typography.caption,
                    color = Color.White.copy(alpha = NOTE_ALPHA),
                    textAlign = TextAlign.Center,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing))
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.InfoColumn(@DrawableRes iconRes: Int, value: String, label: String) {
    Column(
        modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(iconRes), null, tint = DeshTheme.colors.goldStrong, modifier = Modifier.size(18.dp))
            Text(value, style = DeshTheme.typography.titleMedium, color = DeshTheme.colors.textPrimary)
        }
        Text(label, style = DeshTheme.typography.caption, color = DeshTheme.colors.textSecondary)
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
private fun androidx.compose.foundation.layout.ColumnScope.DailyPlay(
    state: DailyUiState.Playing,
    onSelectOption: (String) -> Unit,
    onNext: () -> Unit,
    onSubmitFailureShown: () -> Unit,
    onLeave: () -> Unit,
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

    Box(Modifier.weight(1f)) {
        Column(Modifier.fillMaxSize()) {
            DailyPlayBar(state, onClose = { confirmLeave = true })
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DailyQuestionCard(state.question.prompt)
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
            DeshButton(
                text = stringResource(if (state.isLastQuestion) R.string.round_submit else R.string.daily_next),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 16.dp),
                enabled = !state.submitting,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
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

@Composable
private fun DailyPlayBar(state: DailyUiState.Playing, onClose: () -> Unit) {
    val total = state.attempt.questions.size
    val time = localDigits(
        "%02d:%02d".format(state.secondsLeft / SECONDS_PER_MINUTE, state.secondsLeft % SECONDS_PER_MINUTE),
    )
    val timeDescription = stringResource(R.string.round_time_left, time)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DeshIconButton(DeshIcons.Close, stringResource(R.string.daily_close), onClose)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.daily_header, localDigits(state.index + 1), localDigits(total)),
                style = DeshTheme.typography.labelMedium,
                color = DeshTheme.colors.textSecondary,
            )
            DeshProgressBar((state.index + 1f) / total, Modifier.width(170.dp))
        }
        TimerPill(
            time = time,
            fractionLeft = state.secondsLeft.toFloat() / state.attempt.timeLimitSeconds.coerceAtLeast(1),
            state = when {
                state.secondsLeft <= LAST_SECONDS -> TimerState.LastMinute
                state.secondsLeft <= WARNING_SECONDS_DAILY -> TimerState.Warning
                else -> TimerState.Calm
            },
            modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = timeDescription },
        )
    }
}

/** The question in the gold frame that sets the challenge apart from a level round. */
@Composable
private fun DailyQuestionCard(prompt: String) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(shape)
            .clip(shape)
            .background(colors.surface)
            .border(2.dp, colors.gold, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Tag(
            text = stringResource(R.string.daily_tag),
            container = colors.goldSoft,
            contentColor = colors.goldStrong,
            iconRes = DeshIcons.BoltFilled,
        )
        Text(prompt, style = DeshTheme.typography.titleLarge, color = colors.textPrimary)
    }
}

// ---- Result ---------------------------------------------------------------

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.DailyResultContent(
    result: DailyResult,
    onSeeAnswers: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    DeshTopBar(
        title = stringResource(R.string.daily_result_title),
        onNavigate = onClose,
        navigateLabel = stringResource(R.string.daily_close),
        close = true,
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScoreHero(result)
        Text(
            stringResource(R.string.daily_stats_title),
            style = DeshTheme.typography.titleSmall,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        result.questions.forEach { StatRow(it) }
    }
    Row(
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DeshButton(stringResource(R.string.daily_see_answers), onSeeAnswers, Modifier.weight(1f), style = DeshButtonStyle.Neutral)
        DeshButton(stringResource(R.string.daily_share), onShare, Modifier.weight(1f))
    }
}

@Composable
private fun ScoreHero(result: DailyResult) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .drawBehind { drawRect(angledBrush(size, RESULT_GRADIENT_DEGREES)) }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(
                localDigits("${result.correctCount}/${result.total}"),
                style = DeshTheme.typography.display,
                color = Color.White,
            )
            Text(
                result.betterThanPercent
                    ?.let { stringResource(R.string.daily_better_than, localDigits(it)) }
                    ?: stringResource(R.string.daily_first),
                style = DeshTheme.typography.labelLarge,
                color = Color.White,
            )
            Text(
                stringResource(R.string.daily_players, localGrouped(result.players.toLong())),
                style = DeshTheme.typography.bodySmall,
                color = Color.White.copy(alpha = NOTE_ALPHA),
            )
        }
        Mascot(MascotPose.Cheer, size = 100.dp)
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

/** The orange of the challenge as a CSS gradient of [degrees], which is how the design gives it. */
private fun angledBrush(size: Size, degrees: Double): Brush {
    val angle = Math.toRadians(degrees)
    val across = sin(angle).toFloat()
    val down = -cos(angle).toFloat()
    val half = (abs(size.width * across) + abs(size.height * down)) / 2
    val centre = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(
        GRADIENT_START to DailyLight,
        GRADIENT_END to DailyDeep,
        start = Offset(centre.x - across * half, centre.y - down * half),
        end = Offset(centre.x + across * half, centre.y + down * half),
    )
}

// The challenge keeps its own orange in both themes, so it never looks like a level round.
private val DailyLight = Color(0xFFFFB547)
private val DailyDeep = Color(0xFFF06A1F)

private const val INTRO_GRADIENT_DEGREES = 114.24
private const val RESULT_GRADIENT_DEGREES = 159.5
private const val GRADIENT_START = 0.143f
private const val GRADIENT_END = 0.857f
private const val DESIGN_WIDTH = 412f
private const val CIRCLE_ALPHA = 0.1f
private const val CLOSE_ALPHA = 0.18f
private const val CHIP_ALPHA = 0.2f
private const val NOTE_ALPHA = 0.85f
private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60
private const val LAST_SECONDS = 30L
private const val WARNING_SECONDS_DAILY = 60L
private const val HALF = 50
private const val PERCENT = 100f
