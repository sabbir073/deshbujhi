package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.RoundResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ResultUiState {
    data object Loading : ResultUiState

    data class Failed(val offline: Boolean) : ResultUiState

    /**
     * [nextRound], [levelPassed] and [streak] are only known right after the submit.
     * A result opened again later shows the score without them.
     */
    data class Ready(
        val result: RoundResult,
        val nextRound: Int? = null,
        val levelPassed: Boolean = false,
        val levelComment: String? = null,
        val streak: Int? = null,
    ) : ResultUiState
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel @AssistedInject constructor(
    @Assisted private val attemptId: String,
    private val play: PlayRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(attemptId: String): ResultViewModel
    }

    private val _state = MutableStateFlow<ResultUiState>(ResultUiState.Loading)
    val state: StateFlow<ResultUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        val outcome = play.outcomeOf(attemptId)
        if (outcome != null) {
            _state.value = ResultUiState.Ready(
                result = outcome.result,
                nextRound = outcome.nextRoundUnlocked,
                levelPassed = outcome.levelPassed,
                levelComment = outcome.levelComment,
                streak = outcome.streak,
            )
            return
        }
        _state.value = ResultUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                ResultUiState.Ready(play.review(attemptId).result)
            } catch (e: AppError) {
                ResultUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }
}
