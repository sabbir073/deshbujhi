package com.smartlab.deshbujhi.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.data.DailyRepository
import com.smartlab.deshbujhi.core.data.EventRepository
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Player
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Ready(
        val player: Player,
        val level: Level,
        /** True when the player has passed every published level and sees the last one. */
        val allLevelsPassed: Boolean = false,
        /** Blank when this build cannot offer Google sign-in. */
        val googleClientId: String = "",
        /** Today's challenge, or null while it is unknown or not ready. */
        val daily: Daily? = null,
        /** The national-day event that runs today. It dresses the whole screen in its colours. */
        val event: Event? = null,
        /** True when the inbox behind the bell holds a message the player has not opened. */
        val unreadMessages: Boolean = false,
    ) : HomeUiState {
        val canSignIn: Boolean get() = player.isGuest && googleClientId.isNotBlank()
    }

    /** No level is published yet. */
    data object NoLevels : HomeUiState

    data class Failed(val offline: Boolean) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val session: SessionRepository,
    private val play: PlayRepository,
    private val dailyChallenge: DailyRepository,
    private val events: EventRepository,
    private val announcements: AnnouncementRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        // The dot on the bell follows the inbox, wherever a message gets read.
        viewModelScope.launch {
            announcements.inbox.collect { inbox ->
                _state.update { if (it is HomeUiState.Ready) it.copy(unreadMessages = (inbox?.unread ?: 0) > 0) else it }
            }
        }
    }

    /** Loads the player and their level. Called every time the screen comes back into view. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            // Keep showing the level while it refreshes after a round.
            if (_state.value !is HomeUiState.Ready) _state.value = HomeUiState.Loading
            // The challenge card stays as it was until its fresh state arrives.
            val known = _state.value as? HomeUiState.Ready
            _state.value = try {
                when (val loaded = loadLevel(session.ensureSignedIn())) {
                    is HomeUiState.Ready -> loaded.copy(
                        daily = known?.daily,
                        event = known?.event,
                        unreadMessages = (announcements.inbox.value?.unread ?: 0) > 0,
                    )
                    else -> loaded
                }
            } catch (e: AppError) {
                HomeUiState.Failed(offline = e is AppError.Offline)
            }
            if (_state.value is HomeUiState.Ready) {
                loadEvent()
                loadDaily()
                loadInbox()
            }
        }
    }

    // The home screen works without the challenge, so a failure only hides its card.
    private suspend fun loadDaily() {
        val today = try {
            dailyChallenge.today()
        } catch (_: AppError) {
            null
        }
        _state.update { if (it is HomeUiState.Ready) it.copy(daily = today) else it }
    }

    // The bell works without its dot, so a failure here is silent.
    private suspend fun loadInbox() {
        try {
            announcements.refresh()
        } catch (_: AppError) {
        }
    }

    // An event is an extra: without it the screen keeps its everyday look.
    private suspend fun loadEvent() {
        val current = try {
            events.current()
        } catch (_: AppError) {
            null
        }
        _state.update { if (it is HomeUiState.Ready) it.copy(event = current) else it }
    }

    private suspend fun loadLevel(player: Player): HomeUiState =
        try {
            HomeUiState.Ready(player, play.level(player.currentLevel), googleClientId = session.googleWebClientId)
        } catch (e: AppError.Server) {
            when {
                e.code != ErrorCodes.LEVEL_COMING_SOON -> throw e
                player.currentLevel <= 1 -> HomeUiState.NoLevels
                else -> HomeUiState.Ready(
                    player = player,
                    level = play.level(player.currentLevel - 1),
                    allLevelsPassed = true,
                    googleClientId = session.googleWebClientId,
                )
            }
        }
}
