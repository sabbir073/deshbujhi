package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AnnouncementDto(
    val id: String,
    val kind: String,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String? = null,
    @SerialName("summary_bn") val summaryBn: String,
    @SerialName("summary_en") val summaryEn: String? = null,
    @SerialName("body_bn") val bodyBn: String,
    @SerialName("body_en") val bodyEn: String? = null,
    val action: String? = null,
    val popup: Boolean = false,
    @SerialName("published_at") val publishedAt: String,
    val read: Boolean = false,
)

@Serializable
data class AnnouncementListDto(
    val items: List<AnnouncementDto> = emptyList(),
    val unread: Int = 0,
)

@Serializable
data class AppStatusDto(
    @SerialName("min_version") val minVersion: Int = 1,
    val maintenance: Boolean = false,
    @SerialName("maintenance_message_bn") val maintenanceMessageBn: String? = null,
    @SerialName("maintenance_message_en") val maintenanceMessageEn: String? = null,
    val splash: SplashDto? = null,
)

@Serializable
data class SplashDto(
    val version: String,
    @SerialName("image_url") val imageUrl: String,
    val background: String = "",
    @SerialName("line_bn") val lineBn: String = "",
    @SerialName("line_en") val lineEn: String = "",
)
