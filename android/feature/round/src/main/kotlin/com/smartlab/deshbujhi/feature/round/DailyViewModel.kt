package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.DailyCalls
import com.smartlab.deshbujhi.core.data.DailyRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyAttempt
import com.smartlab.deshbujhi.core.model.DailyResult
import com.smartlab.deshbujhi.core.model.DailyState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.Question
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface DailyUiState {
    data object Loading : DailyUiState

    data class Failed(val reason: Reason) : DailyUiState {
        enum class Reason { OFFLINE, NOT_READY, OTHER }
    }

    /** The challenge has not been started today. */
    data class Intro(
        val daily: Daily,
        /** Whole minutes until the next challenge opens. */
        val minutesToNext: Long,
        val starting: Boolean = false,
        val startFailed: Boolean = false,
    ) : DailyUiState

    data class Playing(
        val attempt: DailyAttempt,
        val index: Int,
        val answers: AnswerSheet,
        val secondsLeft: Long,
        val submitting: Boolean = false,
        val submitFailed: Boolean = false,
        /** Handed in but not arrived: the answers go out as soon as that is possible. */
        val wait: SubmitWait? = null,
    ) : DailyUiState {
        /** Handed in or out of time: the answers stay as they are. */
        val locked: Boolean get() = submitting || wait != null || secondsLeft <= 0
        val question: Question get() = attempt.questions[index]
        val isLastQuestion: Boolean get() = index == attempt.questions.lastIndex
    }

    data class Done(val result: DailyResult, val player: Player?) : DailyUiState
}

