package com.smartlab.deshbujhi.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.HomeData
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.LightState
import com.smartlab.deshbujhi.core.model.Player
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How far the light of the player's district is. */
data class HomeLight(val district: District, val state: LightState)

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
        /** How much behind the bell the player has not seen. */
        val unread: Int = 0,
        /** Friend requests that wait for the player. */
        val waitingRequests: Int = 0,
        /** Null while the player has no district, or while it is unknown. */
        val light: HomeLight? = null,
        /** The number of a round of this level the player left while its time runs. */
        val runningRound: Int? = null,
    ) : HomeUiState {
        val canSignIn: Boolean get() = player.isGuest && googleClientId.isNotBlank()
    }

    /** No level is published yet. */
    data object NoLevels : HomeUiState

    data class Failed(val offline: Boolean) : HomeUiState
}

@HiltViewModel
class HomeViewModel internal constructor(private val source: HomeSource) : ViewModel() {

    @Inject
    internal constructor(source: ServerHomeSource) : this(source as HomeSource)

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** True while the opening screen has just loaded what is on screen. */
    private var fresh = false

    init {
        source.takePrepared()?.let {
            _state.value = stateOf(it, known = null)
            fresh = true
        }
        // The numbers follow the lists, wherever something is read or answered.
        viewModelScope.launch {
            combine(source.inbox, source.notices, source.waitingRequests) { _, _, _ -> }.collect {
                _state.update { if (it is HomeUiState.Ready) it.copy(unread = unread(), waitingRequests = source.waitingRequests.value) else it }
            }
        }
    }

    private fun unread(): Int = (source.inbox.value?.unread ?: 0) + (source.notices.value?.unread ?: 0)

    /** The whole minutes left of the round the player left, or null once its time is over. */
    fun minutesLeft(level: Int): Int? = source.runningMinutes(level)

    /** Loads the player and their level. Called every time the screen comes back into view. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (!fresh) loadHome()
            fresh = false
            if (_state.value is HomeUiState.Ready) {
                loadLight()
                // The bell and the shortcuts work without their numbers, so a failure here is silent.
                launch { quietly { source.refreshInbox() } }
                launch { quietly { source.refreshNotices() } }
                launch { quietly { source.refreshRequests() } }
            }
        }
    }

    private suspend fun loadHome() {
        // Keep showing the level while it refreshes after a round.
        if (_state.value !is HomeUiState.Ready) _state.value = HomeUiState.Loading
        val known = _state.value as? HomeUiState.Ready
        _state.value = try {
            stateOf(source.load(), known)
        } catch (e: AppError) {
            // Coming back to the app without a network is no reason to take the screen away.
            if (e is AppError.Offline && known != null) known else HomeUiState.Failed(offline = e is AppError.Offline)
        }
    }

    private fun stateOf(data: HomeData, known: HomeUiState.Ready?): HomeUiState {
        val level = data.level ?: return HomeUiState.NoLevels
        return HomeUiState.Ready(
            player = data.player,
            level = level,
            allLevelsPassed = data.allLevelsPassed,
            googleClientId = source.googleClientId,
            daily = data.daily,
            event = data.event,
            unread = unread(),
            waitingRequests = source.waitingRequests.value,
            light = known?.light,
            runningRound = source.runningRound(level.number),
        )
    }

    // Without its light the map card still opens the map.
    private suspend fun loadLight() {
        val light = try {
            source.light()
        } catch (_: AppError) {
            null
        }
        _state.update { if (it is HomeUiState.Ready) it.copy(light = light) else it }
    }

    private suspend fun quietly(refresh: suspend () -> Unit) {
        try {
            refresh()
        } catch (_: AppError) {
        }
    }
}
