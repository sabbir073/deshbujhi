package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DailyDto(
    val date: String,
    val state: String,
    @SerialName("question_count") val questionCount: Int,
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    val players: Int,
    @SerialName("next_at") val nextAt: String,
)

@Serializable
data class DailyAttemptDto(
    val id: String,
    @SerialName("deadline_at") val deadlineAt: String,
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    val questions: List<QuestionDto>,
)

@Serializable
data class DailyQuestionDto(
    val question: ReviewQuestionDto,
    @SerialName("right_percent") val rightPercent: Int,
)

@Serializable
data class DailyResultDto(
    val date: String,
    @SerialName("correct_count") val correctCount: Int,
    val total: Int,
    val players: Int,
    @SerialName("better_than_percent") val betterThanPercent: Int? = null,
    @SerialName("next_at") val nextAt: String,
    val questions: List<DailyQuestionDto>,
    val light: LightGainDto? = null,
)
