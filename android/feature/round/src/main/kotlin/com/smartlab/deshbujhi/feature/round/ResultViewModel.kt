package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.EventRepository
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.LightGain
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.RoundResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
        val levelCommentTitle: String? = null,
        val newBadges: List<Badge> = emptyList(),
        val newOfficeCards: Int = 0,
        /** The level after this one, once it is known to be open to the player. */
        val nextLevel: Int? = null,
        val player: Player? = null,
        val streak: Int? = null,
        /** Streak shields this round spent to cover missed days. */
        val shieldsUsed: Int = 0,
        val passMark: Int? = null,
        /** The light the round gave to the player's district. */
        val light: LightGain? = null,
        /** On a day of remembrance the result comes without confetti, cheering and sound. */
        val calm: Boolean = false,
    ) : ResultUiState
}

@HiltViewModel(assistedFactory = ResultViewModel.Factory::class)
class ResultViewModel @AssistedInject constructor(
    @Assisted private val attemptId: String,
    private val play: PlayRepository,
    private val session: SessionRepository,
    private val events: EventRepository,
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
                levelCommentTitle = outcome.levelCommentTitle,
                newBadges = outcome.newBadges,
                newOfficeCards = outcome.newOffices.size,
                player = session.player.value,
                streak = outcome.streak,
                shieldsUsed = outcome.shieldsUsed,
                light = outcome.light,
                calm = calmDay(),
            )
            loadPassMark(outcome.result.levelNumber)
            if (outcome.levelPassed) loadNextLevel(outcome.result.levelNumber + 1)
            return
        }
        _state.value = ResultUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                ResultUiState.Ready(play.review(attemptId).result, calm = calmDay())
            } catch (e: AppError) {
                ResultUiState.Failed(offline = e is AppError.Offline)
            }
            (_state.value as? ResultUiState.Ready)?.let { loadPassMark(it.result.levelNumber) }
        }
    }

    private fun calmDay(): Boolean = events.running?.let { EventArt.of(it.theme).calm } == true

    /** The way to the next level is offered only when that level is there to play. */
    private fun loadNextLevel(number: Int) {
        viewModelScope.launch {
            try {
                play.level(number)
            } catch (e: AppError) {
                return@launch
            }
            _state.update { if (it is ResultUiState.Ready) it.copy(nextLevel = number) else it }
        }
    }

    /** The pass mark only sharpens the wording, so the result shows without it if this fails. */
    private fun loadPassMark(levelNumber: Int) {
        viewModelScope.launch {
            val passMark = try {
                play.level(levelNumber).passMark
            } catch (e: AppError) {
                return@launch
            }
            _state.update { if (it is ResultUiState.Ready) it.copy(passMark = passMark) else it }
        }
    }
}
