package com.smartlab.deshbujhi.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Level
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

sealed interface LevelUiState {
    data object Loading : LevelUiState

    data class Ready(
        val level: Level,
        val resetting: Boolean = false,
        val resetFailed: Boolean = false,
        /** The number of a round the player left while its time runs. */
        val runningRound: Int? = null,
    ) : LevelUiState

    data class Failed(val offline: Boolean) : LevelUiState
}

@HiltViewModel(assistedFactory = LevelViewModel.Factory::class)
class LevelViewModel @AssistedInject constructor(
    @Assisted private val levelNumber: Int,
    private val play: PlayRepository,
    private val session: SessionRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(levelNumber: Int): LevelViewModel
    }

    private val _state = MutableStateFlow<LevelUiState>(LevelUiState.Loading)
    val state: StateFlow<LevelUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Called every time the screen comes back into view, so a finished round shows at once. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is LevelUiState.Ready) _state.value = LevelUiState.Loading
            _state.value = try {
                val level = play.level(levelNumber)
                // Android may open this page first when it brings the app back.
                session.player.value?.let { play.findRunningRound(it.id) }
                LevelUiState.Ready(level, runningRound = play.runningRound(levelNumber)?.roundNumber)
            } catch (e: AppError) {
                LevelUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }

    /** The whole minutes left of the round the player left, or null once its time is over. */
    fun minutesLeft(): Int? = play.runningMinutes(levelNumber)

    fun reset() {
        val ready = _state.value as? LevelUiState.Ready ?: return
        if (ready.resetting) return
        _state.value = ready.copy(resetting = true, resetFailed = false)
        viewModelScope.launch {
            _state.value = try {
                LevelUiState.Ready(play.resetLevel(levelNumber))
            } catch (e: AppError) {
                ready.copy(resetting = false, resetFailed = true)
            }
        }
    }

    fun resetFailureShown() {
        _state.update { if (it is LevelUiState.Ready) it.copy(resetFailed = false) else it }
    }
}
