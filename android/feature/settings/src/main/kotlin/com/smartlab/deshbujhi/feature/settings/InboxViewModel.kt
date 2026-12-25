package com.smartlab.deshbujhi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.data.DuelRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.NoticeRepository
import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AnnouncementKind
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Inbox
import com.smartlab.deshbujhi.core.model.Notice
import com.smartlab.deshbujhi.core.model.NoticeGroup
import com.smartlab.deshbujhi.core.model.NoticeKind
import com.smartlab.deshbujhi.core.model.NoticeList
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The chips above the inbox. */
enum class InboxFilter { ALL, PLAYERS, CLASSES, EVENTS, LEVELS }

/** One line behind the bell. */
sealed interface InboxItem {
    val key: String
    val at: Instant

    /** A message of the team to everybody. */
    data class Message(val announcement: Announcement) : InboxItem {
        override val key get() = "message-${announcement.id}"
        override val at: Instant get() = announcement.publishedAt
    }

    /** What another player or a teacher did. */
    data class Told(val notice: Notice) : InboxItem {
        override val key get() = "notice-${notice.id}"
        override val at: Instant get() = notice.createdAt
    }

    fun fits(filter: InboxFilter): Boolean = when (filter) {
        InboxFilter.ALL -> true
        InboxFilter.PLAYERS -> this is Told && (notice.kind.group == NoticeGroup.FRIENDS || notice.kind.group == NoticeGroup.DUELS)
        InboxFilter.CLASSES -> this is Told && notice.kind.group == NoticeGroup.CLASSES
        InboxFilter.EVENTS -> this is Message && announcement.kind == AnnouncementKind.EVENT
        InboxFilter.LEVELS -> this is Message && announcement.kind == AnnouncementKind.LEVELS
    }
}

/** What the player answered on a line, said there in place of its buttons. */
enum class InboxAnswer { ACCEPTED, REMOVED, DECLINED }

enum class InboxProblem { OFFLINE, LIST_FULL, OTHER }

sealed interface InboxUiState {
    data object Loading : InboxUiState

    data class Failed(val offline: Boolean) : InboxUiState

    data class Ready(
        val all: List<InboxItem>,
        val filter: InboxFilter = InboxFilter.ALL,
        /** The notices that were new when the player came: they keep their dot for this visit. */
        val fresh: Set<String> = emptySet(),
        /** The notices an answer is on its way for. */
        val busy: Set<String> = emptySet(),
        val answers: Map<String, InboxAnswer> = emptyMap(),
        val problem: InboxProblem? = null,
    ) : InboxUiState {
        val shown: List<InboxItem> get() = all.filter { it.fits(filter) }

        fun isNew(item: InboxItem): Boolean = when (item) {
            is InboxItem.Message -> !item.announcement.read
            is InboxItem.Told -> !item.notice.read || item.notice.id in fresh
        }
    }
}

/** What the inbox is made of and what can be answered in it. */
internal interface InboxSource {
    val messages: StateFlow<Inbox?>
    val notices: StateFlow<NoticeList?>
    suspend fun refreshMessages()
    suspend fun refreshNotices()
    suspend fun markNoticesRead()
    suspend fun acceptFriend(userId: String)
    suspend fun removeFriend(userId: String)
    suspend fun declineDuel(code: String)
}

internal class ServerInboxSource @Inject constructor(
    private val announcements: AnnouncementRepository,
    private val told: NoticeRepository,
    private val friends: FriendsRepository,
    private val duels: DuelRepository,
) : InboxSource {
    override val messages get() = announcements.inbox
    override val notices get() = told.notices
    override suspend fun refreshMessages() {
        announcements.refresh()
    }
    override suspend fun refreshNotices() {
        told.refresh()
    }
    override suspend fun markNoticesRead() = told.markRead()
    override suspend fun acceptFriend(userId: String) {
        friends.accept(userId)
    }
    override suspend fun removeFriend(userId: String) {
        friends.remove(userId)
    }
    override suspend fun declineDuel(code: String) = duels.decline(code)
}

