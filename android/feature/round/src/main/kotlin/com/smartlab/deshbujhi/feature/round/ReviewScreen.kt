package com.smartlab.deshbujhi.feature.round

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTile
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTileState
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onStatus
import com.smartlab.deshbujhi.core.model.PairSide
import com.smartlab.deshbujhi.core.model.QuestionSource
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.ReviewItem
import com.smartlab.deshbujhi.core.model.ReviewQuestion
import kotlinx.coroutines.launch

private enum class ReviewFilter { All, Wrong, Right }

/** The three numbers above the list. The third is the time of a round, or what a practice taught. */
internal data class ReviewSummary(
    val correct: Int,
    val total: Int,
    val extraValue: String,
    val extraLabel: String,
)

@Composable
fun ReviewRoute(
    attemptId: String,
    onClose: () -> Unit,
    /** Starts a practice of the mistakes of this level. */
    onPractice: (levelNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<ReviewViewModel, ReviewViewModel.Factory>(
        key = attemptId,
        creationCallback = { factory -> factory.create(attemptId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = state) {
            is ReviewUiState.Ready -> ReviewPane(
                title = stringResource(R.string.review_title),
                summary = ReviewSummary(
                    correct = s.result.correctCount,
                    total = s.result.total,
                    extraValue = localDigits(clockTime(s.result.timeTakenSeconds)),
                    extraLabel = stringResource(R.string.review_time),
                ),
                questions = s.questions,
                onClose = onClose,
                onPractice = { onPractice(s.result.levelNumber) },
            )
            else -> {
                DeshTopBar(
                    title = stringResource(R.string.review_title),
                    onNavigate = onClose,
                    navigateLabel = stringResource(R.string.review_close),
                    close = true,
                )
                if (s is ReviewUiState.Failed) LoadFailed(s.offline, onRetry = viewModel::load) else LoadingScreen()
            }
        }
    }
}

/**
 * Marked answers as a list, wrong ones first, and one question in detail. From the
 * detail the player can report the question. Used after a round and after a practice.
 */
@Composable
internal fun ColumnScope.ReviewPane(
    title: String,
    summary: ReviewSummary,
    questions: List<ReviewQuestion>,
    onClose: () -> Unit,
    /** Null where the mistakes cannot be practised from here. */
    onPractice: (() -> Unit)? = null,
) {
    var filter by rememberSaveable { mutableStateOf(ReviewFilter.All) }
    // The question that is open in detail, by its number in the round; null shows the list.
    var openNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var reporting by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val thanks = stringResource(R.string.report_thanks)

    val shown = questions.filter {
        when (filter) {
            ReviewFilter.All -> true
            ReviewFilter.Wrong -> !it.correct
            ReviewFilter.Right -> it.correct
        }
    }
    val openIndex = shown.indexOfFirst { it.number == openNumber }
    val open = shown.getOrNull(openIndex)

    BackHandler(enabled = open != null) { openNumber = null }

    DeshTopBar(
        title = if (open != null) {
            stringResource(R.string.round_question_count, localDigits(open.number), localDigits(questions.size))
        } else {
            title
        },
        onNavigate = { if (open != null) openNumber = null else onClose() },
        navigateLabel = stringResource(if (open != null) R.string.round_back else R.string.review_close),
        close = open == null,
        actions = {
            if (open != null) {
                DeshIconButton(DeshIcons.Flag, stringResource(R.string.report_title), onClick = { reporting = true })
            }
        },
    )
    Box(Modifier.weight(1f)) {
        if (open != null) {
            ReviewDetail(
                question = open,
                onPrevious = shown.getOrNull(openIndex - 1)?.let { previous -> { openNumber = previous.number } },
                onNext = shown.getOrNull(openIndex + 1)?.let { next -> { openNumber = next.number } },
            )
        } else {
            ReviewList(summary, questions, shown, filter, onFilter = { filter = it }, onOpen = { openNumber = it })
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (open == null && onPractice != null && summary.correct < summary.total) {
        DeshButton(
            stringResource(R.string.review_practise),
            onPractice,
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        )
    }

    if (reporting && open != null) {
        ReportSheet(
            questionId = open.id,
            onDismiss = { reporting = false },
            onSent = {
                reporting = false
                scope.launch { snackbar.showSnackbar(thanks) }
            },
        )
    }
}

@Composable
private fun ReviewList(
    summary: ReviewSummary,
    questions: List<ReviewQuestion>,
    shown: List<ReviewQuestion>,
    filter: ReviewFilter,
    onFilter: (ReviewFilter) -> Unit,
    onOpen: (Int) -> Unit,
) {
    val wrong = summary.total - summary.correct
    LazyColumn(
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") { Summary(summary, questions, onOpen) }
        item(key = "filters") {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeshChip(
                    stringResource(R.string.review_filter_all, localDigits(summary.total)),
                    filter == ReviewFilter.All,
                    onClick = { onFilter(ReviewFilter.All) },
                )
                DeshChip(
                    stringResource(R.string.review_filter_wrong, localDigits(wrong)),
                    filter == ReviewFilter.Wrong,
                    onClick = { onFilter(ReviewFilter.Wrong) },
                )
                DeshChip(
                    stringResource(R.string.review_filter_right, localDigits(summary.correct)),
                    filter == ReviewFilter.Right,
                    onClick = { onFilter(ReviewFilter.Right) },
                )
            }
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(R.string.review_filter_empty),
                    style = DeshTheme.typography.bodyLarge,
                    color = DeshTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                )
            }
        }
        items(shown, key = { it.number }) { question -> ReviewRow(question, onClick = { onOpen(question.number) }) }
    }
}

/** Every question of the round as a pill, green when it was right and red when it was not. */
@Composable
private fun Summary(summary: ReviewSummary, questions: List<ReviewQuestion>, onOpen: (Int) -> Unit) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), shape = Radius.xl, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            questions.sortedBy { it.number }.chunked(PILLS_IN_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { question -> NumberPill(question, Modifier.weight(1f)) { onOpen(question.number) } }
                    // A short last row keeps the width of the pills above it.
                    if (questions.size > PILLS_IN_ROW) repeat(PILLS_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text(
                stringResource(R.string.review_extra, summary.extraLabel, summary.extraValue),
                style = DeshTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun NumberPill(question: ReviewQuestion, modifier: Modifier, onOpen: () -> Unit) {
    val colors = DeshTheme.colors
    val number = localDigits(question.number)
    val said = stringResource(if (question.correct) R.string.review_pill_right else R.string.review_pill_wrong, number)
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(Radius.full)
            .background(if (question.correct) colors.success else colors.danger)
            .clickable(onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = said
                role = Role.Button
                onClick {
                    onOpen()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(number, style = DeshTheme.typography.labelMedium, color = colors.onStatus, maxLines = 1)
    }
}

private const val PILLS_IN_ROW = 10

@Composable
private fun ReviewRow(question: ReviewQuestion, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val right = question.correct
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(
                if (right) DeshIcons.Check else DeshIcons.Close,
                container = if (right) colors.successSoft else colors.dangerSoft,
                tint = if (right) colors.success else colors.danger,
                size = 40.dp,
                corner = 20.dp,
                iconSize = 22.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.review_numbered, localDigits(question.number), question.prompt),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    rowNote(question),
                    style = DeshTheme.typography.bodySmall,
                    color = if (right) colors.successStrong else colors.dangerStrong,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            RowChevron()
        }
    }
}

/** The line under a question in the list: the right answer, or what the player gave instead. */
@Composable
private fun rowNote(question: ReviewQuestion): String {
    if (question.selected.isEmpty()) return stringResource(R.string.review_not_answered)
    return when (question.type) {
        QuestionType.MCQ, QuestionType.SCENARIO, QuestionType.TRUE_FALSE -> {
            val picked = question.items.firstOrNull { it.id in question.selected }?.text.orEmpty()
            if (question.correct) picked else stringResource(R.string.review_your_answer_is, picked)
        }
        QuestionType.ORDER ->
            stringResource(if (question.correct) R.string.review_order_right else R.string.review_order_wrong)
        QuestionType.MATCH ->
            stringResource(if (question.correct) R.string.review_match_right else R.string.review_match_wrong)
    }
}

@Composable
private fun ReviewDetail(question: ReviewQuestion, onPrevious: (() -> Unit)?, onNext: (() -> Unit)?) {
    val colors = DeshTheme.colors
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(question.prompt, style = DeshTheme.typography.titleLarge, color = colors.textPrimary)
            if (question.selected.isEmpty()) {
                Text(
                    stringResource(R.string.review_not_answered),
                    style = DeshTheme.typography.labelMedium,
                    color = colors.dangerStrong,
                )
            }
            when (question.type) {
                QuestionType.MCQ, QuestionType.SCENARIO, QuestionType.TRUE_FALSE -> ChoiceKey(question)
                QuestionType.ORDER -> OrderKey(question)
                QuestionType.MATCH -> MatchKey(question)
            }
            if (question.explanation.isNotBlank()) WhyCard(question.explanation)
            question.source?.let { SourceCard(it) }
        }
        Row(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DeshButton(
                text = stringResource(R.string.round_previous),
                onClick = { onPrevious?.invoke() },
                modifier = Modifier.weight(1f),
                style = DeshButtonStyle.Neutral,
                enabled = onPrevious != null,
            )
            DeshButton(
                text = stringResource(R.string.round_next),
                onClick = { onNext?.invoke() },
                modifier = Modifier.weight(1f),
                enabled = onNext != null,
            )
        }
    }
}

