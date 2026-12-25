package com.smartlab.deshbujhi.feature.home

import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.HomeData
import com.smartlab.deshbujhi.core.data.HomeLoader
import com.smartlab.deshbujhi.core.data.MapRepository
import com.smartlab.deshbujhi.core.data.NoticeRepository
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.ProfileRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.Inbox
import com.smartlab.deshbujhi.core.model.NoticeList
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** What the home screen is made of. */
internal interface HomeSource {
    val inbox: StateFlow<Inbox?>
    val notices: StateFlow<NoticeList?>

    /** Friend requests that wait for the player. */
    val waitingRequests: StateFlow<Int>
    val googleClientId: String

    /** What the opening screen loaded ahead, given once. */
    fun takePrepared(): HomeData?
    suspend fun load(): HomeData
    suspend fun light(): HomeLight?
    suspend fun refreshInbox()
    suspend fun refreshNotices()
    suspend fun refreshRequests()

    /** The round of [level] the player left while its time runs, and the whole minutes it has left. */
    fun runningRound(level: Int): Int?
    fun runningMinutes(level: Int): Int?
}

internal class ServerHomeSource @Inject constructor(
    private val session: SessionRepository,
    private val play: PlayRepository,
    private val home: HomeLoader,
    private val announcements: AnnouncementRepository,
    private val maps: MapRepository,
    private val profile: ProfileRepository,
    private val told: NoticeRepository,
    private val friends: FriendsRepository,
) : HomeSource {
    override val inbox get() = announcements.inbox
    override val notices get() = told.notices
    override val waitingRequests get() = friends.waiting
    override val googleClientId get() = session.googleWebClientId

    override fun takePrepared() = home.takePrepared()

    override suspend fun load() = home.load()

    override suspend fun light(): HomeLight? = maps.map().mine?.let { mine ->
        profile.districts().firstOrNull { it.id == mine.districtId }?.let { HomeLight(it, mine.state) }
    }

    override suspend fun refreshInbox() {
        announcements.refresh()
    }

    override suspend fun refreshNotices() {
        told.refresh()
    }

    override suspend fun refreshRequests() {
        friends.friends()
    }

    override fun runningRound(level: Int) = play.runningRound(level)?.roundNumber

    override fun runningMinutes(level: Int) = play.runningMinutes(level)
}
