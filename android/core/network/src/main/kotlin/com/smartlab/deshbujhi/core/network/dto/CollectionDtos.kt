package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BadgeDto(
    val key: String,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("description_bn") val descriptionBn: String,
    @SerialName("description_en") val descriptionEn: String,
    val icon: String,
    val color: String,
    val limited: Boolean,
    @SerialName("earned_at") val earnedAt: String? = null,
    @SerialName("holders_percent") val holdersPercent: Int,
)

@Serializable
data class BadgeListDto(val earned: Int, val items: List<BadgeDto>)

@Serializable
data class WonCommentDto(
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("level_title_bn") val levelTitleBn: String,
    @SerialName("level_title_en") val levelTitleEn: String,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("text_bn") val textBn: String,
    @SerialName("passed_at") val passedAt: String,
)
