package com.smartlab.deshbujhi.core.model

enum class LeaderboardScope { WEEKLY, ALL_TIME, DISTRICT, FRIENDS }

/**
 * One row of a leaderboard. The weekly and district boards rank by [xp];
 * the all-time board ranks by [level] and then by [stars].
 */
data class Leader(
    val rank: Int,
    val userId: String,
    val displayName: String,
    val avatar: String?,
    val districtBn: String?,
    val districtEn: String?,
    val xp: Long,
    val level: Int,
    val stars: Int,
)

data class DistrictSummary(val id: Int, val nameBn: String, val nameEn: String, val players: Int)

/** A district's place in the comparison of districts, by the average round score out of ten. */
data class DistrictAverage(val rank: Int, val id: Int, val nameBn: String, val nameEn: String, val average: Double)

/** The player's league of this week: 1 Shapla, 2 Padma, 3 Meghna, 4 Jamuna, 5 Surma. */
data class League(
    val tier: Int,
    /** How many places at the top move up; 0 in the highest league. */
    val promotePlaces: Int,
    /** The first place that moves down; 0 in the lowest league. */
    val demoteFrom: Int,
)

enum class LeagueOutcome { PROMOTED, STAYED, DEMOTED }

/** How a finished league week ended for the player. */
data class LeagueResult(
    val tierBefore: Int,
    val tierAfter: Int,
    val outcome: LeagueOutcome,
    val rank: Int,
    val xp: Int,
    val coins: Int,
)

data class Leaderboard(
    val scope: LeaderboardScope,
    val entries: List<Leader>,
    /** The player's own row. Null on the board of a district they do not live in. */
    val me: Leader?,
    /** Weekly board: XP still needed to move up one place, 0 when there is no one ahead. */
    val xpToNextRank: Int,
    /** Weekly board: when the week is over. */
    val weekEndsAtEpochMillis: Long?,
    /** Weekly board, which ranks the player's league group. */
    val league: League? = null,
    /** District board: the district on screen, null when the player has not chosen one. */
    val district: DistrictSummary?,
    val districts: List<DistrictAverage>,
)

/** The comment a player won by passing a level. */
data class CommentCard(val levelNumber: Int, val title: String, val text: String)

/** What a profile shows about a player, to themselves and to others. */
data class PlayerCard(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatar: String?,
    val frame: String? = null,
    val districtBn: String?,
    val districtEn: String?,
    val level: Int,
    val xp: Long,
    val stars: Int,
    val streakCurrent: Int,
    val streakBest: Int,
    val badges: Int,
    val offices: Int,
    val latestComment: CommentCard?,
    /** How the player who looks at the card stands to its owner. */
    val relation: Relation = Relation.NONE,
)

/** The leagues, from Shapla (1) up to Surma. */
const val LEAGUE_TIERS = 5

/** How many places at the top of a league group move up at the end of a week. */
const val LEAGUE_PROMOTE_PLACES = 7
