package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.EventCalls
import com.smartlab.deshbujhi.core.data.EventRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.EventResult
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.RoundAttempt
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

sealed interface EventUiState {
    data object Loading : EventUiState

    data class Failed(val reason: Reason) : EventUiState {
        enum class Reason { OFFLINE, NO_EVENT, OTHER }
    }

    /** The event's own page: what it is, how long it runs, the badge and the leaderboard. */
    data class Page(
        val event: Event,
        val player: Player?,
        /** Whole minutes until the event closes. */
        val minutesLeft: Long,
        val starting: Boolean = false,
        val startFailed: Boolean = false,
    ) : EventUiState

    /** The round screen is reused for the event quiz. */
    data class Playing(val event: Event, val round: RoundUiState.Playing) : EventUiState

    data class Done(val event: Event, val result: EventResult, val player: Player?) : EventUiState
}

/** A national-day event from its page to the result of its quiz. The server keeps the time and the scores. */
@HiltViewModel
class EventViewModel internal constructor(
    private val events: EventCalls,
    private val player: () -> Player?,
    private val refreshPlayer: suspend () -> Unit,
) : ViewModel() {

    @Inject
    constructor(events: EventRepository, session: SessionRepository) :
        this(events, { session.player.value }, { session.refreshPlayer() })

    private val _state = MutableStateFlow<EventUiState>(EventUiState.Loading)
    val state: StateFlow<EventUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var retryJob: Job? = null

    // Rises with every change, so an older sheet never replaces a newer one on the phone.
    private var answersSeq = 0

    init {
        load()
    }

    /** Shows the event page with fresh numbers. Also the way back from a result. */
    fun load() {
        timerJob?.cancel()
        retryJob?.cancel()
        _state.value = EventUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val event = events.current()
                if (event == null) {
                    EventUiState.Failed(EventUiState.Failed.Reason.NO_EVENT)
                } else {
                    EventUiState.Page(event, player(), minutesLeft(event))
                }
            } catch (e: AppError) {
                EventUiState.Failed(e.reason())
            }
            countDown()
        }
    }

    // The page shows days, hours and minutes, so one look at the clock a few times a minute is enough.
    private fun countDown() {
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(COUNTDOWN_TICK_MILLIS)
                _state.update { if (it is EventUiState.Page) it.copy(minutesLeft = minutesLeft(it.event)) else it }
            }
        }
    }

    private fun minutesLeft(event: Event): Long =
        events.millisUntil(event.endsAtEpochMillis).coerceAtLeast(0) / MILLIS_PER_MINUTE

    fun start() {
        val page = _state.value as? EventUiState.Page ?: return
        if (page.starting) return
        _state.value = page.copy(starting = true, startFailed = false)
        viewModelScope.launch {
            try {
                begin(page.event, events.start())
            } catch (e: AppError) {
                // The event closed while its page was open.
                if (e is AppError.Server && e.code == ErrorCodes.NO_EVENT) {
                    _state.value = EventUiState.Failed(EventUiState.Failed.Reason.NO_EVENT)
                } else {
                    _state.value = page.copy(starting = false, startFailed = true)
                }
            }
        }
    }

    fun startFailureShown() {
        _state.update { if (it is EventUiState.Page) it.copy(startFailed = false) else it }
    }

    private fun begin(event: Event, attempt: RoundAttempt) {
        answersSeq = attempt.answersSeq
        _state.value = EventUiState.Playing(
            event = event,
            round = RoundUiState.Playing(attempt, index = 0, answers = attempt.answers, secondsLeft = secondsLeft(attempt)),
        )
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = secondsLeft(attempt)
                change { it.copy(secondsLeft = left) }
                if (left <= 0) {
                    change { it.copy(timeUp = true) }
                    submit()
                    break
                }
                delay(TICK_MILLIS)
            }
        }
    }

    // Counted from the server's deadline and clock, as in a round.
    private fun secondsLeft(attempt: RoundAttempt): Long {
        val millis = events.millisUntil(attempt.deadlineEpochMillis)
        return if (millis <= 0) 0 else (millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    }

    fun goTo(index: Int) = answer { it.movedTo(index) }

    fun next() = answer { it.movedTo(it.index + 1) }

    fun previous() = answer { it.movedTo(it.index - 1) }

    fun selectOption(itemId: String) = answer { it.withOption(itemId) }

    fun moveOrderStep(from: Int, to: Int) = answer { it.withStepMoved(from, to) }

    fun tapMatchItem(itemId: String) = answer { it.withMatchTap(itemId) }

    /** A move that may change the answers. They are on the phone at once, so a closed app loses none. */
    private fun answer(move: (RoundUiState.Playing) -> RoundUiState.Playing) {
        val before = (_state.value as? EventUiState.Playing)?.round ?: return
        val after = move(before)
        change { after }
        if (after.answers != before.answers) events.keepAnswers(after.attempt, ++answersSeq, after.answers)
    }

    fun submit() {
        val playing = _state.value as? EventUiState.Playing ?: return
        val round = playing.round.withOrderKept()
        if (round.submitting) return
        retryJob?.cancel()
        _state.value = playing.copy(round = round.copy(submitting = true, submitFailed = false))
        viewModelScope.launch {
            try {
                val seq = ++answersSeq
                val result = tellingWait(events.online(), onWait = { wait -> change { it.copy(wait = wait) } }) {
                    events.submit(round.attempt, seq, round.answers)
                }
                timerJob?.cancel()
                // The streak may have moved; a failure here only delays the refresh.
                try {
                    refreshPlayer()
                } catch (_: AppError) {
                }
                _state.value = EventUiState.Done(playing.event, result, player())
            } catch (e: AppError) {
                when {
                    e is AppError.Offline -> waitForNetwork()
                    // The try is gone, closed on another phone or with the event: back to the page.
                    e is AppError.Server && e.code == ErrorCodes.EVENT_NOT_STARTED -> load()
                    else -> change { it.copy(submitting = false, submitFailed = true, wait = null) }
                }
            }
        }
    }

    /** Tries again every few seconds while the screen is open. After that the phone does it in the background. */
    private fun waitForNetwork() {
        change { it.copy(submitting = false, wait = SubmitWait.NO_NETWORK) }
        retryJob = viewModelScope.launch {
            delay(RETRY_MILLIS)
            submit()
        }
    }

    fun submitFailureShown() = change { it.copy(submitFailed = false) }

    private inline fun change(move: (RoundUiState.Playing) -> RoundUiState.Playing) {
        _state.update { if (it is EventUiState.Playing) it.copy(round = move(it.round)) else it }
    }

    private fun AppError.reason() = when (this) {
        is AppError.Offline -> EventUiState.Failed.Reason.OFFLINE
        else -> EventUiState.Failed.Reason.OTHER
    }

    private companion object {
        const val TICK_MILLIS = 250L
        const val COUNTDOWN_TICK_MILLIS = 15_000L
        const val MILLIS_PER_SECOND = 1000L
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
