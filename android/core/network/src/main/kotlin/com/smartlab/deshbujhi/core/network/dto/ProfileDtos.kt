package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Only the fields that are not null are sent, and only those change. */
@Serializable
data class UpdateProfileRequest(
    @SerialName("display_name") val displayName: String? = null,
    val username: String? = null,
    val avatar: String? = null,
    @SerialName("district_id") val districtId: Int? = null,
    @SerialName("area_type") val areaType: String? = null,
    val language: String? = null,
    @SerialName("complete_setup") val completeSetup: Boolean? = null,
)

@Serializable
data class UploadedPhotoDto(val avatar: String)

@Serializable
data class UsernameAvailabilityDto(
    val username: String,
    val available: Boolean,
)

@Serializable
data class DistrictDto(
    val id: Int,
    @SerialName("name_bn") val nameBn: String,
    @SerialName("name_en") val nameEn: String,
    @SerialName("division_bn") val divisionBn: String = "",
    @SerialName("division_en") val divisionEn: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)
