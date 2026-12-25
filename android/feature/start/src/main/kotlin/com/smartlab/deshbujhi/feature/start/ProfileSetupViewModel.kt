package com.smartlab.deshbujhi.feature.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.ProfileRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.AreaType
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.ProfileEdit
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What is known about the username in the field. */
enum class UsernameCheck {
    /** Too short, so nothing is said yet. */
    TOO_SHORT,
    CHECKING,
    FREE,
    TAKEN,

    /** The check could not reach the server. Saving still checks it. */
    UNKNOWN,
}

enum class ProfileProblem {
    OFFLINE,
    FAILED,

    /** The file could not be opened as a picture, or the server refused it. */
    PHOTO_UNUSABLE,

    /** The team removed a photo of this player not long ago. */
    PHOTO_BLOCKED,
    TOO_MANY_PHOTOS,
}

data class ProfileUiState(
    val loading: Boolean = true,
    /** True when a profile that was saved before is being changed. */
    val editing: Boolean = false,
    /** True when the account is kept safe by a Google sign-in. */
    val google: Boolean = false,
    val frame: String? = null,
    val avatar: String = DEFAULT_AVATAR,
    val name: String = "",
    val username: String = "",
    val usernameCheck: UsernameCheck = UsernameCheck.TOO_SHORT,
    val districts: List<District> = emptyList(),
    val districtId: Int? = null,
    val areaType: AreaType? = null,
    val uploadingPhoto: Boolean = false,
    val saving: Boolean = false,
    val problem: ProfileProblem? = null,
    val saved: Boolean = false,
    /** After saving: true when the reminder question has not been asked on this phone yet. */
    val askReminder: Boolean = false,
) {
    val canSave: Boolean
        get() = !loading && !saving && !uploadingPhoto && name.isNotBlank() &&
            (usernameCheck == UsernameCheck.FREE || usernameCheck == UsernameCheck.UNKNOWN)

    companion object {
        const val DEFAULT_AVATAR = "rafi"
        const val MAX_NAME_LENGTH = 40
        const val MIN_USERNAME_LENGTH = 3
        const val MAX_USERNAME_LENGTH = 20
    }
}

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val session: SessionRepository,
    private val profiles: ProfileRepository,
    private val settings: AppSettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private var usernameJob: Job? = null

    init {
        viewModelScope.launch {
            val player = session.player.value ?: runCatching { session.ensureSignedIn() }.getOrNull()
            _state.update {
                it.copy(
                    loading = false,
                    editing = player?.profileComplete == true,
                    google = player?.isGuest == false,
                    frame = player?.frame,
                    avatar = player?.let { p -> AvatarArt.of(p.avatar, seed = p.id).key } ?: it.avatar,
                    name = player?.displayName.orEmpty(),
                    username = player?.username.orEmpty(),
                    districtId = player?.districtId,
                    areaType = player?.areaType,
                )
            }
            checkUsername(_state.value.username)
        }
        loadDistricts()
    }

    /** Called again when the district list is opened and the first load had failed. */
    fun loadDistricts() {
        if (_state.value.districts.isNotEmpty()) return
        viewModelScope.launch {
            try {
                val districts = profiles.districts()
                _state.update { it.copy(districts = districts) }
            } catch (_: AppError) {
                // The district is optional; the list is tried again when it is opened.
            }
        }
    }

    fun pickAvatar(key: String) = _state.update { it.copy(avatar = key) }

    fun photoUnusable() = _state.update { it.copy(problem = ProfileProblem.PHOTO_UNUSABLE) }

    /** Uploads the cropped photo and picks it. Others see it once the profile is saved. */
    fun usePhoto(jpeg: ByteArray) {
        if (_state.value.uploadingPhoto) return
        _state.update { it.copy(uploadingPhoto = true) }
        viewModelScope.launch {
            try {
                val avatar = profiles.uploadPhoto(jpeg)
                _state.update { it.copy(uploadingPhoto = false, avatar = avatar) }
            } catch (e: AppError) {
                _state.update { it.copy(uploadingPhoto = false, problem = photoProblem(e)) }
            }
        }
    }

    private fun photoProblem(error: AppError): ProfileProblem = when {
        error is AppError.Offline -> ProfileProblem.OFFLINE
        error is AppError.Server && error.code == ErrorCodes.PHOTO_BLOCKED -> ProfileProblem.PHOTO_BLOCKED
        error is AppError.Server && error.code == ErrorCodes.TOO_MANY_PHOTOS -> ProfileProblem.TOO_MANY_PHOTOS
        else -> ProfileProblem.PHOTO_UNUSABLE
    }

    fun changeName(name: String) = _state.update { it.copy(name = name.take(ProfileUiState.MAX_NAME_LENGTH)) }

    /** Keeps only what a username may hold, so the field cannot show a name the server refuses. */
    fun changeUsername(typed: String) {
        val username = typed.lowercase()
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
            .take(ProfileUiState.MAX_USERNAME_LENGTH)
        if (username == _state.value.username) return
        _state.update { it.copy(username = username) }
        checkUsername(username)
    }

    fun pickDistrict(id: Int) = _state.update { it.copy(districtId = id) }

    /** Tapping the chosen kind again clears it; the answer is optional. */
    fun pickAreaType(type: AreaType) = _state.update { it.copy(areaType = type.takeIf { picked -> picked != it.areaType }) }

    fun problemShown() = _state.update { it.copy(problem = null) }

    fun save() {
        val form = _state.value
        if (!form.canSave) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                profiles.update(
                    ProfileEdit(
                        displayName = form.name.trim(),
                        username = form.username,
                        avatar = form.avatar,
                        districtId = form.districtId,
                        areaType = form.areaType,
                        completeSetup = true,
                    ),
                )
                val askReminder = !settings.reminder().asked
                _state.update { it.copy(saving = false, saved = true, askReminder = askReminder) }
            } catch (e: AppError) {
                _state.update {
                    when {
                        e is AppError.Server && e.code == ErrorCodes.USERNAME_TAKEN ->
                            it.copy(saving = false, usernameCheck = UsernameCheck.TAKEN)
                        e is AppError.Offline -> it.copy(saving = false, problem = ProfileProblem.OFFLINE)
                        else -> it.copy(saving = false, problem = ProfileProblem.FAILED)
                    }
                }
            }
        }
    }

    private fun checkUsername(username: String) {
        usernameJob?.cancel()
        if (username.length < ProfileUiState.MIN_USERNAME_LENGTH) {
            _state.update { it.copy(usernameCheck = UsernameCheck.TOO_SHORT) }
            return
        }
        _state.update { it.copy(usernameCheck = UsernameCheck.CHECKING) }
        usernameJob = viewModelScope.launch {
            // Wait for a pause in typing, so each letter does not cost a request.
            delay(TYPING_PAUSE_MILLIS)
            val check = try {
                if (profiles.isUsernameFree(username)) UsernameCheck.FREE else UsernameCheck.TAKEN
            } catch (_: AppError) {
                UsernameCheck.UNKNOWN
            }
            _state.update { it.copy(usernameCheck = check) }
        }
    }

    private companion object {
        const val TYPING_PAUSE_MILLIS = 400L
    }
}
