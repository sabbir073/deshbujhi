package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.DuelCalls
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

    /** Until both said yes, before the player's part, and after it while the other player has yet to play. */
    data class Waiting(
        val duel: Duel,
        /** An answer or a start is on its way to the server. */
        val busy: Boolean = false,
        val problem: Problem? = null,
    ) : DuelUiState {
        enum class Problem { START, OFFLINE, OTHER }
    }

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
class DuelViewModel internal constructor(
    private val code: String,
    /** The player said yes on the notification already. */
    private var acceptAtOnce: Boolean,
    private val duels: DuelCalls,
) : ViewModel() {

    @AssistedInject
    internal constructor(@Assisted code: String, @Assisted acceptAtOnce: Boolean, duels: DuelRepository) :
        this(code, acceptAtOnce, duels as DuelCalls)

    @AssistedFactory
    interface Factory {
        fun create(code: String, acceptAtOnce: Boolean): DuelViewModel
    }

    private val _state = MutableStateFlow<DuelUiState>(DuelUiState.Loading)
    val state: StateFlow<DuelUiState> = _state.asStateFlow()

    /** The code of the duel a rematch opened, until the screen has moved on to it. */
    private val _rematch = MutableStateFlow<String?>(null)
    val rematch: StateFlow<String?> = _rematch.asStateFlow()

    /** True once the player said no or took the duel back: there is nothing left to show. */
    private val _left = MutableStateFlow(false)
    val left: StateFlow<Boolean> = _left.asStateFlow()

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

    /** Looks again while the player waits for the other one to answer or to play. */
    fun refresh() {
        if (_state.value !is DuelUiState.Waiting) return
        viewModelScope.launch {
            try {
                val fresh = duels.duel(code)
                val waiting = _state.value as? DuelUiState.Waiting ?: return@launch
                if (!waiting.busy) show(fresh)
            } catch (_: AppError) {
                // What is on screen stays; the next look comes soon.
            }
        }
    }

    private suspend fun show(duel: Duel) {
        when {
            duel.state != DuelState.OPEN -> _state.value = DuelUiState.Over(duel)
            // The timer is running on the server, so the questions come back at once.
            duel.me.state == DuelSideState.PLAYING -> begin(duels.start(code))
            else -> {
                _state.value = DuelUiState.Waiting(duel)
                if (acceptAtOnce && duel.invited) accept()
                acceptAtOnce = false
            }
        }
    }

    /** Says yes to the invitation. After that both can play. */
    fun accept() = answerInvitation(allowed = { it.invited }) { show(duels.accept(code)) }

    /** The called player says no; the challenger takes the duel back. */
    fun decline() = answerInvitation(allowed = { it.invited || it.calling }) {
        duels.decline(code)
        _left.value = true
    }

    private fun answerInvitation(allowed: (Duel) -> Boolean, send: suspend () -> Unit) {
        val waiting = _state.value as? DuelUiState.Waiting ?: return
        if (waiting.busy || !allowed(waiting.duel)) return
        _state.value = waiting.copy(busy = true, problem = null)
        viewModelScope.launch {
            try {
                send()
            } catch (e: AppError) {
                when {
                    // The other player was faster, or the day ran out: show where the duel stands.
                    e is AppError.Server && e.code in MOVED_ON -> load()
                    e is AppError.Offline -> _state.value = waiting.copy(problem = DuelUiState.Waiting.Problem.OFFLINE)
                    else -> _state.value = waiting.copy(problem = DuelUiState.Waiting.Problem.OTHER)
                }
            }
        }
    }

    fun start() {
        val waiting = _state.value as? DuelUiState.Waiting ?: return
        if (waiting.busy || !waiting.duel.myTurn) return
        _state.value = waiting.copy(busy = true, problem = null)
        viewModelScope.launch {
            try {
                begin(duels.start(code))
            } catch (e: AppError) {
                // Played on another phone, not accepted yet, or the day ran out: show where the duel stands.
                if (e is AppError.Server && e.code in MOVED_ON) load()
                else _state.value = waiting.copy(busy = false, problem = DuelUiState.Waiting.Problem.START)
            }
        }
    }

    fun problemShown() {
        _state.update { if (it is DuelUiState.Waiting) it.copy(problem = null) else it }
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
        val MOVED_ON = setOf(
            ErrorCodes.DUEL_PART_DONE,
            ErrorCodes.DUEL_OVER,
            ErrorCodes.DUEL_NOT_ACCEPTED,
            ErrorCodes.DUEL_ALREADY_ACCEPTED,
            ErrorCodes.DUEL_NOT_YOURS_TO_ACCEPT,
        )
        const val TICK_MILLIS = 250L
        const val MILLIS_PER_SECOND = 1000L
        const val TIME_UP_TRIES = 3

        // The server gives a late answer a few seconds of grace before it closes the part.
        const val TIME_UP_WAIT_MILLIS = 2500L
    }
}
