package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ShopItemDto(
    val key: String,
    val kind: String,
    val price: Int,
    val quantity: Int = 1,
    val color: String = "",
    @SerialName("best_value") val bestValue: Boolean = false,
    val owned: Boolean = false,
    val equipped: Boolean = false,
)

@Serializable
data class ShopDto(
    val coins: Int,
    val shields: Int,
    @SerialName("shield_limit") val shieldLimit: Int,
    val items: List<ShopItemDto> = emptyList(),
)

@Serializable
data class WearFrameRequest(
    @SerialName("item_key") val itemKey: String?,
)
