package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.DuelRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelPlay
import com.smartlab.deshbujhi.core.model.DuelSideState
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Question
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface DuelUiState {
    data object Loading : DuelUiState

    data class Failed(val reason: Reason) : DuelUiState {
        enum class Reason { OFFLINE, GONE, OTHER }
    }

    /** Before the player's part, and after it while the other player has yet to play. */
    data class Waiting(
        val duel: Duel,
        val starting: Boolean = false,
        val startFailed: Boolean = false,
    ) : DuelUiState

    data class Playing(
        val duel: Duel,
        val questions: List<Question>,
        val deadlineEpochMillis: Long,
        val secondsLeft: Long,
        /** The option the player tapped, while the server marks it. */
        val lockedItemId: String? = null,
        val answerFailed: Boolean = false,
    ) : DuelUiState {
        /** Questions are answered in order, so the marks say which one is next. */
        val index: Int get() = duel.me.marks.size.coerceAtMost(questions.lastIndex)
        val question: Question get() = questions[index]
    }

    /** Both have played, or the day ran out. */
    data class Over(
        val duel: Duel,
        val rematching: Boolean = false,
        val rematchFailed: Boolean = false,
    ) : DuelUiState
}

/** One duel from the invitation to the result. The server keeps the time and marks every answer. */
@HiltViewModel(assistedFactory = DuelViewModel.Factory::class)
class DuelViewModel @AssistedInject constructor(
    @Assisted private val code: String,
    private val duels: DuelRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(code: String): DuelViewModel
    }

    private val _state = MutableStateFlow<DuelUiState>(DuelUiState.Loading)
    val state: StateFlow<DuelUiState> = _state.asStateFlow()

    /** The code of the duel a rematch opened, until the screen has moved on to it. */
    private val _rematch = MutableStateFlow<String?>(null)
    val rematch: StateFlow<String?> = _rematch.asStateFlow()

    private var timerJob: Job? = null

    init {
        load()
    }

    fun load() {
        _state.value = DuelUiState.Loading
        viewModelScope.launch {
            try {
                show(duels.duel(code))
            } catch (e: AppError) {
                _state.value = DuelUiState.Failed(e.reason())
            }
        }
    }

    /** Looks again while the player waits for the other one to play. */
    fun refresh() {
        if (_state.value !is DuelUiState.Waiting) return
        viewModelScope.launch {
            val fresh = runCatching { duels.duel(code) }.getOrNull() ?: return@launch
            val waiting = _state.value as? DuelUiState.Waiting ?: return@launch
            if (!waiting.starting) show(fresh)
        }
    }

    private suspend fun show(duel: Duel) {
        when {
            duel.state != DuelState.OPEN -> _state.value = DuelUiState.Over(duel)
            // The timer is running on the server, so the questions come back at once.
            duel.me.state == DuelSideState.PLAYING -> begin(duels.start(code))
            else -> _state.value = DuelUiState.Waiting(duel)
        }
    }

    fun start() {
        val waiting = _state.value as? DuelUiState.Waiting ?: return
        if (waiting.starting || !waiting.duel.myTurn) return
        _state.value = waiting.copy(starting = true, startFailed = false)
        viewModelScope.launch {
            try {
                begin(duels.start(code))
            } catch (e: AppError) {
                // Played on another phone, or the day ran out: show where the duel stands.
                if (e is AppError.Server && (e.code == ErrorCodes.DUEL_PART_DONE || e.code == ErrorCodes.DUEL_OVER)) load()
                else _state.value = waiting.copy(starting = false, startFailed = true)
            }
        }
    }

    fun startFailureShown() {
        _state.update { if (it is DuelUiState.Waiting) it.copy(startFailed = false) else it }
    }

    private fun begin(play: DuelPlay) {
        _state.value = DuelUiState.Playing(
            duel = play.duel,
            questions = play.questions,
            deadlineEpochMillis = play.deadlineEpochMillis,
            secondsLeft = secondsLeft(play.deadlineEpochMillis),
        )
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = secondsLeft(play.deadlineEpochMillis)
                updatePlaying { it.copy(secondsLeft = left) }
                if (left <= 0) {
                    timeUp()
                    break
                }
                delay(TICK_MILLIS)
            }
        }
    }

    // Counted from the server's deadline and clock, as in a round.
    private fun secondsLeft(deadlineEpochMillis: Long): Long {
        val millis = duels.millisUntil(deadlineEpochMillis)
        return if (millis <= 0) 0 else (millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    }

    /** Locks the tapped option as the answer to the question on screen. */
    fun answer(itemId: String) {
        val playing = _state.value as? DuelUiState.Playing ?: return
        if (playing.lockedItemId != null || playing.secondsLeft <= 0) return
        _state.value = playing.copy(lockedItemId = itemId, answerFailed = false)
        viewModelScope.launch {
            try {
                val duel = duels.answer(code, playing.question.id, listOf(itemId))
                if (duel.me.state == DuelSideState.DONE) {
                    timerJob?.cancel()
                    show(duel)
                } else {
                    updatePlaying { it.copy(duel = duel, lockedItemId = null) }
                }
            } catch (_: AppError) {
                updatePlaying { it.copy(lockedItemId = null, answerFailed = true) }
            }
        }
    }

    fun answerFailureShown() = updatePlaying { it.copy(answerFailed = false) }

    /** The server closes the part when its time is up; asking for the duel shows how it stands. */
    private suspend fun timeUp() {
        repeat(TIME_UP_TRIES) {
            delay(TIME_UP_WAIT_MILLIS)
            val duel = runCatching { duels.duel(code) }.getOrNull()
            if (duel != null && duel.me.state == DuelSideState.DONE) {
                show(duel)
                return
            }
        }
        load()
    }

    /** Challenges the same player again on the same topic. */
    fun rematch() {
        val over = _state.value as? DuelUiState.Over ?: return
        if (over.rematching) return
        _state.value = over.copy(rematching = true, rematchFailed = false)
        viewModelScope.launch {
            try {
                _rematch.value = duels.challenge(over.duel.opponent.userId, over.duel.levelNumber).code
            } catch (_: AppError) {
                _state.update { if (it is DuelUiState.Over) it.copy(rematching = false, rematchFailed = true) else it }
            }
        }
    }

    fun rematchFailureShown() {
        _state.update { if (it is DuelUiState.Over) it.copy(rematchFailed = false) else it }
    }

    private inline fun updatePlaying(change: (DuelUiState.Playing) -> DuelUiState.Playing) {
        _state.update { if (it is DuelUiState.Playing) change(it) else it }
    }

    private fun AppError.reason() = when {
        this is AppError.Offline -> DuelUiState.Failed.Reason.OFFLINE
        this is AppError.Server && code == ErrorCodes.DUEL_NOT_FOUND -> DuelUiState.Failed.Reason.GONE
        else -> DuelUiState.Failed.Reason.OTHER
    }

    private companion object {
        const val TICK_MILLIS = 250L
        const val MILLIS_PER_SECOND = 1000L
        const val TIME_UP_TRIES = 3

        // The server gives a late answer a few seconds of grace before it closes the part.
        const val TIME_UP_WAIT_MILLIS = 2500L
    }
}
