package com.smartlab.deshbujhi.core.model

/**
 * The player's answers, question id to chosen item ids: one id for a single
 * choice, the ids in the chosen order for an ordering question, and
 * left, right, left, right for match pairs. This is the shape the server marks.
 */
typealias AnswerSheet = Map<String, List<String>>

fun Question.isAnsweredBy(selected: List<String>?): Boolean {
    if (selected.isNullOrEmpty()) return false
    return when (type) {
        QuestionType.MCQ, QuestionType.TRUE_FALSE, QuestionType.SCENARIO -> selected.size == 1
        QuestionType.ORDER -> selected.size == items.size
        QuestionType.MATCH -> selected.size == leftItems.size * 2
    }
}

fun AnswerSheet.answeredCount(questions: List<Question>): Int =
    questions.count { it.isAnsweredBy(this[it.id]) }

/** The partner a match item is paired with in [selected], or null. */
fun pairedWith(selected: List<String>, itemId: String): String? {
    val index = selected.indexOf(itemId)
    if (index < 0) return null
    val partner = if (index % 2 == 0) index + 1 else index - 1
    return selected.getOrNull(partner)
}

/**
 * Pairs [leftId] with [rightId]. Either item leaves the pair it was in before,
 * so every item is used at most once.
 */
fun pair(selected: List<String>, leftId: String, rightId: String): List<String> =
    unpair(unpair(selected, leftId), rightId) + listOf(leftId, rightId)

/** Removes the pair that contains [itemId]. */
fun unpair(selected: List<String>, itemId: String): List<String> {
    val index = selected.indexOf(itemId)
    if (index < 0) return selected
    val start = index - index % 2
    return selected.filterIndexed { i, _ -> i != start && i != start + 1 }
}

/** Moves the step at [from] to [to] in an ordering answer. */
fun moveStep(selected: List<String>, from: Int, to: Int): List<String> {
    if (from !in selected.indices || to !in selected.indices || from == to) return selected
    return selected.toMutableList().apply { add(to, removeAt(from)) }
}
