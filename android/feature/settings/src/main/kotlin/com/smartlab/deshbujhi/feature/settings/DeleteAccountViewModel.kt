package com.smartlab.deshbujhi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.data.MapRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeleteAccountUiState(
    /** A guest cannot sign in again, so a guest's account cannot come back. */
    val isGuest: Boolean,
    val typed: String = "",
    val deleting: Boolean = false,
    val problem: Problem? = null,
    val deleted: Boolean = false,
) {
    enum class Problem { OFFLINE, OTHER }
}

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val session: SessionRepository,
    private val announcements: AnnouncementRepository,
    private val maps: MapRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DeleteAccountUiState(isGuest = session.player.value?.isGuest ?: true))
    val state: StateFlow<DeleteAccountUiState> = _state.asStateFlow()

    fun type(text: String) = _state.update { it.copy(typed = text.take(MAX_TYPED), problem = null) }

    fun delete() {
        if (_state.value.deleting) return
        _state.update { it.copy(deleting = true, problem = null) }
        viewModelScope.launch {
            try {
                session.deleteAccount()
                announcements.forget()
                maps.forget()
                _state.update { it.copy(deleting = false, deleted = true) }
            } catch (e: AppError) {
                val problem = if (e is AppError.Offline) DeleteAccountUiState.Problem.OFFLINE else DeleteAccountUiState.Problem.OTHER
                _state.update { it.copy(deleting = false, problem = problem) }
            }
        }
    }

    private companion object {
        const val MAX_TYPED = 16
    }
}
