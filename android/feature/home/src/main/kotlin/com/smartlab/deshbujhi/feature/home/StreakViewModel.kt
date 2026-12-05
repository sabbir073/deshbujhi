package com.smartlab.deshbujhi.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.StreakRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.model.StreakCalendar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface StreakUiState {
    data object Loading : StreakUiState

    data class Failed(val offline: Boolean) : StreakUiState

    data class Ready(val calendar: StreakCalendar, val reminder: ReminderSettings) : StreakUiState
}

@HiltViewModel
class StreakViewModel @Inject constructor(
    private val streak: StreakRepository,
    private val settings: AppSettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<StreakUiState>(StreakUiState.Loading)
    val state: StateFlow<StreakUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Called every time the screen comes into view: the shop and the reminder screen change what it shows. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            val shown = _state.value as? StreakUiState.Ready
            if (shown == null) _state.value = StreakUiState.Loading
            _state.value = try {
                StreakUiState.Ready(streak.calendar(), settings.reminder())
            } catch (e: AppError) {
                // What is on screen stays there; only the reminder is read again, from this phone.
                shown?.copy(reminder = settings.reminder()) ?: StreakUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }
}
