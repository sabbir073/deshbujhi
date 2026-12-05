package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LeaderDto(
    val rank: Int,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    @SerialName("district_bn") val districtBn: String? = null,
    @SerialName("district_en") val districtEn: String? = null,
    val xp: Long,
    val level: Int,
    val stars: Int,
)

@Serializable
data class DistrictSummaryDto(
    val id: Int,
    @SerialName("name_bn") val nameBn: String,
    @SerialName("name_en") val nameEn: String,
    val players: Int,
)

@Serializable
data class DistrictAverageDto(
    val rank: Int,
    val id: Int,
    @SerialName("name_bn") val nameBn: String,
    @SerialName("name_en") val nameEn: String,
    val average: Double,
)

@Serializable
data class LeagueDto(
    val tier: Int,
    @SerialName("promote_places") val promotePlaces: Int,
    @SerialName("demote_from") val demoteFrom: Int,
)

@Serializable
data class LeagueResultDto(
    @SerialName("tier_before") val tierBefore: Int,
    @SerialName("tier_after") val tierAfter: Int,
    val outcome: String,
    val rank: Int,
    val xp: Int,
    val coins: Int,
)

@Serializable
data class LeaderboardDto(
    val entries: List<LeaderDto>,
    val me: LeaderDto? = null,
    @SerialName("xp_to_next_rank") val xpToNextRank: Int,
    @SerialName("week_ends_at") val weekEndsAt: String? = null,
    val league: LeagueDto? = null,
    val district: DistrictSummaryDto? = null,
    val districts: List<DistrictAverageDto>,
)

@Serializable
data class CommentCardDto(
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("text_bn") val textBn: String,
)

@Serializable
data class PlayerCardDto(
    @SerialName("user_id") val userId: String,
    val username: String,
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    val frame: String? = null,
    @SerialName("district_bn") val districtBn: String? = null,
    @SerialName("district_en") val districtEn: String? = null,
    val level: Int,
    val xp: Long,
    val stars: Int,
    @SerialName("streak_current") val streakCurrent: Int,
    @SerialName("streak_best") val streakBest: Int,
    val badges: Int = 0,
    val offices: Int = 0,
    @SerialName("latest_comment") val latestComment: CommentCardDto? = null,
    val relation: String = "none",
)
