package com.smartlab.deshbujhi.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AnnouncementRepository
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.MapRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.FeelSettings
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.model.ThemeChoice
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** Null until the player has been read from the phone. */
    val player: Player? = null,
    val isGuest: Boolean = true,
    /** The Google address of the account; null for a guest. */
    val email: String? = null,
    val canSignIn: Boolean = false,
    val reminder: ReminderSettings? = null,
    val feel: FeelSettings = FeelSettings(),
    val signingOut: Boolean = false,
    /** True once the phone has been signed out and the app should start over. */
    val signedOut: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val session: SessionRepository,
    private val settings: AppSettingsRepository,
    private val announcements: AnnouncementRepository,
    private val maps: MapRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState(canSignIn = session.googleWebClientId.isNotBlank()))
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            session.player.collect { player ->
                _state.update { it.copy(player = player, isGuest = player?.isGuest ?: true, email = player?.email) }
            }
        }
        viewModelScope.launch {
            settings.feel.collect { feel -> _state.update { it.copy(feel = feel) } }
        }
    }

    /** The reminder can change on its own screen, so it is read again on every return. */
    fun refresh() {
        viewModelScope.launch {
            val reminder = settings.reminder()
            _state.update { it.copy(reminder = reminder) }
        }
    }

    fun setSound(on: Boolean) {
        viewModelScope.launch { settings.setSound(on) }
    }

    fun setHaptics(on: Boolean) {
        viewModelScope.launch { settings.setHaptics(on) }
    }

    fun setTheme(theme: ThemeChoice) {
        viewModelScope.launch { settings.setTheme(theme) }
    }

    fun signOut() {
        if (_state.value.signingOut) return
        _state.update { it.copy(signingOut = true) }
        viewModelScope.launch {
            session.signOut()
            announcements.forget()
            maps.forget()
            _state.update { it.copy(signingOut = false, signedOut = true) }
        }
    }
}

/** Hides most of the name of an address: ayesha.siddika@gmail.com becomes ayesha•••@gmail.com. */
internal fun maskEmail(email: String): String {
    val at = email.lastIndexOf('@')
    if (at <= 0) return email
    val name = email.substring(0, at)
    val shown = name.take(minOf(MASK_KEEPS, (name.length + 1) / 2))
    return shown + "•••" + email.substring(at)
}

private const val MASK_KEEPS = 6
