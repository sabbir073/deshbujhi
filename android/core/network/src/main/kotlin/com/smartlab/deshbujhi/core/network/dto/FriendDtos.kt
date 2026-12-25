package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FriendDto(
    @SerialName("user_id") val userId: String,
    val username: String,
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    val frame: String? = null,
    @SerialName("district_bn") val districtBn: String? = null,
    @SerialName("district_en") val districtEn: String? = null,
    val level: Int,
    @SerialName("streak_current") val streakCurrent: Int = 0,
    @SerialName("week_xp") val weekXp: Int = 0,
    @SerialName("played_today") val playedToday: Boolean = false,
    val relation: String = "none",
)

@Serializable
data class FriendListDto(
    @SerialName("friend_code") val friendCode: String,
    @SerialName("max_friends") val maxFriends: Int,
    val requests: List<FriendDto>,
    val friends: List<FriendDto>,
    /** The player's own requests that wait for an answer. */
    val sent: List<FriendDto> = emptyList(),
)

@Serializable
data class PlayerSearchDto(val players: List<FriendDto>)

@Serializable
data class AddFriendRequest(
    @SerialName("user_id") val userId: String? = null,
    val code: String? = null,
)

@Serializable
data class FriendStatusDto(val relation: String)

@Serializable
data class PlayerReportRequest(val reason: String, val note: String? = null)