@Composable
private fun WhyCard(explanation: String) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painterResource(DeshIcons.LightbulbFilled),
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(20.dp),
                )
                Text(stringResource(R.string.review_why), style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
            }
            Text(explanation, style = DeshTheme.typography.bodyMedium, color = colors.textSecondary)
        }
    }
}

/**
 * The official law or website the answer rests on, with its section. A tap opens it in the
 * browser when it is online, so the player can check the answer where it comes from.
 */
@Composable
private fun SourceCard(source: QuestionSource) {
    val colors = DeshTheme.colors
    val context = LocalContext.current
    SurfaceCard(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        onClick = if (source.url.isEmpty()) null else ({ context.openSource(source.url) }),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(DeshIcons.Gavel)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.review_source), style = DeshTheme.typography.caption, color = colors.textSecondary)
                Text(source.title, style = DeshTheme.typography.labelLarge, color = colors.textPrimary)
                if (source.ref.isNotBlank()) {
                    Text(source.ref, style = DeshTheme.typography.caption, color = colors.textSecondary)
                }
            }
            if (source.url.isNotEmpty()) {
                Icon(painterResource(DeshIcons.NorthEast), contentDescription = stringResource(R.string.review_source_open), tint = colors.textSecondary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

private fun Context.openSource(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // A phone without a browser has nowhere to open the source.
    }
}

/** The player's pick and the right option, as the design shows them: red, green or dashed green. */
@Composable
private fun ChoiceKey(question: ReviewQuestion) {
    val letters = stringResource(R.string.round_option_letters)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        question.items.forEachIndexed { index, item ->
            val picked = item.id in question.selected
            val state = when {
                item.isCorrect && picked -> AnswerTileState.Correct
                item.isCorrect -> AnswerTileState.MissedCorrect
                picked -> AnswerTileState.Wrong
                else -> return@forEachIndexed
            }
            AnswerTile(state = state, badge = letters.getOrNull(index)?.toString().orEmpty()) {
                KeyText(item.text)
            }
        }
    }
}

