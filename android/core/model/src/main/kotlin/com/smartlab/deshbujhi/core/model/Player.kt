package com.smartlab.deshbujhi.core.model

data class Player(
    val id: String,
    val isGuest: Boolean,
    val username: String,
    val displayName: String,
    /** The Google address the account is signed in with; null for a guest. */
    val email: String? = null,
    /** The key of a built-in avatar, or null when the player has not chosen one. */
    val avatar: String?,
    val avatarUrl: String?,
    /** The colour key of the frame bought in the shop and worn around the avatar. */
    val frame: String? = null,
    val xpTotal: Long,
    val coins: Int,
    val currentLevel: Int,
    val streakCurrent: Int,
    val streakBest: Int,
    val shields: Int,
    /** True when a round was finished today, by the Dhaka calendar. */
    val playedToday: Boolean,
    /** True once the profile setup form has been saved. */
    val profileComplete: Boolean,
    val districtId: Int?,
    val areaType: AreaType?,
)

/** What signing in with Google did to the account on this phone. */
enum class GoogleSignInResult {
    /** The guest account now belongs to the Google account; nothing was lost. */
    LINKED,

    /** The Google account already had a player, and the phone now shows that player. */
    SWITCHED,
}
