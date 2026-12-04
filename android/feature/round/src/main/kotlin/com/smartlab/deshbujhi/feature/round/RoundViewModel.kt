package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.PairSide
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.model.RoundOpening
import com.smartlab.deshbujhi.core.model.answeredCount
import com.smartlab.deshbujhi.core.model.moveStep
import com.smartlab.deshbujhi.core.model.pair
import com.smartlab.deshbujhi.core.model.pairedWith
import com.smartlab.deshbujhi.core.model.unpair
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

sealed interface RoundUiState {
    data object Loading : RoundUiState

    data class Failed(val reason: Reason) : RoundUiState {
        enum class Reason { OFFLINE, ANOTHER_ROUND_RUNNING, OTHER }
    }

    data class Playing(
        val attempt: RoundAttempt,
        val index: Int,
        val answers: AnswerSheet,
        val secondsLeft: Long,
        /** The left item of a match question that waits for its partner. */
        val pendingMatchItem: String? = null,
        val submitting: Boolean = false,
        val submitFailed: Boolean = false,
        val timeUp: Boolean = false,
    ) : RoundUiState {
        val question: Question get() = attempt.questions[index]
        val isLastQuestion: Boolean get() = index == attempt.questions.lastIndex
        val answeredCount: Int get() = answers.answeredCount(attempt.questions)
        val unansweredCount: Int get() = attempt.questions.size - answeredCount
        val lastMinute: Boolean get() = secondsLeft in 1..LAST_MINUTE_SECONDS
    }

    /** The round is marked; the result screen takes over. */
    data class Finished(val attemptId: String) : RoundUiState

    companion object {
        const val LAST_MINUTE_SECONDS = 60L
    }
}

