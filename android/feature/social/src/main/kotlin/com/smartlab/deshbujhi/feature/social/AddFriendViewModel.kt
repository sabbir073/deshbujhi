package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Friend
import com.smartlab.deshbujhi.core.model.FriendCode
import com.smartlab.deshbujhi.core.model.Relation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SearchState {
    /** Nothing typed yet, or too little to search for. */
    data object Idle : SearchState

    data object Searching : SearchState

    data class Found(val players: List<Friend>) : SearchState

    data class Failed(val offline: Boolean) : SearchState
}

/** What the player is told after a code was scanned or typed. */
enum class CodeNotice { ADDED, NOT_A_CODE, NOT_FOUND, OWN_CODE, LIST_FULL, OFFLINE, FAILED }

data class AddFriendUiState(
    val query: String = "",
    val search: SearchState = SearchState.Idle,
    /** The player's own code; null until it has loaded. */
    val code: String? = null,
    /** The players a request is being sent to right now. */
    val sending: Set<String> = emptySet(),
    val notice: CodeNotice? = null,
)

/** Finding a player to add: by name, by scanning their code, or by sending them one's own. */
@HiltViewModel
class AddFriendViewModel @Inject constructor(
    private val friends: FriendsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AddFriendUiState())
    val state: StateFlow<AddFriendUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val code = friends.friends().code
                _state.update { it.copy(code = code) }
            } catch (_: AppError) {
                // The card keeps its loading look; searching works without the code.
            }
        }
    }

    fun onQueryChange(text: String) {
        val query = text.take(MAX_QUERY)
        _state.update { it.copy(query = query) }
        searchJob?.cancel()
        val wanted = query.trim().removePrefix("@")
        if (wanted.length < MIN_QUERY) {
            _state.update { it.copy(search = SearchState.Idle) }
            return
        }
        searchJob = viewModelScope.launch {
            // Wait for a pause in the typing before asking the server.
            delay(TYPING_PAUSE_MILLIS)
            _state.update { it.copy(search = SearchState.Searching) }
            val result = try {
                SearchState.Found(friends.search(wanted))
            } catch (e: AppError) {
                SearchState.Failed(offline = e is AppError.Offline)
            }
            _state.update { it.copy(search = result) }
        }
    }

    /** Sends a request, or accepts the one the other player already sent. */
    fun add(player: Friend) {
        if (player.userId in _state.value.sending) return
        _state.update { it.copy(sending = it.sending + player.userId) }
        viewModelScope.launch {
            val relation = try {
                friends.add(player.userId)
            } catch (_: AppError) {
                null
            }
            _state.update { state ->
                val search = state.search
                state.copy(
                    sending = state.sending - player.userId,
                    search = if (relation != null && search is SearchState.Found) {
                        search.copy(search.players.map { if (it.userId == player.userId) it.copy(relation = relation) else it })
                    } else {
                        search
                    },
                    notice = if (relation == null) CodeNotice.FAILED else state.notice,
                )
            }
        }
    }

    /** [text] is what the scanner read: a friend link or a bare code. */
    fun addScanned(text: String) {
        val code = FriendCode.parse(text)
        if (code == null) {
            _state.update { it.copy(notice = CodeNotice.NOT_A_CODE) }
            return
        }
        viewModelScope.launch {
            val notice = try {
                if (friends.addByCode(code) == Relation.FRIENDS) CodeNotice.ADDED else CodeNotice.FAILED
            } catch (e: AppError) {
                when {
                    e is AppError.Offline -> CodeNotice.OFFLINE
                    e is AppError.Server && e.code == ErrorCodes.PLAYER_NOT_FOUND -> CodeNotice.NOT_FOUND
                    e is AppError.Server && e.code == ErrorCodes.CANNOT_ADD_SELF -> CodeNotice.OWN_CODE
                    e is AppError.Server && e.code == ErrorCodes.FRIEND_LIMIT -> CodeNotice.LIST_FULL
                    else -> CodeNotice.FAILED
                }
            }
            _state.update { it.copy(notice = notice) }
        }
    }

    fun scanFailed() = _state.update { it.copy(notice = CodeNotice.FAILED) }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    private companion object {
        const val MIN_QUERY = 2
        const val MAX_QUERY = 40
        const val TYPING_PAUSE_MILLIS = 350L
    }
}
