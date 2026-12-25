package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NoticeActorDto(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String = "",
    val avatar: String? = null,
    val frame: String? = null,
)

@Serializable
data class NoticeDto(
    val id: String,
    val kind: String,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("body_bn") val bodyBn: String = "",
    @SerialName("body_en") val bodyEn: String = "",
    val actor: NoticeActorDto? = null,
    val ref: String? = null,
    val actionable: Boolean = false,
    @SerialName("created_at") val createdAt: String,
    val read: Boolean = false,
)

@Serializable
data class NoticeListDto(val items: List<NoticeDto> = emptyList(), val unread: Int = 0)

@Serializable
data class ClassMemberDto(
    @SerialName("user_id") val userId: String,
    val username: String = "",
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    val frame: String? = null,
    val level: Int = 1,
    val relation: String = "none",
)

@Serializable
data class ClassMembersDto(val teacher: ClassMemberDto, val members: List<ClassMemberDto> = emptyList())
