package com.smartlab.deshbujhi.core.model

/** The opening screen the team set in the admin. */
data class SplashLook(
    val version: String,
    /** Where the picture is, as a path on our server. */
    val imageUrl: String,
    /** The colour behind the picture, such as #3d1fe0. */
    val background: String,
    val lineBn: String,
    val lineEn: String,
)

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
