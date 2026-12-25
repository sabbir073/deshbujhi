package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.Friend
import com.smartlab.deshbujhi.core.model.FriendList
import com.smartlab.deshbujhi.core.model.PlayerReportReason
import com.smartlab.deshbujhi.core.model.Relation
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.AddFriendRequest
import com.smartlab.deshbujhi.core.network.dto.FriendDto
import com.smartlab.deshbujhi.core.network.dto.PlayerReportRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Friends, friend requests, and the blocking and reporting of players. */
@Singleton
class FriendsRepository @Inject internal constructor(
    private val api: PlayApi,
    private val notices: NoticeRepository,
) {
    private val _waiting = MutableStateFlow(0)

    /** How many requests wait for the player, as last loaded. It stands next to every way to the friends. */
    val waiting: StateFlow<Int> = _waiting.asStateFlow()

    suspend fun friends(): FriendList {
        val dto = apiCall { api.friends() }
        return FriendList(
            code = dto.friendCode,
            maxFriends = dto.maxFriends,
            requests = dto.requests.map { it.toModel() },
            friends = dto.friends.map { it.toModel() },
            sent = dto.sent.map { it.toModel() },
        ).also { _waiting.value = it.requests.size }
    }

    /** The account on this phone changed, so the old count no longer applies. */
    fun forget() {
        _waiting.value = 0
    }

    /** Sends a request the other player answers. Returns how the two stand afterwards. */
    suspend fun add(userId: String): Relation {
        val relation = relationOf(apiCall { api.addFriend(AddFriendRequest(userId = userId)) }.relation)
        if (relation == Relation.REQUESTED) notices.awaitsAnswer() else notices.answered(userId)
        return relation
    }

    /** A code is handed over by its owner, so it makes the two friends at once. */
    suspend fun addByCode(code: String): Relation =
        relationOf(apiCall { api.addFriend(AddFriendRequest(code = code)) }.relation)

    suspend fun accept(userId: String) {
        apiCall { api.acceptFriend(userId) }
        notices.answered(userId)
    }

    /** Ends a friendship, turns a request down or takes one back. */
    suspend fun remove(userId: String) {
        apiCall { api.removeFriend(userId) }
        notices.answered(userId)
    }

    suspend fun search(text: String): List<Friend> = apiCall { api.searchPlayers(text) }.players.map { it.toModel() }

    suspend fun block(userId: String) {
        apiCall { api.blockPlayer(userId) }
        notices.answered(userId)
    }

    suspend fun unblock(userId: String) {
        apiCall { api.unblockPlayer(userId) }
    }

    suspend fun report(userId: String, reason: PlayerReportReason) {
        apiCall { api.reportPlayer(userId, PlayerReportRequest(reason.name.lowercase())) }
    }
}

/** A relation this version does not know reads as none, which only offers to add the player. */
internal fun relationOf(key: String): Relation =
    Relation.entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: Relation.NONE

private fun FriendDto.toModel() = Friend(
    userId = userId,
    username = username,
    displayName = displayName,
    avatar = avatar,
    frame = frame?.takeIf { it.isNotBlank() },
    districtBn = districtBn,
    districtEn = districtEn,
    level = level,
    streakCurrent = streakCurrent,
    weekXp = weekXp,
    playedToday = playedToday,
    relation = relationOf(relation),
)
