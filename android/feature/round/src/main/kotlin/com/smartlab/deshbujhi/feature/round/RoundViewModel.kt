package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.RoundCalls
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.model.RoundOpening
import com.smartlab.deshbujhi.core.model.answeredCount
import com.smartlab.deshbujhi.core.notifications.OutsideClock
import com.smartlab.deshbujhi.core.notifications.RoundTimer
import com.smartlab.deshbujhi.core.notifications.RunningRound
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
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
        /** Handed in but not arrived: the answers are locked and go out as soon as that is possible. */
        val wait: SubmitWait? = null,
        val timeUp: Boolean = false,
        /** False for a practice, which has no timer and nothing to lose by leaving. */
        val timed: Boolean = true,
        /** The line above the question count; the level and round when left out. */
        val heading: String? = null,
    ) : RoundUiState {
        val waitingForNetwork: Boolean get() = wait == SubmitWait.NO_NETWORK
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
class RoundViewModel internal constructor(
    private val levelNumber: Int,
    private val roundNumber: Int,
    private val launchId: String,
    private val play: RoundCalls,
    private val outsideClock: OutsideClock,
    timerSetting: Flow<Boolean>,
    private val saveTimerSetting: suspend (Boolean) -> Unit,
    private val refreshPlayer: suspend () -> Unit,
) : ViewModel() {

    @AssistedInject
    constructor(
        @Assisted("level") levelNumber: Int,
        @Assisted("round") roundNumber: Int,
        @Assisted launchId: String,
        play: PlayRepository,
        session: SessionRepository,
        settings: AppSettingsRepository,
        outsideClock: RoundTimer,
    ) : this(
        levelNumber, roundNumber, launchId, play, outsideClock,
        timerSetting = settings.lockScreenTimer,
        saveTimerSetting = { settings.setLockScreenTimer(it) },
        refreshPlayer = { session.refreshPlayer() },
    )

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

    /** Whether the time is shown outside the app while the round runs. */
    val lockScreenTimer: StateFlow<Boolean> = timerSetting.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setLockScreenTimer(on: Boolean) {
        viewModelScope.launch { saveTimerSetting(on) }
    }

    // Rises with every change, so the server never lets an older sheet replace a newer one.
    private var answersSeq = 0
    private var saveJob: Job? = null
    private var timerJob: Job? = null
    private var retryJob: Job? = null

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
        lastSaved = attempt.answers
        _state.value = RoundUiState.Playing(
            attempt = attempt,
            index = 0,
            answers = attempt.answers,
            secondsLeft = secondsLeft(attempt),
        )
        tellOutsideClock()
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
        updatePlaying { it.movedTo(index) }
        scheduleSave()
    }

    fun next() = playing()?.let { goTo(it.index + 1) }

    fun previous() = playing()?.let { goTo(it.index - 1) }

    fun selectOption(itemId: String) = answer { it.withOption(itemId) }

    fun moveOrderStep(from: Int, to: Int) = answer { it.withStepMoved(from, to) }

    fun tapMatchItem(itemId: String) = answer { it.withMatchTap(itemId) }

    private fun answer(change: (RoundUiState.Playing) -> RoundUiState.Playing) {
        val before = playing() ?: return
        if (before.locked) return
        updatePlaying(change)
        tellOutsideClock()
        scheduleSave()
    }

    private fun tellOutsideClock() {
        val state = playing() ?: return
        outsideClock.running(
            RunningRound(
                attemptId = state.attempt.id,
                link = AppLink.Round(levelNumber, roundNumber, launchId),
                answered = state.answeredCount,
                questions = state.attempt.questions.size,
                endsAtMillis = System.currentTimeMillis() + play.millisUntil(state.attempt.deadlineEpochMillis),
            ),
        )
    }

    // Every change is sent after a short pause, so a burst of taps is one request.
    // A failed save is not shown: the sheet waits on the phone, and the next change or the submit
    // carries the whole of it again.
    private fun scheduleSave() {
        val state = playing() ?: return
        if (state.answers == lastSaved || state.locked) return
        val seq = ++answersSeq
        // On the phone at once; the server hears of it a moment later.
        play.keepAnswers(state.attempt.id, seq, state.answers)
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

    /** The answers the server has. */
    private var lastSaved: AnswerSheet = emptyMap()

    override fun onCleared() {
        val state = playing() ?: return
        // A round handed in already sees to itself.
        if (state.answers != lastSaved && !state.submitting && state.wait == null) play.sendKeptLater()
    }

    fun submit() {
        val state = (playing() ?: return).withOrderKept()
        if (state.submitting) return
        saveJob?.cancel()
        retryJob?.cancel()
        _state.value = state.copy(submitting = true, submitFailed = false)
        viewModelScope.launch {
            try {
                val seq = ++answersSeq
                tellingWait(play.online(), onWait = { wait -> updatePlaying { it.copy(wait = wait) } }) {
                    play.submit(state.attempt.id, seq, state.answers)
                }
                timerJob?.cancel()
                outsideClock.finished(timeUp = state.timeUp)
                // XP, coins and streak changed; a failure here only delays the refresh.
                try {
                    refreshPlayer()
                } catch (_: AppError) {
                }
                _state.value = RoundUiState.Finished(state.attempt.id)
            } catch (e: AppError) {
                if (e is AppError.Offline) waitForNetwork() else updatePlaying { it.copy(submitting = false, submitFailed = true, wait = null) }
            }
        }
    }

    /** Tries again every few seconds while the screen is open. After that the phone does it in the background. */
    private fun waitForNetwork() {
        outsideClock.finished(timeUp = false)
        updatePlaying { it.copy(submitting = false, wait = SubmitWait.NO_NETWORK) }
        retryJob = viewModelScope.launch {
            delay(RETRY_MILLIS)
            submit()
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
