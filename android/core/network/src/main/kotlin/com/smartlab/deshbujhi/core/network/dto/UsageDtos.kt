package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EventBatchRequest(
    @SerialName("app_version") val appVersion: Int,
    val events: List<AppEventDto>,
)

@Serializable
data class AppEventDto(
    val name: String,
    /** The moment as ISO-8601 in UTC, such as 2026-12-06T10:15:30Z. */
    @SerialName("occurred_at") val occurredAt: String,
    val props: Map<String, String>? = null,
)
