package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.data.SocialRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.PlayerCard
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState

    data class Failed(val offline: Boolean) : ProfileUiState

    data class Ready(val card: PlayerCard) : ProfileUiState
}

/** The player's own profile card. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val session: SessionRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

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
    }
}
