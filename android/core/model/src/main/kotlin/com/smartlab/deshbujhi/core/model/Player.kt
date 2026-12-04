package com.smartlab.deshbujhi.core.model

data class Player(
    val id: String,
    val isGuest: Boolean,
    val username: String,
    val displayName: String,
    val avatarUrl: String?,
    val xpTotal: Long,
    val coins: Int,
    val currentLevel: Int,
    val streakCurrent: Int,
    val streakBest: Int,
    val shields: Int,
)
