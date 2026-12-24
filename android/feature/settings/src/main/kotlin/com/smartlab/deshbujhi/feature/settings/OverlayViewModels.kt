package com.smartlab.deshbujhi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.data.AppStatusRepository
import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The message that opens by itself on the home screen, at most once for each time the app is opened. */
@HiltViewModel
class PopupViewModel @Inject constructor(
    private val announcements: AnnouncementRepository,
) : ViewModel() {

    private val _popup = MutableStateFlow<Announcement?>(null)
    val popup: StateFlow<Announcement?> = _popup.asStateFlow()

    /** Called when the home screen has a player to show messages to. */
    fun check() {
        viewModelScope.launch {
            try {
                _popup.value = announcements.takePopup() ?: return@launch
            } catch (_: AppError) {
                // No pop-up this time; the message waits in the inbox.
            }
        }
    }

    /** The player saw it, whichever button closed it, so it does not open again. */
    fun close() {
        val shown = _popup.value ?: return
        _popup.value = null
        viewModelScope.launch {
            try {
                announcements.markRead(shown.id)
            } catch (_: AppError) {
                // It may open once more on another day; that is better than an error here.
            }
        }
    }
}

/** What stands between the player and the app, if anything. */
sealed interface GateState {
    data object Open : GateState

    data object UpdateRequired : GateState

    data class Maintenance(val messageBn: String?, val messageEn: String?) : GateState
}

/** Asks the server whether this build is too old or the service is closed for maintenance. */
@HiltViewModel
class AppGateViewModel @Inject constructor(
    private val appStatus: AppStatusRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<GateState>(GateState.Open)
    val state: StateFlow<GateState> = _state.asStateFlow()

    private var lastCheckAt = 0L

    /** Checks again when the app comes back to the front, but not more often than every few minutes. */
    fun check(nowMillis: Long, force: Boolean = false) {
        if (!force && nowMillis - lastCheckAt < CHECK_EVERY_MILLIS) return
        lastCheckAt = nowMillis
        viewModelScope.launch {
            _state.value = try {
                val status = appStatus.status()
                when {
                    status.maintenance -> GateState.Maintenance(status.maintenanceMessageBn, status.maintenanceMessageEn)
                    status.minVersion > appStatus.appVersionCode -> GateState.UpdateRequired
                    else -> GateState.Open
                }
            } catch (_: AppError) {
                // A failed check never locks anyone out: the screens show their own "no internet".
                if (_state.value is GateState.Maintenance) _state.value else GateState.Open
            }
            if (_state.value == GateState.Open) appStatus.saveSplash()
        }
    }

    private companion object {
        const val CHECK_EVERY_MILLIS = 5 * 60 * 1000L
    }
}
