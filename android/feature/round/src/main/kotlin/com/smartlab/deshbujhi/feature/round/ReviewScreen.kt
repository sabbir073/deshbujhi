package com.smartlab.deshbujhi.feature.round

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.Spacing
import com.smartlab.deshbujhi.core.designsystem.component.DeshCard
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.PairSide
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.ReviewItem
import com.smartlab.deshbujhi.core.model.ReviewQuestion
import com.smartlab.deshbujhi.core.model.RoundResult

@Composable
fun ReviewRoute(attemptId: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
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
        Row(
            modifier = Modifier.padding(start = Spacing.xs, end = Spacing.lg, top = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(DeshIcons.ArrowBack),
                    contentDescription = stringResource(R.string.review_close),
                    tint = DeshTheme.colors.textPrimary,
                )
            }
            Text(
                stringResource(R.string.review_title),
                style = DeshTheme.typography.titleLarge,
                color = DeshTheme.colors.textPrimary,
            )
        }
        when (val s = state) {
            ReviewUiState.Loading -> LoadingScreen()
            is ReviewUiState.Failed -> LoadFailed(s.offline, onRetry = viewModel::load)
            is ReviewUiState.Ready -> ReviewList(s)
        }
    }
}

@Composable
private fun ReviewList(state: ReviewUiState.Ready) {
    LazyColumn(
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "summary") { Summary(state.result) }
        items(state.questions, key = { it.id }) { question -> QuestionReview(question) }
    }
}

@Composable
private fun Summary(result: RoundResult) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SummaryTile(localDigits(result.correctCount), stringResource(R.string.review_correct), Modifier.weight(1f))
        SummaryTile(localDigits(result.total - result.correctCount), stringResource(R.string.review_wrong), Modifier.weight(1f))
        SummaryTile(localDigits(clockTime(result.timeTakenSeconds)), stringResource(R.string.review_time), Modifier.weight(1f))
    }
}

@Composable
private fun SummaryTile(value: String, label: String, modifier: Modifier = Modifier) {
    DeshCard(modifier, contentPadding = PaddingValues(Spacing.md)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = DeshTheme.typography.titleLarge, color = DeshTheme.colors.textPrimary)
            Text(label, style = DeshTheme.typography.caption, color = DeshTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun QuestionReview(question: ReviewQuestion) {
    val colors = DeshTheme.colors
    DeshCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                stringResource(if (question.correct) R.string.review_correct else R.string.review_wrong),
                style = DeshTheme.typography.labelSmall,
                color = if (question.correct) colors.successStrong else colors.dangerStrong,
                modifier = Modifier
                    .background(if (question.correct) colors.successSoft else colors.dangerSoft, Radius.full)
                    .padding(horizontal = Spacing.sm, vertical = 2.dp),
            )
            Text(question.prompt, style = DeshTheme.typography.titleSmall, color = colors.textPrimary)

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

            if (question.explanation.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceMuted, Radius.md)
                        .padding(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(stringResource(R.string.review_why), style = DeshTheme.typography.labelSmall, color = colors.textBrand)
                    Text(question.explanation, style = DeshTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }
        }
    }
}

private enum class Mark { RIGHT, WRONG, NONE }

/** Every option, with the right one in green and a wrong pick in red. */
@Composable
private fun ChoiceKey(question: ReviewQuestion) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        question.items.forEach { item ->
            val mark = when {
                item.isCorrect -> Mark.RIGHT
                item.id in question.selected -> Mark.WRONG
                else -> Mark.NONE
            }
            KeyRow(item.text, mark)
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
                KeyRow(localDigits(index + 1) + ". " + item.text, if (inPlace) Mark.RIGHT else Mark.WRONG)
            }
        }
    }
    KeyGroup(stringResource(R.string.review_right_order)) {
        rightOrder.forEachIndexed { index, item ->
            KeyRow(localDigits(index + 1) + ". " + item.text, Mark.RIGHT)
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
                KeyRow(pairLine(left, right), if (left.pairKey == right.pairKey) Mark.RIGHT else Mark.WRONG)
            }
        }
    }
    KeyGroup(stringResource(R.string.review_right_pairs)) {
        question.items.filter { it.side == PairSide.LEFT }.forEach { left ->
            val right = rightByKey[left.pairKey] ?: return@forEach
            KeyRow(pairLine(left, right), Mark.RIGHT)
        }
    }
}

private fun pairLine(left: ReviewItem, right: ReviewItem) = left.text + "  =  " + right.text

@Composable
private fun KeyGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, style = DeshTheme.typography.labelSmall, color = DeshTheme.colors.textSecondary)
        content()
    }
}

@Composable
private fun KeyRow(text: String, mark: Mark) {
    val colors = DeshTheme.colors
    val background = when (mark) {
        Mark.RIGHT -> colors.successSoft
        Mark.WRONG -> colors.dangerSoft
        Mark.NONE -> colors.surfaceMuted
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, Radius.md)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(text, style = DeshTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        when (mark) {
            Mark.RIGHT -> Icon(painterResource(DeshIcons.Check), contentDescription = stringResource(R.string.review_correct), tint = colors.successStrong, modifier = Modifier.size(18.dp))
            Mark.WRONG -> Icon(painterResource(DeshIcons.Close), contentDescription = stringResource(R.string.review_wrong), tint = colors.dangerStrong, modifier = Modifier.size(18.dp))
            Mark.NONE -> Box(Modifier.size(18.dp))
        }
    }
}
