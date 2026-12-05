package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.DuelRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.DuelLevel
import com.smartlab.deshbujhi.core.model.ErrorCodes
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A player who can be challenged, as the invite screen shows them. */
data class DuelRival(val userId: String, val name: String, val avatar: String?, val frame: String?)

sealed interface DuelInviteUiState {
    data object Loading : DuelInviteUiState

    data class Failed(val offline: Boolean) : DuelInviteUiState

    /** The player has no friends yet and came without a rival in mind. */
    data object NoRivals : DuelInviteUiState

    data class Ready(
        val rivals: List<DuelRival>,
        val rivalId: String,
        /** The levels the player and the chosen rival have both opened; null while they load. */
        val levels: List<DuelLevel>?,
        /** The chosen level; null for a mix of all of them. */
        val levelNumber: Int?,
        val sending: Boolean = false,
        val problem: Problem? = null,
    ) : DuelInviteUiState {
        enum class Problem { OFFLINE, NOT_READY, OTHER }

        val canSend: Boolean get() = levels != null && !sending
    }
}

/** Choosing whom to challenge and what about. [rivalId] is the player the screen was opened for. */
@HiltViewModel(assistedFactory = DuelInviteViewModel.Factory::class)
class DuelInviteViewModel @AssistedInject constructor(
    @Assisted private val rivalId: String?,
    private val duels: DuelRepository,
    private val friends: FriendsRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(rivalId: String?): DuelInviteViewModel
    }

    private val _state = MutableStateFlow<DuelInviteUiState>(DuelInviteUiState.Loading)
    val state: StateFlow<DuelInviteUiState> = _state.asStateFlow()

    /** The code of the duel that was sent, until the screen has moved on to it. */
    private val _sent = MutableStateFlow<String?>(null)
    val sent: StateFlow<String?> = _sent.asStateFlow()

    private var topicsJob: Job? = null

    init {
        load()
    }

    fun load() {
        _state.value = DuelInviteUiState.Loading
        viewModelScope.launch {
            try {
                var rivals = friends.friends().friends.map { DuelRival(it.userId, it.displayName, it.avatar, it.frame) }
                var levels: List<DuelLevel>? = null
                if (rivalId != null) {
                    val topics = duels.topics(rivalId)
                    levels = topics.levels
                    // A player from a leaderboard need not be a friend; they stand first either way.
                    val chosen = topics.opponent.let { DuelRival(it.userId, it.displayName, it.avatar, it.frame) }
                    rivals = listOf(chosen) + rivals.filterNot { it.userId == rivalId }
                }
                val first = rivals.firstOrNull()
                if (first == null) {
                    _state.value = DuelInviteUiState.NoRivals
                    return@launch
                }
                // The newest level the two share is what they are learning now, so it is offered first.
                _state.value = DuelInviteUiState.Ready(rivals, first.userId, levels, levels?.lastOrNull()?.number)
                if (levels == null) loadTopics(first.userId)
            } catch (e: AppError) {
                _state.value = DuelInviteUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }

    fun chooseRival(userId: String) {
        val ready = _state.value as? DuelInviteUiState.Ready ?: return
        if (ready.rivalId == userId || ready.sending) return
        _state.value = ready.copy(rivalId = userId, levels = null, levelNumber = null)
        loadTopics(userId)
    }

    private fun loadTopics(userId: String) {
        topicsJob?.cancel()
        topicsJob = viewModelScope.launch {
            try {
                val topics = duels.topics(userId)
                updateReady { if (it.rivalId == userId) it.copy(levels = topics.levels, levelNumber = topics.levels.lastOrNull()?.number) else it }
            } catch (e: AppError) {
                // A mixed duel needs no list, so the screen stays usable with only that topic.
                updateReady { if (it.rivalId == userId) it.copy(levels = emptyList(), problem = e.problem()) else it }
            }
        }
    }

    fun chooseLevel(number: Int?) = updateReady { if (it.sending) it else it.copy(levelNumber = number) }

    fun send() {
        val ready = _state.value as? DuelInviteUiState.Ready ?: return
        if (!ready.canSend) return
        _state.value = ready.copy(sending = true, problem = null)
        viewModelScope.launch {
            try {
                _sent.value = duels.challenge(ready.rivalId, ready.levelNumber).code
            } catch (e: AppError) {
                updateReady { it.copy(sending = false, problem = e.problem()) }
            }
        }
    }

    fun problemShown() = updateReady { it.copy(problem = null) }

    private inline fun updateReady(change: (DuelInviteUiState.Ready) -> DuelInviteUiState.Ready) {
        _state.update { if (it is DuelInviteUiState.Ready) change(it) else it }
    }

    private fun AppError.problem() = when {
        this is AppError.Offline -> DuelInviteUiState.Ready.Problem.OFFLINE
        this is AppError.Server && code == ErrorCodes.DUEL_NOT_READY -> DuelInviteUiState.Ready.Problem.NOT_READY
        else -> DuelInviteUiState.Ready.Problem.OTHER
    }
}
