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

@Serializable
data class OfficeDto(
    val key: String,
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("name_bn") val nameBn: String,
    @SerialName("name_en") val nameEn: String,
    @SerialName("summary_bn") val summaryBn: String,
    @SerialName("summary_en") val summaryEn: String,
    @SerialName("reach_bn") val reachBn: String,
    @SerialName("reach_en") val reachEn: String,
    @SerialName("serves_city") val servesCity: Boolean,
    @SerialName("serves_union") val servesUnion: Boolean,
    val rarity: String,
    @SerialName("does_bn") val doesBn: List<String>,
    @SerialName("does_en") val doesEn: List<String>,
    @SerialName("when_title_bn") val whenTitleBn: String,
    @SerialName("when_title_en") val whenTitleEn: String,
    @SerialName("when_bn") val whenBn: List<String>,
    @SerialName("when_en") val whenEn: List<String>,
    @SerialName("source_title_bn") val sourceTitleBn: String,
    @SerialName("source_title_en") val sourceTitleEn: String,
    @SerialName("source_url") val sourceUrl: String,
    val hotline: String = "",
    @SerialName("earned_at") val earnedAt: String? = null,
)

@Serializable
data class OfficeListDto(val owned: Int, val items: List<OfficeDto>)
