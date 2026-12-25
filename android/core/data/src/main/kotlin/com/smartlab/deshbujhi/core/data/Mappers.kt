package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerItem
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Office
import com.smartlab.deshbujhi.core.model.OfficeRarity
import com.smartlab.deshbujhi.core.model.PairSide
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.QuestionSource
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.ReviewItem
import com.smartlab.deshbujhi.core.model.ReviewQuestion
import com.smartlab.deshbujhi.core.model.Round
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.model.RoundOutcome
import com.smartlab.deshbujhi.core.model.RoundResult
import com.smartlab.deshbujhi.core.model.RoundReview
import com.smartlab.deshbujhi.core.model.RoundStatus
import com.smartlab.deshbujhi.core.network.dto.AttemptDto
import com.smartlab.deshbujhi.core.network.dto.AttemptOutcomeDto
import com.smartlab.deshbujhi.core.network.dto.AttemptResultDto
import com.smartlab.deshbujhi.core.network.dto.AttemptReviewDto
import com.smartlab.deshbujhi.core.network.dto.BadgeDto
import com.smartlab.deshbujhi.core.network.dto.LevelDto
import com.smartlab.deshbujhi.core.network.dto.MeDto
import com.smartlab.deshbujhi.core.network.dto.OfficeDto
import com.smartlab.deshbujhi.core.network.dto.QuestionDto
import com.smartlab.deshbujhi.core.network.dto.ReviewQuestionDto
import java.time.Instant

internal fun MeDto.toModel() = Player(
    id = id,
    isGuest = isGuest,
    username = username,
    displayName = displayName,
    email = email?.takeIf { it.isNotBlank() },
    avatar = avatar?.takeIf { it.isNotBlank() },
    avatarUrl = avatarUrl,
    frame = frame?.takeIf { it.isNotBlank() },
    xpTotal = xpTotal,
    coins = coins,
    currentLevel = currentLevel,
    streakCurrent = streakCurrent,
    streakBest = streakBest,
    shields = shields,
    playedToday = playedToday,
    profileComplete = profileComplete,
    districtId = districtId,
    areaType = areaTypeOf(areaType),
)

internal fun LevelDto.toModel() = Level(
    number = number,
    titleBn = titleBn,
    titleEn = titleEn,
    subtitleBn = subtitleBn,
    timeLimitSeconds = timeLimitSeconds,
    questionsPerRound = questionsPerRound,
    passPercent = passPercent,
    passed = passed,
    commentBn = commentBn,
    rounds = rounds.map { Round(it.roundNo, roundStatus(it.status), it.bestScore, it.bestStars) },
)

internal fun AttemptDto.toModel() = RoundAttempt(
    id = id,
    levelNumber = levelNumber,
    roundNumber = roundNo,
    deadlineEpochMillis = Instant.parse(deadlineAt).toEpochMilli(),
    timeLimitSeconds = timeLimitSeconds,
    questions = questions.map { it.toModel() },
    answers = answers,
    answersSeq = answersSeq,
)

internal fun AttemptResultDto.toModel() = RoundResult(
    attemptId = attemptId,
    levelNumber = levelNumber,
    roundNumber = roundNo,
    correctCount = correctCount,
    total = total,
    passed = passed,
    stars = stars,
    timeTakenSeconds = timeTakenSeconds,
    autoSubmitted = autoSubmitted,
    xpAwarded = xpAwarded,
    coinsAwarded = coinsAwarded,
)

internal fun AttemptOutcomeDto.toModel() = RoundOutcome(
    result = result.toModel(),
    nextRoundUnlocked = nextRoundUnlocked,
    levelPassed = levelPassed,
    levelComment = levelCommentBn,
    levelCommentTitle = levelCommentTitleBn,
    streak = streakCurrent,
    shieldsUsed = shieldsUsed,
    newBadges = newBadges.map { it.toModel() },
    newOffices = newOffices.map { it.toModel() },
    light = light?.toModel(),
)

internal fun BadgeDto.toModel() = Badge(
    key = key,
    titleBn = titleBn,
    titleEn = titleEn,
    descriptionBn = descriptionBn,
    descriptionEn = descriptionEn,
    icon = icon,
    color = color,
    limited = limited,
    earnedAtEpochMillis = earnedAt?.let { Instant.parse(it).toEpochMilli() },
    holdersPercent = holdersPercent,
)

internal fun AttemptReviewDto.toModel() = RoundReview(
    result = result.toModel(),
    questions = questions.map { it.toModel() },
)

internal fun QuestionDto.toModel() = Question(
    id = id,
    type = questionType(type),
    prompt = promptBn,
    items = items.map { AnswerItem(it.id, it.textBn, pairSide(it.side)) },
)

internal fun ReviewQuestionDto.toModel() = ReviewQuestion(
    id = id,
    number = number,
    type = questionType(type),
    prompt = promptBn,
    explanation = explanationBn,
    source = if (sourceTitleBn.isBlank()) null else QuestionSource(sourceTitleBn, sourceRef, sourceUrl),
    correct = correct,
    selected = selected,
    items = items.map { ReviewItem(it.id, it.textBn, pairSide(it.side), it.isCorrect, it.correctPosition, it.pairKey) },
)

// A value this version does not know yet falls back to the safest reading,
// so an older app keeps working when the server gains new values.
private fun roundStatus(value: String) = when (value) {
    "open" -> RoundStatus.OPEN
    "passed" -> RoundStatus.PASSED
    else -> RoundStatus.LOCKED
}

private fun questionType(value: String) = when (value) {
    "true_false" -> QuestionType.TRUE_FALSE
    "scenario" -> QuestionType.SCENARIO
    "order" -> QuestionType.ORDER
    "match" -> QuestionType.MATCH
    else -> QuestionType.MCQ
}

private fun pairSide(value: String?) = when (value) {
    "left" -> PairSide.LEFT
    "right" -> PairSide.RIGHT
    else -> null
}

internal fun OfficeDto.toModel() = Office(
    key = key,
    levelNumber = levelNumber,
    nameBn = nameBn,
    nameEn = nameEn,
    summaryBn = summaryBn,
    summaryEn = summaryEn,
    reachBn = reachBn,
    reachEn = reachEn,
    servesCity = servesCity,
    servesUnion = servesUnion,
    // A rarity this version does not know is shown as an ordinary card.
    rarity = OfficeRarity.entries.firstOrNull { it.name.equals(rarity, ignoreCase = true) } ?: OfficeRarity.COMMON,
    doesBn = doesBn,
    doesEn = doesEn,
    whenTitleBn = whenTitleBn,
    whenTitleEn = whenTitleEn,
    whenBn = whenBn,
    whenEn = whenEn,
    sourceTitleBn = sourceTitleBn,
    sourceTitleEn = sourceTitleEn,
    sourceUrl = sourceUrl,
    hotline = hotline,
    earnedAtEpochMillis = earnedAt?.let { Instant.parse(it).toEpochMilli() },
)
