package com.smartlab.deshbujhi.feature.round

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTile
import com.smartlab.deshbujhi.core.designsystem.component.AnswerTileState
import com.smartlab.deshbujhi.core.designsystem.component.pressEdge
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AnswerItem
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.QuestionType

private val TileGap = 14.dp
private val OrderShape = RoundedCornerShape(20.dp)
private val MatchShape = RoundedCornerShape(16.dp)
private val TrueFalseCorner = 24.dp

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
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item.id == selectedId
            AnswerTile(
                state = if (isSelected) AnswerTileState.Selected else AnswerTileState.Default,
                badge = letters.getOrNull(index)?.toString().orEmpty(),
                modifier = Modifier.selectable(
                    selected = isSelected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    interactionSource = null,
                    indication = null,
                    onClick = { onSelect(item.id) },
                ),
            ) {
                Text(
                    item.text,
                    style = DeshTheme.typography.titleSmall,
                    color = DeshTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TrueFalseRow(items: List<AnswerItem>, selectedId: String?, enabled: Boolean, onSelect: (String) -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .selectableGroup()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item.id == selectedId
            // The server sends "true" first, so the first card carries the tick.
            val isTrue = index == 0
            val edge = if (isSelected) 4.dp else 3.dp
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(bottom = edge)
                    .pressEdge(if (isSelected) colors.primaryStrong else colors.borderStrong, edge, TrueFalseCorner)
                    .clip(RoundedCornerShape(TrueFalseCorner))
                    .background(if (isSelected) colors.primary else colors.surface)
                    .then(
                        if (isSelected) {
                            Modifier
                        } else {
                            Modifier.border(1.5.dp, colors.border, RoundedCornerShape(TrueFalseCorner))
                        },
                    )
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(item.id) },
                    )
                    .padding(vertical = 24.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .background(if (isSelected) Color.White else colors.surfaceMuted, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(if (isTrue) DeshIcons.CheckCircleFilled else DeshIcons.CancelFilled),
                        contentDescription = null,
                        tint = if (isTrue) colors.success else colors.danger,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    item.text,
                    style = DeshTheme.typography.titleLarge,
                    color = if (isSelected) colors.textOnPrimary else colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Steps the player drags by the handle; screen readers get "move up" and "move down" instead. */
@Composable
private fun OrderList(items: List<AnswerItem>, selected: List<String>, enabled: Boolean, onMove: (Int, Int) -> Unit) {
    // Until the player moves a step, the steps stand in the order the server sent them.
    val byId = items.associateBy { it.id }
    val ordered = selected.takeIf { it.size == items.size }?.mapNotNull(byId::get) ?: items
    val colors = DeshTheme.colors
    val gapPx = with(LocalDensity.current) { 12.dp.toPx() }
    val moveUp = stringResource(R.string.round_move_up)
    val moveDown = stringResource(R.string.round_move_down)

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ordered.forEachIndexed { index, item ->
            key(item.id) {
                val dragging = draggingId == item.id
                val currentIndex by rememberUpdatedState(index)
                val lastIndex by rememberUpdatedState(ordered.lastIndex)
                var heightPx by remember { mutableIntStateOf(0) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                        .onSizeChanged { heightPx = it.height }
                        .softShadow(OrderShape, raised = dragging)
                        .background(colors.surface, OrderShape)
                        .border(
                            width = if (dragging) 2.dp else 1.5.dp,
                            color = if (dragging) colors.primary else colors.border,
                            shape = OrderShape,
                        )
                        .semantics(mergeDescendants = true) {
                            customActions = buildList {
                                if (enabled && index > 0) {
                                    add(CustomAccessibilityAction(moveUp) { onMove(index, index - 1); true })
                                }
                                if (enabled && index < ordered.lastIndex) {
                                    add(CustomAccessibilityAction(moveDown) { onMove(index, index + 1); true })
                                }
                            }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(colors.primarySoft, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(localDigits(index + 1), style = DeshTheme.typography.labelLarge, color = colors.textBrand)
                    }
                    Text(
                        item.text,
                        style = DeshTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painterResource(DeshIcons.DragIndicator),
                        contentDescription = null,
                        tint = if (dragging) colors.primary else colors.textTertiary,
                        modifier = Modifier
                            .size(40.dp)
                            .pointerInput(enabled) {
                                if (!enabled) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        draggingId = item.id
                                        dragOffset = 0f
                                    },
                                    onDragEnd = { draggingId = null },
                                    onDragCancel = { draggingId = null },
                                ) { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    // Swap with a neighbour once the row is dragged past half of a slot.
                                    val slot = heightPx + gapPx
                                    if (dragOffset > slot / 2 && currentIndex < lastIndex) {
                                        onMove(currentIndex, currentIndex + 1)
                                        dragOffset -= slot
                                    } else if (dragOffset < -slot / 2 && currentIndex > 0) {
                                        onMove(currentIndex, currentIndex - 1)
                                        dragOffset += slot
                                    }
                                }
                            }
                            .padding(8.dp),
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
    val colors = DeshTheme.colors
    // Each pair gets its own colour, so the two halves read as one at a glance.
    val pairColors = listOf(
        colors.infoSoft to colors.info,
        colors.goldSoft to colors.goldStrong,
        colors.successSoft to colors.success,
        colors.primarySoft to colors.primary,
        colors.coralSoft to colors.coral,
        colors.dangerSoft to colors.danger,
    )

    // A pair gets the number of its place in the answer, shown on both of its halves.
    fun pairNumber(itemId: String): Int? = selected.indexOf(itemId).takeIf { it >= 0 }?.let { it / 2 + 1 }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(question.leftItems, question.rightItems).forEach { column ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                column.forEach { item ->
                    val number = pairNumber(item.id)
                    val waiting = item.id == pendingItem
                    val pair = number?.let { pairColors[(it - 1) % pairColors.size] }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .then(if (waiting) Modifier.softShadow(MatchShape, raised = true) else Modifier)
                            .clip(MatchShape)
                            .background(pair?.first ?: colors.surface)
                            .border(
                                width = if (waiting || pair != null) 2.dp else 1.5.dp,
                                color = when {
                                    waiting -> colors.primary
                                    pair != null -> pair.second
                                    else -> colors.border
                                },
                                shape = MatchShape,
                            )
                            .semantics { this.selected = waiting || number != null }
                            .clickable(enabled = enabled, role = Role.Button) { onTap(item.id) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            item.text,
                            style = DeshTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (pair != null) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .background(pair.second, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    localDigits(number),
                                    style = DeshTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
