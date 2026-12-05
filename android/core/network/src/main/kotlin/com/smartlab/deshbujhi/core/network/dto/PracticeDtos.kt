package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class QuestionReportRequest(
    val reason: String,
    val detail: String? = null,
)

@Serializable
data class MistakeDto(
    @SerialName("question_id") val questionId: String,
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("prompt_bn") val promptBn: String,
    @SerialName("times_wrong") val timesWrong: Int,
    @SerialName("learned_count") val learnedCount: Int,
)

@Serializable
data class MistakeTopicDto(
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("title_bn") val titleBn: String,
    val count: Int,
)

@Serializable
data class MistakeListDto(
    val total: Int,
    @SerialName("learn_target") val learnTarget: Int,
    val topics: List<MistakeTopicDto>,
    val items: List<MistakeDto>,
)

@Serializable
data class PracticeRequest(
    @SerialName("level_number") val levelNumber: Int? = null,
)

@Serializable
data class PracticeDto(
    val id: String,
    val questions: List<QuestionDto>,
)

@Serializable
data class PracticeAnswersDto(
    val answers: Map<String, List<String>>,
)

@Serializable
data class PracticeResultDto(
    @SerialName("correct_count") val correctCount: Int,
    val total: Int,
    val learned: Int,
    val remaining: Int,
    val questions: List<ReviewQuestionDto>,
)
