package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PracticeRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Practice
import com.smartlab.deshbujhi.core.model.PracticeResult
import com.smartlab.deshbujhi.core.model.RoundAttempt
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PracticeUiState {
    data object Loading : PracticeUiState

    data class Failed(val reason: Reason) : PracticeUiState {
        enum class Reason { OFFLINE, NOTHING_TO_PRACTISE, OTHER }
    }

    /** The round screen is reused, with its timer switched off. */
    data class Playing(val round: RoundUiState.Playing) : PracticeUiState

    data class Done(val result: PracticeResult) : PracticeUiState
}

/** An untimed practice of the player's mistakes, from one level or from all (level 0). */
@HiltViewModel(assistedFactory = PracticeViewModel.Factory::class)
class PracticeViewModel @AssistedInject constructor(
    @Assisted private val levelNumber: Int,
    private val practice: PracticeRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(levelNumber: Int): PracticeViewModel
    }

    private val _state = MutableStateFlow<PracticeUiState>(PracticeUiState.Loading)
    val state: StateFlow<PracticeUiState> = _state.asStateFlow()

    init {
        start()
    }

    fun start() {
        _state.value = PracticeUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                PracticeUiState.Playing(practice.start(levelNumber.takeIf { it > 0 }).asRound())
            } catch (e: AppError) {
                PracticeUiState.Failed(
                    when {
                        e is AppError.Offline -> PracticeUiState.Failed.Reason.OFFLINE
                        e is AppError.Server && e.code == ErrorCodes.NO_MISTAKES ->
                            PracticeUiState.Failed.Reason.NOTHING_TO_PRACTISE
                        else -> PracticeUiState.Failed.Reason.OTHER
                    },
                )
            }
        }
    }

    fun goTo(index: Int) = change { it.movedTo(index) }

    fun next() = change { it.movedTo(it.index + 1) }

    fun previous() = change { it.movedTo(it.index - 1) }

    fun selectOption(itemId: String) = change { it.withOption(itemId) }

    fun moveOrderStep(from: Int, to: Int) = change { it.withStepMoved(from, to) }

    fun tapMatchItem(itemId: String) = change { it.withMatchTap(itemId) }

    fun submit() {
        val round = (playing() ?: return).withOrderKept()
        if (round.submitting) return
        _state.value = PracticeUiState.Playing(round.copy(submitting = true, submitFailed = false))
        viewModelScope.launch {
            try {
                // A question left empty is sent as empty, so it is marked wrong and explained.
                val sheet = round.attempt.questions.associate { it.id to round.answers[it.id].orEmpty() }
                _state.value = PracticeUiState.Done(practice.check(sheet))
            } catch (_: AppError) {
                change { it.copy(submitting = false, submitFailed = true) }
            }
        }
    }

    fun submitFailureShown() = change { it.copy(submitFailed = false) }

    private fun playing(): RoundUiState.Playing? = (_state.value as? PracticeUiState.Playing)?.round

    private inline fun change(move: (RoundUiState.Playing) -> RoundUiState.Playing) {
        _state.update { if (it is PracticeUiState.Playing) PracticeUiState.Playing(move(it.round)) else it }
    }
}

private fun Practice.asRound() = RoundUiState.Playing(
    attempt = RoundAttempt(
        id = id,
        levelNumber = 0,
        roundNumber = 0,
        deadlineEpochMillis = Long.MAX_VALUE,
        timeLimitSeconds = 0,
        questions = questions,
        answers = emptyMap(),
        answersSeq = 0,
    ),
    index = 0,
    answers = emptyMap(),
    secondsLeft = Long.MAX_VALUE,
    timed = false,
)