/** The daily challenge from its intro to its result. The server keeps the time and the one try. */
@HiltViewModel
class DailyViewModel internal constructor(
    private val daily: DailyCalls,
    private val player: () -> Player?,
    private val refreshPlayer: suspend () -> Unit,
) : ViewModel() {

    @Inject
    constructor(daily: DailyRepository, session: SessionRepository) :
        this(daily, { session.player.value }, { session.refreshPlayer() })

    private val _state = MutableStateFlow<DailyUiState>(DailyUiState.Loading)
    val state: StateFlow<DailyUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var retryJob: Job? = null

    // Rises with every change, so an older sheet never replaces a newer one on the phone.
    private var answersSeq = 0

    init {
        load()
    }

    fun load() {
        timerJob?.cancel()
        retryJob?.cancel()
        _state.value = DailyUiState.Loading
        viewModelScope.launch {
            try {
                val today = daily.today()
                when (today.state) {
                    DailyState.READY -> _state.value = DailyUiState.Intro(
                        daily = today,
                        minutesToNext = daily.millisUntil(today.nextAtEpochMillis).coerceAtLeast(0) / MILLIS_PER_MINUTE,
                    )
                    // The timer is running on the server, so the questions come back at once.
                    DailyState.RUNNING -> resume()
                    DailyState.DONE -> showResult(daily.result())
                }
            } catch (e: AppError) {
                _state.value = DailyUiState.Failed(e.reason())
            }
        }
    }

    private suspend fun resume() {
        val attempt = try {
            daily.start()
        } catch (e: AppError.Server) {
            // Answers that waited on the phone went in on the way and closed the try.
            if (e.code != ErrorCodes.DAILY_DONE) throw e
            return showResult(daily.result())
        }
        begin(attempt)
    }

    fun start() {
        val intro = _state.value as? DailyUiState.Intro ?: return
        if (intro.starting) return
        _state.value = intro.copy(starting = true, startFailed = false)
        viewModelScope.launch {
            try {
                begin(daily.start())
            } catch (e: AppError) {
                // Played on another phone in the meantime: the result is all that is left.
                if (e is AppError.Server && e.code == ErrorCodes.DAILY_DONE) load()
                else _state.value = intro.copy(starting = false, startFailed = true)
            }
        }
    }

    fun startFailureShown() {
        _state.update { if (it is DailyUiState.Intro) it.copy(startFailed = false) else it }
    }

    private fun begin(attempt: DailyAttempt) {
        answersSeq = attempt.answersSeq
        // A try picked up again goes on at the first question without an answer.
        val open = attempt.questions.indexOfFirst { attempt.answers[it.id].isNullOrEmpty() }
        val index = if (open >= 0) open else attempt.questions.lastIndex
        _state.value = DailyUiState.Playing(attempt, index, answers = attempt.answers, secondsLeft = secondsLeft(attempt))
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = secondsLeft(attempt)
                updatePlaying { it.copy(secondsLeft = left) }
                if (left <= 0) {
                    submit()
                    break
                }
                delay(TICK_MILLIS)
            }
        }
    }

    // Counted from the server's deadline and clock, as in a round.
    private fun secondsLeft(attempt: DailyAttempt): Long {
        val millis = daily.millisUntil(attempt.deadlineEpochMillis)
        return if (millis <= 0) 0 else (millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    }

    fun selectOption(itemId: String) {
        val playing = _state.value as? DailyUiState.Playing ?: return
        if (playing.locked) return
        val answers = playing.answers + (playing.question.id to listOf(itemId))
        updatePlaying { it.copy(answers = answers) }
        // On the phone at once, so a closed app loses none.
        daily.keepAnswers(playing.attempt, ++answersSeq, answers)
    }

    /** Moves to the next question, and hands the answers in after the last one. */
    fun next() {
        val playing = _state.value as? DailyUiState.Playing ?: return
        if (playing.isLastQuestion) submit() else updatePlaying { it.copy(index = it.index + 1) }
    }

    fun submit() {
        val playing = _state.value as? DailyUiState.Playing ?: return
        if (playing.submitting) return
        retryJob?.cancel()
        _state.value = playing.copy(submitting = true, submitFailed = false)
        viewModelScope.launch {
            try {
                val seq = ++answersSeq
                val result = try {
                    tellingWait(daily.online(), onWait = { wait -> updatePlaying { it.copy(wait = wait) } }) {
                        daily.submit(playing.attempt, seq, playing.answers)
                    }
                } catch (e: AppError.Server) {
                    // The server closed the try when its time ran out.
                    if (e.code != ErrorCodes.DAILY_DONE) throw e
                    daily.result()
                }
                timerJob?.cancel()
                // The streak may have moved; a failure here only delays the refresh.
                try {
                    refreshPlayer()
                } catch (_: AppError) {
                }
                showResult(result)
            } catch (e: AppError) {
                when {
                    e is AppError.Offline -> waitForNetwork()
                    // The day has passed while the answers waited: what is there now is the next challenge.
                    e is AppError.Server && e.code == ErrorCodes.DAILY_NOT_STARTED -> load()
                    else -> updatePlaying { it.copy(submitting = false, submitFailed = true, wait = null) }
                }
            }
        }
    }

    /** Tries again every few seconds while the screen is open. After that the phone does it in the background. */
    private fun waitForNetwork() {
        updatePlaying { it.copy(submitting = false, wait = SubmitWait.NO_NETWORK) }
        retryJob = viewModelScope.launch {
            delay(RETRY_MILLIS)
            submit()
        }
    }

    fun submitFailureShown() = updatePlaying { it.copy(submitFailed = false) }

    private fun showResult(result: DailyResult) {
        _state.value = DailyUiState.Done(result, player())
    }

    private inline fun updatePlaying(change: (DailyUiState.Playing) -> DailyUiState.Playing) {
        _state.update { if (it is DailyUiState.Playing) change(it) else it }
    }

    private fun AppError.reason() = when {
        this is AppError.Offline -> DailyUiState.Failed.Reason.OFFLINE
        this is AppError.Server && code == ErrorCodes.DAILY_NOT_READY -> DailyUiState.Failed.Reason.NOT_READY
        else -> DailyUiState.Failed.Reason.OTHER
    }

    private companion object {
        const val TICK_MILLIS = 250L
        const val MILLIS_PER_SECOND = 1000L
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
