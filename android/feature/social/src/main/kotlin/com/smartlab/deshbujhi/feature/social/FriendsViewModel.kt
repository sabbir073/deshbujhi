package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.DuelRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.FriendList
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface FriendsUiState {
    data object Loading : FriendsUiState

    data class Failed(val offline: Boolean) : FriendsUiState

    /**
     * [answering] holds the players whose request is being answered right now.
     * [duels] are the duels worth a look: the open ones and the ones just decided.
     */
    data class Ready(
        val list: FriendList,
        val answering: Set<String> = emptySet(),
        val duels: List<Duel> = emptyList(),
    ) : FriendsUiState
}

/** The player's friends and the requests that wait for an answer. */
@HiltViewModel
class FriendsViewModel @Inject constructor(
    private val friends: FriendsRepository,
    private val duels: DuelRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<FriendsUiState>(FriendsUiState.Loading)
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Loads the list again. Called every time the list comes into view. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is FriendsUiState.Ready) _state.value = FriendsUiState.Loading
            reload()
        }
    }

    fun accept(userId: String) = answer(userId) { friends.accept(userId) }

    fun decline(userId: String) = answer(userId) { friends.remove(userId) }

    private fun answer(userId: String, send: suspend () -> Unit) {
        val ready = _state.value as? FriendsUiState.Ready ?: return
        if (userId in ready.answering) return
        _state.value = ready.copy(answering = ready.answering + userId)
        viewModelScope.launch {
            try {
                send()
            } catch (_: AppError) {
                // The list that loads next shows whether the answer went through.
            }
            reload()
            _state.update { (it as? FriendsUiState.Ready)?.copy(answering = it.answering - userId) ?: it }
        }
    }

    /** Open duels, and decided ones until the day they were open for is over. */
    private fun worthALook(duel: Duel): Boolean = when (duel.state) {
        DuelState.OPEN -> true
        DuelState.SETTLED -> duels.millisUntil(duel.expiresAtEpochMillis) > 0
        DuelState.EXPIRED -> false
    }

    private suspend fun reload() {
        _state.value = try {
            val answering = (_state.value as? FriendsUiState.Ready)?.answering.orEmpty()
            val list = friends.friends()
            // The friends are the point of the screen; it shows without the duels when those fail.
            val latest = runCatching { duels.duels() }.getOrDefault(emptyList())
            FriendsUiState.Ready(list, answering, latest.filter(::worthALook).take(MAX_DUELS))
        } catch (e: AppError) {
            // An old list is better than an error over it.
            (_state.value as? FriendsUiState.Ready) ?: FriendsUiState.Failed(offline = e is AppError.Offline)
        }
    }

    private companion object {
        const val MAX_DUELS = 3
    }
}
