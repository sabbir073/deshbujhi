package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateShareRequest(val kind: String, val ref: String, val language: String)

@Serializable
data class ShareDto(val path: String)
