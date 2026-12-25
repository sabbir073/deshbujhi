package com.smartlab.deshbujhi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AnnouncementsUiState {
    data object Loading : AnnouncementsUiState

    data class Failed(val offline: Boolean) : AnnouncementsUiState

    data class Ready(val all: List<Announcement>) : AnnouncementsUiState
}

/** The one message of the team the player has open. */
@HiltViewModel
class AnnouncementsViewModel @Inject constructor(
    private val announcements: AnnouncementRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<AnnouncementsUiState>(AnnouncementsUiState.Loading)
    val state: StateFlow<AnnouncementsUiState> = _state.asStateFlow()

    init {
        // Reading a message anywhere clears its dot here too.
        viewModelScope.launch {
            announcements.inbox.collect { inbox ->
                if (inbox != null) _state.value = AnnouncementsUiState.Ready(inbox.items)
            }
        }
        load()
    }

    fun load() {
        if (_state.value !is AnnouncementsUiState.Ready) _state.value = AnnouncementsUiState.Loading
        viewModelScope.launch {
            try {
                announcements.refresh()
            } catch (e: AppError) {
                // A list that is already on screen stays; it is only a little old.
                if (_state.value !is AnnouncementsUiState.Ready) {
                    _state.value = AnnouncementsUiState.Failed(offline = e is AppError.Offline)
                }
            }
        }
    }

    /** The message with this id, if the inbox holds it. */
    fun find(id: String): Announcement? = (_state.value as? AnnouncementsUiState.Ready)?.all?.firstOrNull { it.id == id }

    fun opened(id: String) {
        if (find(id)?.read != false) return
        viewModelScope.launch {
            try {
                announcements.markRead(id)
            } catch (_: AppError) {
                // The dot stays and the next visit tries again.
            }
        }
    }
}
