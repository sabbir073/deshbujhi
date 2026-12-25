package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateDuelRequest(
    @SerialName("opponent_id") val opponentId: String,
    @SerialName("level_number") val levelNumber: Int? = null,
)

@Serializable
data class DuelAnswerRequest(
    @SerialName("question_id") val questionId: String,
    @SerialName("item_ids") val itemIds: List<String>,
)

@Serializable
data class DuelSideDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    val frame: String? = null,
    val state: String,
    val marks: List<Boolean> = emptyList(),
    @SerialName("correct_count") val correctCount: Int = 0,
    val seconds: Int = 0,
    val xp: Int = 0,
    val coins: Int = 0,
)

@Serializable
data class DuelDto(
    val code: String,
    @SerialName("level_number") val levelNumber: Int? = null,
    @SerialName("level_title_bn") val levelTitleBn: String? = null,
    @SerialName("level_title_en") val levelTitleEn: String? = null,
    val state: String,
    val outcome: String? = null,
    val sent: Boolean,
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("question_count") val questionCount: Int,
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    val me: DuelSideDto,
    val opponent: DuelSideDto,
    val wins: Int = 0,
    val losses: Int = 0,
    /** A server from before the question lets both play at once, which is what an accepted duel does. */
    val accepted: Boolean = true,
    val declined: Boolean = false,
)

@Serializable
data class DuelListDto(val duels: List<DuelDto>)

@Serializable
data class DuelPlayDto(
    val duel: DuelDto,
    @SerialName("deadline_at") val deadlineAt: String,
    val questions: List<QuestionDto>,
)

@Serializable
data class DuelLevelDto(
    val number: Int,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String,
)

@Serializable
data class DuelTopicsDto(val opponent: DuelSideDto, val levels: List<DuelLevelDto>)
