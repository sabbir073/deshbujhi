package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.CollectionRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.data.SocialRepository
import com.smartlab.deshbujhi.core.data.StreakRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.Leaderboard
import com.smartlab.deshbujhi.core.model.LeaderboardScope
import com.smartlab.deshbujhi.core.model.PlayerCard
import com.smartlab.deshbujhi.core.model.StreakCalendar
import com.smartlab.deshbujhi.core.model.WonComment
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState

    data class Failed(val offline: Boolean) : ProfileUiState

    data class Ready(val card: PlayerCard) : ProfileUiState
}

/** What the own profile shows besides the card. Each part is left out when it cannot be loaded. */
data class ProfileExtras(
    val board: Leaderboard? = null,
    val postcards: List<WonComment> = emptyList(),
    val badges: List<Badge> = emptyList(),
    val calendar: StreakCalendar? = null,
)

/** The player's own profile card. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val session: SessionRepository,
    private val social: SocialRepository,
    private val collection: CollectionRepository,
    private val streak: StreakRepository,
    private val friends: FriendsRepository,
) : ViewModel() {

    /** Friend requests that wait for the player. */
    val waitingRequests: StateFlow<Int> = friends.waiting

    private val _state = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _extras = MutableStateFlow(ProfileExtras())
    val extras: StateFlow<ProfileExtras> = _extras.asStateFlow()

    private var loadJob: Job? = null

    /** Loads the card again. Called every time the tab comes into view. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            // Keep showing the card while it refreshes after a round or an edit.
            if (_state.value !is ProfileUiState.Ready) _state.value = ProfileUiState.Loading
            _state.value = try {
                val me = session.player.value ?: session.ensureSignedIn()
                ProfileUiState.Ready(social.player(me.id))
            } catch (e: AppError) {
                (_state.value as? ProfileUiState.Ready) ?: ProfileUiState.Failed(offline = e is AppError.Offline)
            }
        }
        viewModelScope.launch { orNull { friends.friends() } }
        viewModelScope.launch {
            val board = async { orNull { social.leaderboard(LeaderboardScope.WEEKLY) } }
            val postcards = async { orNull { collection.commentCards() } }
            val badges = async { orNull { collection.badges().items.filter { it.earned }.sortedByDescending { it.earnedAtEpochMillis } } }
            val calendar = async { orNull { streak.calendar() } }
            val old = _extras.value
            _extras.value = ProfileExtras(
                board = board.await() ?: old.board,
                postcards = postcards.await()?.sortedByDescending { it.passedAtEpochMillis } ?: old.postcards,
                badges = badges.await() ?: old.badges,
                calendar = calendar.await() ?: old.calendar,
            )
        }
    }

    private suspend fun <T> orNull(load: suspend () -> T): T? = try {
        load()
    } catch (_: AppError) {
        null
    }
}
