package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.CommentCard
import com.smartlab.deshbujhi.core.model.DistrictAverage
import com.smartlab.deshbujhi.core.model.DistrictSummary
import com.smartlab.deshbujhi.core.model.Leader
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.League
import com.smartlab.deshbujhi.core.model.LeagueOutcome
import com.smartlab.deshbujhi.core.model.LeagueResult
import com.smartlab.deshbujhi.core.model.Leaderboard
import com.smartlab.deshbujhi.core.model.LeaderboardScope
import com.smartlab.deshbujhi.core.model.PlayerCard
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.newLeagueResult
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.LeaderDto
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Leaderboards and the profile cards of players. */
@Singleton
class SocialRepository @Inject internal constructor(
    private val api: PlayApi,
) {
    /** [districtId] matters on the district board only; null shows the player's own district. */
    suspend fun leaderboard(scope: LeaderboardScope, districtId: Int? = null): Leaderboard {
        val dto = apiCall { api.leaderboard(scope.name.lowercase(), districtId) }
        return Leaderboard(
            scope = scope,
            entries = dto.entries.map { it.toModel() },
            me = dto.me?.toModel(),
            xpToNextRank = dto.xpToNextRank,
            weekEndsAtEpochMillis = dto.weekEndsAt?.let { Instant.parse(it).toEpochMilli() },
            league = dto.league?.let { League(it.tier, it.promotePlaces, it.demoteFrom) },
            district = dto.district?.let { DistrictSummary(it.id, it.nameBn, it.nameEn, it.players) },
            districts = dto.districts.map { DistrictAverage(it.rank, it.id, it.nameBn, it.nameEn, it.average) },
        )
    }

    /**
     * How the player's last finished league week ended, or null when there is
     * nothing new. It stays new until [markLeagueResultSeen] is called.
     */
    suspend fun leagueResult(): LeagueResult? {
        val dto = apiCall { api.newLeagueResult() } ?: return null
        // An ending this version does not know is shown as a week that changed nothing.
        val outcome = LeagueOutcome.entries.firstOrNull { it.name.equals(dto.outcome, ignoreCase = true) }
            ?: LeagueOutcome.STAYED
        return LeagueResult(dto.tierBefore, dto.tierAfter, outcome, dto.rank, dto.xp, dto.coins)
    }

    suspend fun markLeagueResultSeen() {
        apiCall { api.markLeagueResultSeen() }
    }

    suspend fun player(userId: String): PlayerCard {
        val dto = apiCall { api.player(userId) }
        return PlayerCard(
            userId = dto.userId,
            username = dto.username,
            displayName = dto.displayName,
            avatar = dto.avatar,
            frame = dto.frame?.takeIf { it.isNotBlank() },
            districtBn = dto.districtBn,
            districtEn = dto.districtEn,
            level = dto.level,
            xp = dto.xp,
            stars = dto.stars,
            streakCurrent = dto.streakCurrent,
            streakBest = dto.streakBest,
            badges = dto.badges,
            offices = dto.offices,
            latestComment = dto.latestComment?.let { CommentCard(it.levelNumber, it.titleBn, it.textBn) },
            relation = relationOf(dto.relation),
        )
    }
}

private fun LeaderDto.toModel() = Leader(
    rank = rank,
    userId = userId,
    displayName = displayName,
    avatar = avatar,
    districtBn = districtBn,
    districtEn = districtEn,
    xp = xp,
    level = level,
    stars = stars,
)
