package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RoundDto(
    @SerialName("round_no") val roundNo: Int,
    val status: String,
    @SerialName("best_score") val bestScore: Int,
    @SerialName("best_stars") val bestStars: Int,
)

@Serializable
data class LevelDto(
    val number: Int,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("subtitle_bn") val subtitleBn: String = "",
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    @SerialName("questions_per_round") val questionsPerRound: Int,
    @SerialName("pass_percent") val passPercent: Int,
    val passed: Boolean,
    @SerialName("comment_bn") val commentBn: String? = null,
    val rounds: List<RoundDto>,
)

@Serializable
data class QuestionItemDto(
    val id: String,
    @SerialName("text_bn") val textBn: String,
    val side: String? = null,
)

@Serializable
data class QuestionDto(
    val id: String,
    val type: String,
    @SerialName("prompt_bn") val promptBn: String,
    val items: List<QuestionItemDto>,
)

@Serializable
data class AttemptDto(
    val id: String,
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("round_no") val roundNo: Int,
    @SerialName("deadline_at") val deadlineAt: String,
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    val questions: List<QuestionDto>,
    val answers: Map<String, List<String>> = emptyMap(),
    @SerialName("answers_seq") val answersSeq: Int = 0,
)

@Serializable
data class AnswerSheetDto(
    val seq: Int,
    val answers: Map<String, List<String>>,
)

@Serializable
data class AttemptResultDto(
    @SerialName("attempt_id") val attemptId: String,
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("round_no") val roundNo: Int,
    @SerialName("correct_count") val correctCount: Int,
    val total: Int,
    val passed: Boolean,
    val stars: Int,
    @SerialName("time_taken_seconds") val timeTakenSeconds: Int,
    @SerialName("auto_submitted") val autoSubmitted: Boolean,
    @SerialName("xp_awarded") val xpAwarded: Int,
    @SerialName("coins_awarded") val coinsAwarded: Int,
)

@Serializable
data class AttemptOutcomeDto(
    val result: AttemptResultDto,
    @SerialName("next_round_unlocked") val nextRoundUnlocked: Int? = null,
    @SerialName("level_passed") val levelPassed: Boolean,
    @SerialName("level_comment_bn") val levelCommentBn: String? = null,
    @SerialName("level_comment_title_bn") val levelCommentTitleBn: String? = null,
    @SerialName("streak_current") val streakCurrent: Int,
    @SerialName("shields_used") val shieldsUsed: Int = 0,
    @SerialName("new_badges") val newBadges: List<BadgeDto> = emptyList(),
    @SerialName("new_offices") val newOffices: List<OfficeDto> = emptyList(),
    val light: LightGainDto? = null,
)

@Serializable
data class ReviewItemDto(
    val id: String,
    @SerialName("text_bn") val textBn: String,
    val side: String? = null,
    @SerialName("is_correct") val isCorrect: Boolean,
    @SerialName("correct_position") val correctPosition: Int? = null,
    @SerialName("pair_key") val pairKey: Int? = null,
)

@Serializable
data class ReviewQuestionDto(
    val id: String,
    val number: Int,
    val type: String,
    @SerialName("prompt_bn") val promptBn: String,
    @SerialName("explanation_bn") val explanationBn: String,
    // The three below are empty from a server older than the source line.
    @SerialName("source_title_bn") val sourceTitleBn: String = "",
    @SerialName("source_ref") val sourceRef: String = "",
    @SerialName("source_url") val sourceUrl: String = "",
    val correct: Boolean,
    val selected: List<String>,
    val items: List<ReviewItemDto>,
)

@Serializable
data class AttemptReviewDto(
    val result: AttemptResultDto,
    val questions: List<ReviewQuestionDto>,
)
