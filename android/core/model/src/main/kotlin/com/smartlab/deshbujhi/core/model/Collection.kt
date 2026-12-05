package com.smartlab.deshbujhi.core.model

/** A badge of the catalogue. [icon] and [color] are keys of art that is drawn into the app. */
data class Badge(
    val key: String,
    val titleBn: String,
    val titleEn: String,
    val descriptionBn: String,
    val descriptionEn: String,
    val icon: String,
    val color: String,
    /** True for a badge of an event that does not come back. */
    val limited: Boolean,
    /** Null while the badge is locked. */
    val earnedAtEpochMillis: Long?,
    /** Share of all players who hold the badge. */
    val holdersPercent: Int,
) {
    val earned: Boolean get() = earnedAtEpochMillis != null
}

data class BadgeList(val earned: Int, val items: List<Badge>)

/** A comment card in the player's collection, with the level it came from. */
data class WonComment(
    val levelNumber: Int,
    val levelTitleBn: String,
    val levelTitleEn: String,
    val title: String,
    val text: String,
    val passedAtEpochMillis: Long,
)
