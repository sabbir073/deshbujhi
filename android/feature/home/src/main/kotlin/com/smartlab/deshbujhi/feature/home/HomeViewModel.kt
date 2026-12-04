package com.smartlab.deshbujhi.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Player
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Ready(
        val player: Player,
        val level: Level,
        /** True when the player has passed every published level and sees the last one. */
        val allLevelsPassed: Boolean = false,
        val resetting: Boolean = false,
        val resetFailed: Boolean = false,
    ) : HomeUiState

    /** No level is published yet. */
    data object NoLevels : HomeUiState

    data class Failed(val offline: Boolean) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val session: SessionRepository,
    private val play: PlayRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Loads the player and their level. Called every time the screen comes back into view. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            // Keep showing the level while it refreshes after a round.
            if (_state.value !is HomeUiState.Ready) _state.value = HomeUiState.Loading
            _state.value = try {
                loadLevel(session.ensureSignedIn())
            } catch (e: AppError) {
                HomeUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }

    private suspend fun loadLevel(player: Player): HomeUiState =
        try {
            HomeUiState.Ready(player, play.level(player.currentLevel))
        } catch (e: AppError.Server) {
            when {
                e.code != ErrorCodes.LEVEL_COMING_SOON -> throw e
                player.currentLevel <= 1 -> HomeUiState.NoLevels
                else -> HomeUiState.Ready(player, play.level(player.currentLevel - 1), allLevelsPassed = true)
            }
        }

    fun resetLevel() {
        val ready = _state.value as? HomeUiState.Ready ?: return
        if (ready.resetting) return
        _state.value = ready.copy(resetting = true, resetFailed = false)
        viewModelScope.launch {
            _state.value = try {
                ready.copy(level = play.resetLevel(ready.level.number), resetting = false)
            } catch (e: AppError) {
                ready.copy(resetting = false, resetFailed = true)
            }
        }
    }

    fun resetFailureShown() {
        _state.update { if (it is HomeUiState.Ready) it.copy(resetFailed = false) else it }
    }
}
