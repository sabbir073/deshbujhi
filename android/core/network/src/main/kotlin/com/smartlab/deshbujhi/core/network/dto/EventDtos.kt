package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EventLeaderDto(
    val rank: Int,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    @SerialName("district_bn") val districtBn: String? = null,
    @SerialName("district_en") val districtEn: String? = null,
    val score: Int,
)

@Serializable
data class EventStandingDto(val rank: Int, val score: Int)

@Serializable
data class EventDto(
    val key: String,
    val theme: String,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("intro_bn") val introBn: String,
    @SerialName("intro_en") val introEn: String,
    @SerialName("greeting_bn") val greetingBn: String,
    @SerialName("greeting_en") val greetingEn: String,
    @SerialName("image_url") val imageUrl: String? = null,
    val accent: String = "",
    // The look the team can set since the special days of version 2. An older server sends none of it.
    val mood: String? = null,
    @SerialName("focus_x") val focusX: Float? = null,
    @SerialName("focus_y") val focusY: Float? = null,
    @SerialName("front_image_url") val frontImageUrl: String? = null,
    @SerialName("shade_color") val shadeColor: String? = null,
    @SerialName("text_on_image") val textOnImage: String? = null,
    @SerialName("themed_home") val themedHome: Boolean = true,
    val date: String,
    @SerialName("ends_at") val endsAt: String,
    @SerialName("question_count") val questionCount: Int,
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    @SerialName("badge_score") val badgeScore: Int,
    val players: Int,
    val badge: BadgeDto,
    val leaders: List<EventLeaderDto>,
    val me: EventStandingDto? = null,
)

@Serializable
data class EventAttemptDto(
    val id: String,
    @SerialName("deadline_at") val deadlineAt: String,
    @SerialName("time_limit_seconds") val timeLimitSeconds: Int,
    val questions: List<QuestionDto>,
)

@Serializable
data class EventResultDto(
    @SerialName("correct_count") val correctCount: Int,
    val total: Int,
    val best: Int,
    val rank: Int,
    @SerialName("new_badge") val newBadge: BadgeDto? = null,
    val questions: List<ReviewQuestionDto>,
)
