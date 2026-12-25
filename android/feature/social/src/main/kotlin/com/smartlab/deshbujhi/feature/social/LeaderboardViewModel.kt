package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.ProfileRepository
import com.smartlab.deshbujhi.core.data.SocialRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.Leaderboard
import com.smartlab.deshbujhi.core.model.LeaderboardScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface BoardState {
    data object Loading : BoardState

    data class Failed(val offline: Boolean) : BoardState

    data class Ready(val board: Leaderboard) : BoardState
}

data class LeaderboardUiState(
    val scope: LeaderboardScope = LeaderboardScope.WEEKLY,
    val board: BoardState = BoardState.Loading,
    /** For the district picker; empty until the picker is opened. */
    val districts: List<District> = emptyList(),
)

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val social: SocialRepository,
    private val profile: ProfileRepository,
    friends: FriendsRepository,
) : ViewModel() {

    /** Friend requests that wait for the player; the tab of the friends shows how many. */
    val waitingRequests: StateFlow<Int> = friends.waiting

    private val _state = MutableStateFlow(LeaderboardUiState())
    val state: StateFlow<LeaderboardUiState> = _state.asStateFlow()

    // The boards seen so far, shown at once when the player comes back to a tab.
    private val seen = mutableMapOf<LeaderboardScope, Leaderboard>()

    /** The district the player picked to look at; null shows their own. */
    private var pickedDistrictId: Int? = null
    private var loadJob: Job? = null

    /** Loads the board on screen again. Called every time the tab comes into view. */
    fun refresh() = load(_state.value.scope)

    fun select(scope: LeaderboardScope) {
        if (scope != _state.value.scope) load(scope)
    }

    fun pickDistrict(districtId: Int) {
        pickedDistrictId = districtId
        seen.remove(LeaderboardScope.DISTRICT)
        load(LeaderboardScope.DISTRICT)
    }

    fun loadDistricts() {
        if (_state.value.districts.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val districts = profile.districts()
                _state.update { it.copy(districts = districts) }
            } catch (_: AppError) {
                // The picker keeps its loading line; opening it again tries again.
            }
        }
    }

    private fun load(scope: LeaderboardScope) {
        loadJob?.cancel()
        _state.update { it.copy(scope = scope, board = seen[scope]?.let(BoardState::Ready) ?: BoardState.Loading) }
        // The friends view loads its own list.
        if (scope == LeaderboardScope.FRIENDS) return
        loadJob = viewModelScope.launch {
            val loaded = try {
                val districtId = pickedDistrictId.takeIf { scope == LeaderboardScope.DISTRICT }
                BoardState.Ready(social.leaderboard(scope, districtId).also { seen[scope] = it })
            } catch (e: AppError) {
                // An old board is better than an error over it.
                seen[scope]?.let(BoardState::Ready) ?: BoardState.Failed(offline = e is AppError.Offline)
            }
            _state.update { it.copy(board = loaded) }
        }
    }
}
