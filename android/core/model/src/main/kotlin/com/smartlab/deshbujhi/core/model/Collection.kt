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

enum class OfficeRarity { COMMON, RARE, SPECIAL }

/** An office or helpline: a card of the collection and an entry of the directory. */
data class Office(
    val key: String,
    /** The level whose pass wins the card; its topic decides the picture. */
    val levelNumber: Int,
    val nameBn: String,
    val nameEn: String,
    /** One line on what people go there for. */
    val summaryBn: String,
    val summaryEn: String,
    /** Where the office works or how to reach it. */
    val reachBn: String,
    val reachEn: String,
    val servesCity: Boolean,
    val servesUnion: Boolean,
    val rarity: OfficeRarity,
    val doesBn: List<String>,
    val doesEn: List<String>,
    val whenTitleBn: String,
    val whenTitleEn: String,
    val whenBn: List<String>,
    val whenEn: List<String>,
    val sourceTitleBn: String,
    val sourceTitleEn: String,
    /** Empty when the source is not online. */
    val sourceUrl: String,
    /** The number to call, empty for an office without a hotline. */
    val hotline: String,
    /** Null until the player wins the card. */
    val earnedAtEpochMillis: Long?,
) {
    val owned: Boolean get() = earnedAtEpochMillis != null
}

data class OfficeList(val owned: Int, val items: List<Office>)
