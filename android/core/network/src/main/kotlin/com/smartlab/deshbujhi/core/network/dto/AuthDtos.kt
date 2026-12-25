package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DeviceInfoDto(
    @SerialName("app_version") val appVersion: Int,
    @SerialName("os_version") val osVersion: String,
    val model: String,
)

@Serializable
data class GuestSignInRequest(
    @SerialName("install_id") val installId: String,
    val device: DeviceInfoDto,
)

@Serializable
data class GoogleSignInRequest(
    @SerialName("id_token") val idToken: String,
    @SerialName("install_id") val installId: String,
    val device: DeviceInfoDto,
)

@Serializable
data class GoogleSignInSessionDto(
    val tokens: AuthTokensDto,
    val me: MeDto,
    val outcome: String,
)

@Serializable
data class RefreshRequest(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class AuthTokensDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class AuthSessionDto(
    val tokens: AuthTokensDto,
    val me: MeDto,
)

@Serializable
data class MeDto(
    val id: String,
    @SerialName("is_guest") val isGuest: Boolean,
    val username: String,
    val language: String = "bn",
    @SerialName("display_name") val displayName: String,
    val email: String? = null,
    val avatar: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val frame: String? = null,
    @SerialName("xp_total") val xpTotal: Long,
    val coins: Int,
    @SerialName("current_level") val currentLevel: Int,
    @SerialName("streak_current") val streakCurrent: Int,
    @SerialName("streak_best") val streakBest: Int,
    val shields: Int,
    @SerialName("played_today") val playedToday: Boolean = false,
    @SerialName("profile_complete") val profileComplete: Boolean = false,
    @SerialName("district_id") val districtId: Int? = null,
    @SerialName("area_type") val areaType: String? = null,
)

@Serializable
data class ProblemDto(
    val status: Int = 0,
    val code: String = "",
)
