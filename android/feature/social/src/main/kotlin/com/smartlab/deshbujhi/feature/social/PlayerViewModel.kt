package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.SocialRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.PlayerCard
import com.smartlab.deshbujhi.core.model.PlayerReportReason
import com.smartlab.deshbujhi.core.model.Relation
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

/** What the player is told after something they did on another player's profile. */
enum class PlayerNotice { REPORTED, LIST_FULL, FAILED }

sealed interface PlayerUiState {
    data object Loading : PlayerUiState

    /** [gone]: the player does not exist, left, or has blocked the one who looks. */
    data class Failed(val offline: Boolean, val gone: Boolean = false) : PlayerUiState

    data class Ready(val card: PlayerCard, val busy: Boolean = false, val notice: PlayerNotice? = null) : PlayerUiState
}

/** Another player's profile, and what one can do about them: add, block, report. */
@HiltViewModel(assistedFactory = PlayerViewModel.Factory::class)
class PlayerViewModel @AssistedInject constructor(
    @Assisted private val userId: String,
    private val social: SocialRepository,
    private val friends: FriendsRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(userId: String): PlayerViewModel
    }

    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is PlayerUiState.Ready) _state.value = PlayerUiState.Loading
            reload()
        }
    }

    /** The one step that moves the two players closer, whatever stands between them now. */
    fun friendAction() {
        val relation = (_state.value as? PlayerUiState.Ready)?.card?.relation ?: return
        change {
            when (relation) {
                Relation.NONE -> friends.add(userId)
                Relation.INCOMING -> friends.accept(userId)
                Relation.REQUESTED -> friends.remove(userId)
                Relation.BLOCKED -> friends.unblock(userId)
                Relation.FRIENDS, Relation.SELF -> Unit
            }
        }
    }

    fun removeFriend() = change { friends.remove(userId) }

    fun block() = change { friends.block(userId) }

    fun report(reason: PlayerReportReason) = change(done = PlayerNotice.REPORTED) { friends.report(userId, reason) }

    fun dismissNotice() = _state.update { (it as? PlayerUiState.Ready)?.copy(notice = null) ?: it }

    private fun change(done: PlayerNotice? = null, send: suspend () -> Unit) {
        val ready = _state.value as? PlayerUiState.Ready ?: return
        if (ready.busy) return
        _state.value = ready.copy(busy = true)
        viewModelScope.launch {
            val notice = try {
                send()
                done
            } catch (e: AppError) {
                if (e is AppError.Server && e.code == ErrorCodes.FRIEND_LIMIT) PlayerNotice.LIST_FULL else PlayerNotice.FAILED
            }
            reload()
            _state.update { (it as? PlayerUiState.Ready)?.copy(busy = false, notice = notice) ?: it }
        }
    }

    private suspend fun reload() {
        _state.value = try {
            val shown = _state.value as? PlayerUiState.Ready
            PlayerUiState.Ready(social.player(userId), busy = shown?.busy == true, notice = shown?.notice)
        } catch (e: AppError) {
            val gone = e is AppError.Server && e.code == ErrorCodes.PLAYER_NOT_FOUND
            // A card that loaded once stays up when a refresh fails, unless the player is gone.
            (_state.value as? PlayerUiState.Ready)?.takeUnless { gone }
                ?: PlayerUiState.Failed(offline = e is AppError.Offline, gone = gone)
        }
    }
}