@HiltViewModel(assistedFactory = RoundViewModel.Factory::class)
class RoundViewModel @AssistedInject constructor(
    @Assisted("level") private val levelNumber: Int,
    @Assisted("round") private val roundNumber: Int,
    @Assisted private val launchId: String,
    private val play: PlayRepository,
    private val session: SessionRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("level") levelNumber: Int,
            @Assisted("round") roundNumber: Int,
            launchId: String,
        ): RoundViewModel
    }

    private val _state = MutableStateFlow<RoundUiState>(RoundUiState.Loading)
    val state: StateFlow<RoundUiState> = _state.asStateFlow()

    // Rises with every change, so the server never lets an older sheet replace a newer one.
    private var answersSeq = 0
    private var saveJob: Job? = null
    private var timerJob: Job? = null

    init {
        open()
    }

    fun open() {
        _state.value = RoundUiState.Loading
        viewModelScope.launch {
            try {
                when (val opening = play.openRound(levelNumber, roundNumber, launchId)) {
                    is RoundOpening.Finished -> _state.value = RoundUiState.Finished(opening.attemptId)
                    is RoundOpening.Running -> begin(opening.attempt)
                }
            } catch (e: AppError) {
                _state.value = RoundUiState.Failed(
                    when {
                        e is AppError.Offline -> RoundUiState.Failed.Reason.OFFLINE
                        e is AppError.Server && e.code == ErrorCodes.ATTEMPT_IN_PROGRESS ->
                            RoundUiState.Failed.Reason.ANOTHER_ROUND_RUNNING
                        else -> RoundUiState.Failed.Reason.OTHER
                    },
                )
            }
        }
    }

    private fun begin(attempt: RoundAttempt) {
        answersSeq = attempt.answersSeq
        _state.value = RoundUiState.Playing(
            attempt = attempt,
            index = 0,
            answers = attempt.answers,
            secondsLeft = secondsLeft(attempt),
        )
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = secondsLeft(attempt)
                updatePlaying { it.copy(secondsLeft = left) }
                if (left <= 0) {
                    updatePlaying { it.copy(timeUp = true) }
                    submit()
                    break
                }
                delay(TICK_MILLIS)
            }
        }
    }

    // Counted from the server's deadline and clock, so pausing the app or
    // changing the phone's time cannot stretch the round.
    private fun secondsLeft(attempt: RoundAttempt): Long {
        val millis = play.millisUntil(attempt.deadlineEpochMillis)
        return if (millis <= 0) 0 else (millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    }

    fun goTo(index: Int) {
        updatePlaying { state ->
            if (index !in state.attempt.questions.indices || index == state.index) return@updatePlaying state
            state.withOrderKept().copy(index = index, pendingMatchItem = null)
        }
        scheduleSave()
    }

    fun next() = playing()?.let { goTo(it.index + 1) }

    fun previous() = playing()?.let { goTo(it.index - 1) }

    /** Picks an option of a single-choice question. Picking another one replaces it. */
    fun selectOption(itemId: String) = answer { state ->
        state.answers + (state.question.id to listOf(itemId))
    }

    /** Moves a step of an ordering question up or down. */
    fun moveOrderStep(from: Int, to: Int) = answer { state ->
        val current = state.answers[state.question.id] ?: state.question.items.map { it.id }
        state.answers + (state.question.id to moveStep(current, from, to))
    }

    /**
     * A tap on a match item. A paired item is released; a free left item waits for
     * its partner; a free right item completes the pair with the waiting left item.
     */
    fun tapMatchItem(itemId: String) {
        val state = playing() ?: return
        val question = state.question
        val item = question.items.firstOrNull { it.id == itemId } ?: return
        val selected = state.answers[question.id].orEmpty()

        when {
            pairedWith(selected, itemId) != null -> {
                answer { it.answers + (question.id to unpair(selected, itemId)) }
                updatePlaying { it.copy(pendingMatchItem = null) }
            }
            item.side == PairSide.LEFT -> updatePlaying {
                it.copy(pendingMatchItem = itemId.takeIf { id -> id != it.pendingMatchItem })
            }
            state.pendingMatchItem != null -> {
                val left = state.pendingMatchItem
                answer { it.answers + (question.id to pair(selected, left, itemId)) }
                updatePlaying { it.copy(pendingMatchItem = null) }
            }
        }
    }

    private fun answer(change: (RoundUiState.Playing) -> AnswerSheet) {
        updatePlaying { state ->
            if (state.submitting || state.timeUp) state else state.copy(answers = change(state))
        }
        scheduleSave()
    }

    // Every change is sent after a short pause, so a burst of taps is one request.
    // A failed save is not shown: the next change or the submit carries the whole sheet again.
    private fun scheduleSave() {
        val state = playing() ?: return
        if (state.answers == lastSaved || state.submitting || state.timeUp) return
        val seq = ++answersSeq
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DELAY_MILLIS)
            try {
                play.saveAnswers(state.attempt.id, seq, state.answers)
                lastSaved = state.answers
            } catch (e: AppError.Server) {
                // The round was closed on the server, for example by its timer.
                if (e.code == ErrorCodes.ATTEMPT_SUBMITTED || e.code == ErrorCodes.DEADLINE_PASSED) submit()
            } catch (_: AppError) {
            }
        }
    }

    private var lastSaved: AnswerSheet? = null

    fun submit() {
        val state = (playing() ?: return).withOrderKept()
        if (state.submitting) return
        saveJob?.cancel()
        _state.value = state.copy(submitting = true, submitFailed = false)
        viewModelScope.launch {
            try {
                play.submit(state.attempt.id, ++answersSeq, state.answers)
                timerJob?.cancel()
                // XP, coins and streak changed; a failure here only delays the refresh.
                runCatching { session.refreshPlayer() }
                _state.value = RoundUiState.Finished(state.attempt.id)
            } catch (e: AppError) {
                updatePlaying { it.copy(submitting = false, submitFailed = true) }
            }
        }
    }

    fun submitFailureShown() = updatePlaying { it.copy(submitFailed = false) }

    private fun playing(): RoundUiState.Playing? = _state.value as? RoundUiState.Playing

    private inline fun updatePlaying(change: (RoundUiState.Playing) -> RoundUiState.Playing) {
        _state.update { if (it is RoundUiState.Playing) change(it) else it }
    }

    private companion object {
        const val TICK_MILLIS = 250L
        const val MILLIS_PER_SECOND = 1000L
        const val SAVE_DELAY_MILLIS = 600L
    }
}

/**
 * An ordering question the player looked at and left as shown counts as answered
 * in that order. Without this, an order that is already right could never be given.
 */
private fun RoundUiState.Playing.withOrderKept(): RoundUiState.Playing {
    val q = question
    if (q.type != QuestionType.ORDER || answers.containsKey(q.id)) return this
    return copy(answers = answers + (q.id to q.items.map { it.id }))
}