/** Everything behind the bell on one page: what players and teachers did, and the news of the team. */
@HiltViewModel
class InboxViewModel internal constructor(private val source: InboxSource) : ViewModel() {

    @Inject
    internal constructor(source: ServerInboxSource) : this(source as InboxSource)

    private val _state = MutableStateFlow<InboxUiState>(InboxUiState.Loading)
    val state: StateFlow<InboxUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var onScreen = false

    init {
        viewModelScope.launch {
            combine(source.messages, source.notices) { messages, notices -> messages to notices }.collect { (messages, notices) ->
                if (messages == null && notices == null) return@collect
                val items = messages?.items.orEmpty().map(InboxItem::Message) + notices?.items.orEmpty().map(InboxItem::Told)
                val new = notices?.items.orEmpty().filterNot { it.read }.map { it.id }
                _state.update { old ->
                    val ready = old as? InboxUiState.Ready ?: InboxUiState.Ready(emptyList())
                    ready.copy(all = items.sortedByDescending { it.at }, fresh = ready.fresh + new)
                }
                // Also what arrives while the page is open is seen at once.
                if (onScreen) markRead()
            }
        }
    }

    /** The page is in front of the player: called on every return to it. */
    fun load() {
        onScreen = true
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is InboxUiState.Ready) _state.value = InboxUiState.Loading
            val messages = async { errorOf { source.refreshMessages() } }
            val notices = async { errorOf { source.refreshNotices() } }
            val failed = listOf(messages.await(), notices.await())
            // One half is better than an error, and an old list better than none.
            if (null !in failed && source.messages.value == null && source.notices.value == null) {
                _state.value = InboxUiState.Failed(offline = failed.any { it is AppError.Offline })
            }
            if (onScreen) markRead()
        }
    }

    fun hidden() {
        onScreen = false
    }

    fun filter(filter: InboxFilter) = ready { it.copy(filter = filter) }

    fun acceptFriend(notice: Notice) = answer(notice, NoticeKind.FRIEND_REQUEST, InboxAnswer.ACCEPTED, source::acceptFriend)

    fun removeFriend(notice: Notice) = answer(notice, NoticeKind.FRIEND_REQUEST, InboxAnswer.REMOVED, source::removeFriend)

    fun declineDuel(notice: Notice) = answer(notice, NoticeKind.DUEL_INVITE, InboxAnswer.DECLINED, source::declineDuel)

    private fun answer(notice: Notice, kind: NoticeKind, answer: InboxAnswer, send: suspend (ref: String) -> Unit) {
        val now = _state.value as? InboxUiState.Ready ?: return
        val ref = notice.ref ?: return
        if (notice.kind != kind || notice.target == null || notice.id in now.busy) return
        ready { it.copy(busy = it.busy + notice.id, problem = null) }
        viewModelScope.launch {
            val error = errorOf { send(ref) }
            // Taken back or answered elsewhere: the fresh list no longer asks.
            val movedOn = error is AppError.Server && (error.status == NOT_FOUND || error.status == CONFLICT) && error.code != ErrorCodes.FRIEND_LIMIT
            if (movedOn) errorOf { source.refreshNotices() }
            ready {
                it.copy(
                    busy = it.busy - notice.id,
                    answers = if (error == null) it.answers + (notice.id to answer) else it.answers,
                    problem = when {
                        error == null || movedOn -> null
                        error is AppError.Offline -> InboxProblem.OFFLINE
                        error is AppError.Server && error.code == ErrorCodes.FRIEND_LIMIT -> InboxProblem.LIST_FULL
                        else -> InboxProblem.OTHER
                    },
                )
            }
        }
    }

    // The count on the bell stays when this fails, and the next visit tries again.
    private suspend fun markRead() {
        errorOf { source.markNoticesRead() }
    }

    private suspend fun errorOf(call: suspend () -> Unit): AppError? = try {
        call()
        null
    } catch (e: AppError) {
        e
    }

    private inline fun ready(change: (InboxUiState.Ready) -> InboxUiState.Ready) {
        _state.update { if (it is InboxUiState.Ready) change(it) else it }
    }

    private companion object {
        const val NOT_FOUND = 404
        const val CONFLICT = 409
    }
}