@Composable
private fun OrderKey(question: ReviewQuestion) {
    val byId = question.items.associateBy { it.id }
    val rightOrder = question.items.sortedBy { it.correctPosition ?: Int.MAX_VALUE }

    if (question.selected.isNotEmpty() && !question.correct) {
        KeyGroup(stringResource(R.string.review_your_answer)) {
            question.selected.mapNotNull(byId::get).forEachIndexed { index, item ->
                val inPlace = rightOrder.getOrNull(index)?.id == item.id
                AnswerTile(
                    state = if (inPlace) AnswerTileState.Correct else AnswerTileState.Wrong,
                    badge = localDigits(index + 1),
                ) { KeyText(item.text) }
            }
        }
    }
    KeyGroup(stringResource(R.string.review_right_order)) {
        rightOrder.forEachIndexed { index, item ->
            AnswerTile(
                state = if (question.correct) AnswerTileState.Correct else AnswerTileState.MissedCorrect,
                badge = localDigits(index + 1),
            ) { KeyText(item.text) }
        }
    }
}

@Composable
private fun MatchKey(question: ReviewQuestion) {
    val byId = question.items.associateBy { it.id }
    val rightByKey = question.items.filter { it.side == PairSide.RIGHT }.associateBy { it.pairKey }

    if (question.selected.isNotEmpty() && !question.correct) {
        KeyGroup(stringResource(R.string.review_your_answer)) {
            question.selected.chunked(2).forEach { ids ->
                val left = byId[ids.first()] ?: return@forEach
                val right = ids.getOrNull(1)?.let(byId::get) ?: return@forEach
                AnswerTile(
                    state = if (left.pairKey == right.pairKey) AnswerTileState.Correct else AnswerTileState.Wrong,
                ) { KeyText(pairLine(left, right)) }
            }
        }
    }
    KeyGroup(stringResource(R.string.review_right_pairs)) {
        question.items.filter { it.side == PairSide.LEFT }.forEach { left ->
            val right = rightByKey[left.pairKey] ?: return@forEach
            AnswerTile(
                state = if (question.correct) AnswerTileState.Correct else AnswerTileState.MissedCorrect,
            ) { KeyText(pairLine(left, right)) }
        }
    }
}

private fun pairLine(left: ReviewItem, right: ReviewItem) = left.text + "  =  " + right.text

@Composable
private fun KeyGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = DeshTheme.typography.labelMedium, color = DeshTheme.colors.textSecondary)
        content()
    }
}

@Composable
private fun RowScope.KeyText(text: String) {
    Text(
        text,
        style = DeshTheme.typography.titleSmall,
        color = DeshTheme.colors.textPrimary,
        modifier = Modifier.weight(1f),
    )
}
