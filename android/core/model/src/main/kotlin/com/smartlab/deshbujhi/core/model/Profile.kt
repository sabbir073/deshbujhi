package com.smartlab.deshbujhi.core.model

/** The kind of local government the player lives under. */
enum class AreaType { CITY_CORPORATION, POURASHAVA, UNION_PARISHAD }

data class District(val id: Int, val nameBn: String, val nameEn: String)

/** A change to the player's profile. A null field is left as it is. */
data class ProfileEdit(
    val displayName: String? = null,
    val username: String? = null,
    val avatar: String? = null,
    val districtId: Int? = null,
    val areaType: AreaType? = null,
    /** True when the profile setup form sends it, so the form is not shown again. */
    val completeSetup: Boolean = false,
)

/** The daily reminder the player chose. [minuteOfDay] counts from midnight, phone time. */
data class ReminderSettings(val asked: Boolean, val enabled: Boolean, val minuteOfDay: Int) {
    companion object {
        /** 8:00 in the evening. */
        const val DEFAULT_MINUTE_OF_DAY = 20 * 60
    }
}
