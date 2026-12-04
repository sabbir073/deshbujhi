package com.smartlab.deshbujhi.core.model

enum class QuestionType { MCQ, TRUE_FALSE, SCENARIO, ORDER, MATCH }

enum class PairSide { LEFT, RIGHT }

/** An option, an ordering step or one half of a match pair. */
data class AnswerItem(
    val id: String,
    val text: String,
    val side: PairSide?,
)

data class Question(
    val id: String,
    val type: QuestionType,
    val prompt: String,
    val items: List<AnswerItem>,
) {
    val leftItems: List<AnswerItem>
        get() = items.filter { it.side == PairSide.LEFT }

    val rightItems: List<AnswerItem>
        get() = items.filter { it.side == PairSide.RIGHT }
}
