package com.smartlab.deshbujhi.feature.round

import com.smartlab.deshbujhi.core.model.PairSide
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.moveStep
import com.smartlab.deshbujhi.core.model.pair
import com.smartlab.deshbujhi.core.model.pairedWith
import com.smartlab.deshbujhi.core.model.unpair

// What a tap changes on the answer sheet. A timed round and an untimed practice
// share these, so both mark and move answers the same way.

/** True once nothing may be changed any more. */
internal val RoundUiState.Playing.locked: Boolean get() = submitting || wait != null || timeUp

internal fun RoundUiState.Playing.movedTo(target: Int): RoundUiState.Playing {
    if (target !in attempt.questions.indices || target == index) return this
    return withOrderKept().copy(index = target, pendingMatchItem = null)
}

/** Picks an option of a single-choice question. Picking another one replaces it. */
internal fun RoundUiState.Playing.withOption(itemId: String): RoundUiState.Playing =
    if (locked) this else copy(answers = answers + (question.id to listOf(itemId)))

/** Moves a step of an ordering question up or down. */
internal fun RoundUiState.Playing.withStepMoved(from: Int, to: Int): RoundUiState.Playing {
    if (locked) return this
    val current = answers[question.id] ?: question.items.map { it.id }
    return copy(answers = answers + (question.id to moveStep(current, from, to)))
}

/**
 * A tap on a match item. A paired item is released; a free left item waits for
 * its partner; a free right item completes the pair with the waiting left item.
 */
internal fun RoundUiState.Playing.withMatchTap(itemId: String): RoundUiState.Playing {
    if (locked) return this
    val item = question.items.firstOrNull { it.id == itemId } ?: return this
    val selected = answers[question.id].orEmpty()
    val waiting = pendingMatchItem
    return when {
        pairedWith(selected, itemId) != null ->
            copy(answers = answers + (question.id to unpair(selected, itemId)), pendingMatchItem = null)
        item.side == PairSide.LEFT -> copy(pendingMatchItem = itemId.takeIf { it != waiting })
        waiting != null ->
            copy(answers = answers + (question.id to pair(selected, waiting, itemId)), pendingMatchItem = null)
        else -> this
    }
}

/**
 * An ordering question the player looked at and left as shown counts as answered
 * in that order. Without this, an order that is already right could never be given.
 */
internal fun RoundUiState.Playing.withOrderKept(): RoundUiState.Playing {
    val q = question
    if (q.type != QuestionType.ORDER || answers.containsKey(q.id)) return this
    return copy(answers = answers + (q.id to q.items.map { it.id }))
}
