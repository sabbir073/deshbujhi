package com.smartlab.deshbujhi.feature.round

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.Spacing
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AnswerItem
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.QuestionType

/** The part of the round screen the player answers in; its shape follows the question type. */
@Composable
internal fun AnswerArea(
    question: Question,
    selected: List<String>,
    pendingMatchItem: String?,
    enabled: Boolean,
    onSelectOption: (String) -> Unit,
    onMoveStep: (Int, Int) -> Unit,
    onTapMatchItem: (String) -> Unit,
) {
    when (question.type) {
        QuestionType.MCQ, QuestionType.SCENARIO ->
            ChoiceList(question.items, selected.firstOrNull(), enabled, onSelectOption)

        QuestionType.TRUE_FALSE ->
            TrueFalseRow(question.items, selected.firstOrNull(), enabled, onSelectOption)

        QuestionType.ORDER -> OrderList(question.items, selected, enabled, onMoveStep)

        QuestionType.MATCH -> MatchColumns(question, selected, pendingMatchItem, enabled, onTapMatchItem)
    }
}

@Composable
private fun ChoiceList(items: List<AnswerItem>, selectedId: String?, enabled: Boolean, onSelect: (String) -> Unit) {
    val letters = stringResource(R.string.round_option_letters)
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item.id == selectedId
            AnswerTile(
                highlighted = isSelected,
                modifier = Modifier.selectable(
                    selected = isSelected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = { onSelect(item.id) },
                ),
            ) {
                Badge(letters.getOrNull(index)?.toString().orEmpty(), filled = isSelected)
                TileText(item.text, isSelected, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrueFalseRow(items: List<AnswerItem>, selectedId: String?, enabled: Boolean, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .selectableGroup()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        items.forEach { item ->
            val isSelected = item.id == selectedId
            AnswerTile(
                highlighted = isSelected,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 72.dp)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(item.id) },
                    ),
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    item.text,
                    style = DeshTheme.typography.titleMedium,
                    color = if (isSelected) DeshTheme.colors.textBrand else DeshTheme.colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun OrderList(items: List<AnswerItem>, selected: List<String>, enabled: Boolean, onMove: (Int, Int) -> Unit) {
    // Until the player moves a step, the steps stand in the order the server sent them.
    val byId = items.associateBy { it.id }
    val ordered = selected.takeIf { it.size == items.size }?.mapNotNull(byId::get) ?: items
    val colors = DeshTheme.colors

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ordered.forEachIndexed { index, item ->
            AnswerTile(highlighted = false, contentPadding = Spacing.sm) {
                Badge(localDigits(index + 1), filled = true)
                TileText(item.text, false, Modifier.weight(1f))
                IconButton(onClick = { onMove(index, index - 1) }, enabled = enabled && index > 0) {
                    Icon(
                        painterResource(DeshIcons.ArrowUp),
                        contentDescription = stringResource(R.string.round_move_up),
                        tint = if (index > 0) colors.textBrand else colors.borderStrong,
                    )
                }
                IconButton(onClick = { onMove(index, index + 1) }, enabled = enabled && index < ordered.lastIndex) {
                    Icon(
                        painterResource(DeshIcons.ArrowDown),
                        contentDescription = stringResource(R.string.round_move_down),
                        tint = if (index < ordered.lastIndex) colors.textBrand else colors.borderStrong,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchColumns(
    question: Question,
    selected: List<String>,
    pendingItem: String?,
    enabled: Boolean,
    onTap: (String) -> Unit,
) {
    // A pair gets the number of its place in the answer, shown on both of its halves.
    fun pairNumber(itemId: String): Int? = selected.indexOf(itemId).takeIf { it >= 0 }?.let { it / 2 + 1 }

    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        listOf(question.leftItems, question.rightItems).forEach { column ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                column.forEach { item ->
                    val number = pairNumber(item.id)
                    val waiting = item.id == pendingItem
                    AnswerTile(
                        highlighted = waiting || number != null,
                        contentPadding = Spacing.sm,
                        modifier = Modifier
                            .heightIn(min = 64.dp)
                            .semantics { this.selected = waiting || number != null }
                            .clickable(enabled = enabled, role = Role.Button) { onTap(item.id) },
                    ) {
                        if (number != null) Badge(localDigits(number), filled = true)
                        TileText(item.text, waiting, Modifier.weight(1f), small = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnswerTile(
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: Dp = Spacing.md,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(Spacing.md),
    content: @Composable RowScope.() -> Unit,
) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.lg)
            .background(if (highlighted) colors.primarySoft else colors.surface)
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) colors.primary else colors.border,
                shape = Radius.lg,
            )
            .then(modifier)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement,
        content = content,
    )
}

@Composable
private fun Badge(label: String, filled: Boolean) {
    val colors = DeshTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(if (filled) colors.primary else colors.surfaceMuted, Radius.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = DeshTheme.typography.labelMedium,
            color = if (filled) colors.textOnPrimary else colors.textSecondary,
        )
    }
}

@Composable
private fun TileText(text: String, emphasized: Boolean, modifier: Modifier = Modifier, small: Boolean = false) {
    val color: Color = if (emphasized) DeshTheme.colors.textBrand else DeshTheme.colors.textPrimary
    Text(
        text,
        style = if (small) DeshTheme.typography.labelMedium else DeshTheme.typography.titleSmall,
        color = color,
        modifier = modifier,
    )
}
