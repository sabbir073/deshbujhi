package com.smartlab.deshbujhi.feature.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassRoom
import com.smartlab.deshbujhi.core.model.ErrorCodes
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface StudentClassUiState {
    data object Loading : StudentClassUiState

    /** [gone]: the teacher closed the class, or the player is no longer in it. */
    data class Failed(val offline: Boolean, val gone: Boolean = false) : StudentClassUiState

    data class Ready(
        val room: ClassRoom,
        val myId: String?,
        /** The level the player has reached; levels after it are still locked for them. */
        val myLevel: Int,
        val leaving: Boolean = false,
        val problem: ClassProblem? = null,
        /** True once the player is out of the class; the screen then leaves. */
        val left: Boolean = false,
    ) : StudentClassUiState {
        /** True when the class works on a level the player has not opened yet. */
        val workLocked: Boolean get() = (room.work?.levelNumber ?: 0) > myLevel
    }
}

/** The class a player studies in: its work, the teacher's note and the class board. */
@HiltViewModel(assistedFactory = StudentClassViewModel.Factory::class)
class StudentClassViewModel @AssistedInject constructor(
    @Assisted private val classId: String,
    private val classes: ClassRepository,
    private val session: SessionRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(classId: String): StudentClassViewModel
    }

    private val _state = MutableStateFlow<StudentClassUiState>(StudentClassUiState.Loading)
    val state: StateFlow<StudentClassUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Rounds are played on the screens above this one, so the class is read again on every return. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is StudentClassUiState.Ready) _state.value = StudentClassUiState.Loading
            try {
                val room = classes.room(classId)
                val me = session.player.value
                _state.value = StudentClassUiState.Ready(room, me?.id, me?.currentLevel ?: 1)
            } catch (e: AppError) {
                val gone = e is AppError.Server && e.code in GoneCodes
                when {
                    gone -> _state.value = StudentClassUiState.Failed(offline = false, gone = true)
                    // A class that is already shown stays; only a first load can fail the screen.
                    _state.value !is StudentClassUiState.Ready -> _state.value = StudentClassUiState.Failed(e is AppError.Offline)
                }
            }
        }
    }

    fun leave() {
        val ready = _state.value as? StudentClassUiState.Ready ?: return
        if (ready.leaving) return
        _state.value = ready.copy(leaving = true, problem = null)
        viewModelScope.launch {
            val ended = try {
                classes.leave(classId)
                ready.copy(left = true)
            } catch (e: AppError) {
                ready.copy(problem = e.asClassProblem())
            }
            _state.value = ended
        }
    }

    private companion object {
        val GoneCodes = setOf(ErrorCodes.CLASS_NOT_FOUND, ErrorCodes.NOT_IN_CLASS)
    }
}
