package com.smartlab.deshbujhi.feature.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.MyClasses
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ClassesUiState {
    data object Loading : ClassesUiState
    data class Failed(val offline: Boolean) : ClassesUiState
    data class Ready(
        val classes: MyClasses,
        /** Only a signed-in player can open a class. */
        val isGuest: Boolean,
        val leaving: Boolean = false,
        val problem: ClassProblem? = null,
    ) : ClassesUiState {
        val canCreate: Boolean get() = classes.teaching.size < classes.maxTeaching
    }
}

/** The classes a player teaches and the one they study in. */
@HiltViewModel
class ClassesViewModel @Inject constructor(
    private val classes: ClassRepository,
    private val session: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ClassesUiState>(ClassesUiState.Loading)
    val state: StateFlow<ClassesUiState> = _state.asStateFlow()

    /** Classes change on the screens above this one, so they are read again on every return. */
    fun refresh() {
        if (_state.value is ClassesUiState.Failed) _state.value = ClassesUiState.Loading
        viewModelScope.launch {
            try {
                val mine = classes.mine()
                _state.value = ClassesUiState.Ready(mine, isGuest = session.player.value?.isGuest ?: true)
            } catch (e: AppError) {
                // A list that is already shown stays; only a first load can fail the screen.
                if (_state.value !is ClassesUiState.Ready) _state.value = ClassesUiState.Failed(e is AppError.Offline)
            }
        }
    }

    fun leave() {
        val ready = _state.value as? ClassesUiState.Ready ?: return
        val joined = ready.classes.joined ?: return
        if (ready.leaving) return
        _state.value = ready.copy(leaving = true, problem = null)
        viewModelScope.launch {
            try {
                classes.leave(joined.id)
                update { it.copy(classes = it.classes.copy(joined = null), leaving = false) }
            } catch (e: AppError) {
                update { it.copy(leaving = false, problem = e.asClassProblem()) }
            }
        }
    }

    private fun update(change: (ClassesUiState.Ready) -> ClassesUiState.Ready) {
        _state.update { if (it is ClassesUiState.Ready) change(it) else it }
    }
}
