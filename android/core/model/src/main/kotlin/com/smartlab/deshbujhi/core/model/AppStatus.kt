package com.smartlab.deshbujhi.core.model

/** Whether this build may be used right now. */
data class AppStatus(
    /** The oldest version code the server still works with. */
    val minVersion: Int,
    val maintenance: Boolean,
    val maintenanceMessageBn: String?,
    val maintenanceMessageEn: String?,
)

/** The look the player picked in settings. */
enum class ThemeChoice { SYSTEM, LIGHT, DARK }

/** Choices about how the app feels, kept on this phone. */
data class FeelSettings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
)
