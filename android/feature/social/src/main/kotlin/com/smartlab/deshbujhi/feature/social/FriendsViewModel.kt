package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.DuelRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.NoticeRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Friend
import com.smartlab.deshbujhi.core.model.FriendList
import com.smartlab.deshbujhi.core.model.NoticeGroup
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why an answer did not go through. */
enum class FriendsProblem { OFFLINE, LIST_FULL, OTHER }

sealed interface FriendsUiState {
    data object Loading : FriendsUiState

    data class Failed(val offline: Boolean) : FriendsUiState

    /**
     * [busy] holds the players and the duels an answer is on its way for.
     * [duels] are the duels worth a look: the open ones and the ones just decided.
     */
    data class Ready(
        val list: FriendList,
        val busy: Set<String> = emptySet(),
        val duels: List<Duel> = emptyList(),
        val query: String = "",
        val problem: FriendsProblem? = null,
    ) : FriendsUiState {
        /** A short list is seen at a glance and needs no search. */
        val searchable: Boolean get() = list.friends.size > SEARCH_FROM

        val shown: List<Friend>
            get() {
                val wanted = query.trim().removePrefix("@")
                if (!searchable || wanted.isEmpty()) return list.friends
                return list.friends.filter { it.displayName.contains(wanted, ignoreCase = true) || it.username.contains(wanted, ignoreCase = true) }
            }

        private companion object {
            const val SEARCH_FROM = 8
        }
    }
}

/** What the friends list asks for. */
internal interface FriendsSource {
    /** Speaks up when another player asked, answered or called. */
    val news: Flow<*>
    suspend fun friends(): FriendList
    suspend fun duels(): List<Duel>
    suspend fun accept(userId: String)
    suspend fun remove(userId: String)
    suspend fun acceptDuel(code: String)
    suspend fun declineDuel(code: String)
    fun millisUntil(epochMillis: Long): Long

    /** The player has the list in front of them. */
    fun shown()
}

internal class ServerFriendsSource @Inject constructor(
    private val friends: FriendsRepository,
    private val duels: DuelRepository,
    private val notices: NoticeRepository,
) : FriendsSource {
    override val news = notices.notices.map { list ->
        list?.items?.filter { it.kind.group == NoticeGroup.FRIENDS || it.kind.group == NoticeGroup.DUELS }?.map { it.id }
    }
    override suspend fun friends() = friends.friends()
    override suspend fun duels() = duels.duels()
    override suspend fun accept(userId: String) = friends.accept(userId)
    override suspend fun remove(userId: String) = friends.remove(userId)
    override suspend fun acceptDuel(code: String) {
        duels.accept(code)
    }
    override suspend fun declineDuel(code: String) = duels.decline(code)
    override fun millisUntil(epochMillis: Long) = duels.millisUntil(epochMillis)
    override fun shown() = notices.friendsShown()
}

/** The player's friends, the requests both ways and the duels between them. */
@HiltViewModel
class FriendsViewModel internal constructor(private val source: FriendsSource) : ViewModel() {

    @Inject
    internal constructor(source: ServerFriendsSource) : this(source as FriendsSource)

    private val _state = MutableStateFlow<FriendsUiState>(FriendsUiState.Loading)
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()

    /** The code of the duel the player just said yes to, until the screen has moved on to it. */
    private val _opened = MutableStateFlow<String?>(null)
    val opened: StateFlow<String?> = _opened.asStateFlow()

    private var loadJob: Job? = null
    private var onScreen = false

    init {
        // A request or an answer that arrives while the list is open shows up by itself. With the list
        // out of sight its notification has to stay, and the next look loads the list anyway.
        viewModelScope.launch {
            source.news.distinctUntilChanged().drop(1).collect { if (onScreen) load() }
        }
    }

    /** Loads the list again. Called every time the list comes into view. */
    fun load() {
        onScreen = true
        source.shown()
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is FriendsUiState.Ready) _state.value = FriendsUiState.Loading
            reload()
        }
    }

    fun hidden() {
        onScreen = false
    }

    fun accept(userId: String) = answer(userId) { source.accept(userId) }

    /** Ends a friendship, turns a request down or takes one back. */
    fun remove(userId: String) = answer(userId) { source.remove(userId) }

    fun acceptDuel(code: String) = answer(code) {
        source.acceptDuel(code)
        _opened.value = code
    }

    fun declineDuel(code: String) = answer(code) { source.declineDuel(code) }

    fun duelOpened() {
        _opened.value = null
    }

    fun search(text: String) = ready { it.copy(query = text) }

    private fun answer(subject: String, send: suspend () -> Unit) {
        val ready = _state.value as? FriendsUiState.Ready ?: return
        if (subject in ready.busy) return
        ready { it.copy(busy = it.busy + subject, problem = null) }
        viewModelScope.launch {
            val problem = try {
                send()
                null
            } catch (e: AppError) {
                when {
                    e is AppError.Offline -> FriendsProblem.OFFLINE
                    e is AppError.Server && e.code == ErrorCodes.FRIEND_LIMIT -> FriendsProblem.LIST_FULL
                    // Answered elsewhere or taken back: the list that loads next shows how it stands.
                    e is AppError.Server && (e.status == NOT_FOUND || e.status == CONFLICT) -> null
                    else -> FriendsProblem.OTHER
                }
            }
            reload()
            ready { it.copy(busy = it.busy - subject, problem = problem) }
        }
    }

    /** Open duels, and decided ones until the day they were open for is over. */
    private fun worthALook(duel: Duel): Boolean = when (duel.state) {
        DuelState.OPEN -> true
        DuelState.SETTLED -> source.millisUntil(duel.expiresAtEpochMillis) > 0
        DuelState.EXPIRED -> false
    }

    private suspend fun reload() {
        try {
            val list = source.friends()
            // The friends are the point of the screen; it shows without the duels when those fail.
            val latest = try {
                source.duels()
            } catch (_: AppError) {
                emptyList()
            }
            // The ones that wait for this player stand first.
            val worth = latest.filter(::worthALook).sortedByDescending { it.invited || it.myTurn }.take(MAX_DUELS)
            _state.update { old ->
                (old as? FriendsUiState.Ready)?.copy(list = list, duels = worth) ?: FriendsUiState.Ready(list, duels = worth)
            }
        } catch (e: AppError) {
            // An old list is better than an error over it.
            _state.update { it as? FriendsUiState.Ready ?: FriendsUiState.Failed(offline = e is AppError.Offline) }
        }
    }

    private inline fun ready(change: (FriendsUiState.Ready) -> FriendsUiState.Ready) {
        _state.update { if (it is FriendsUiState.Ready) change(it) else it }
    }

    private companion object {
        const val MAX_DUELS = 5
        const val NOT_FOUND = 404
        const val CONFLICT = 409
    }
}
