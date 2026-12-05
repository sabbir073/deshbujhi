package com.smartlab.deshbujhi.feature.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassReport
import com.smartlab.deshbujhi.core.model.DuelLevel
import com.smartlab.deshbujhi.core.model.ErrorCodes
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TeacherClassUiState {
    data object Loading : TeacherClassUiState

    /** [gone]: the class was closed, or it is not this player's to run. */
    data class Failed(val offline: Boolean, val gone: Boolean = false) : TeacherClassUiState

    data class Ready(
        val report: ClassReport,
        /** The levels the class can be given; empty until they are loaded. */
        val levels: List<DuelLevel> = emptyList(),
        val busy: Boolean = false,
        val problem: ClassProblem? = null,
        /** True once the teacher has closed the class; the screen then leaves. */
        val closed: Boolean = false,
    ) : TeacherClassUiState
}

/** A class as its teacher runs it: how it is doing, its work, its students and its settings. */
@HiltViewModel(assistedFactory = TeacherClassViewModel.Factory::class)
class TeacherClassViewModel @AssistedInject constructor(
    @Assisted private val classId: String,
    private val classes: ClassRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(classId: String): TeacherClassViewModel
    }

    private val _state = MutableStateFlow<TeacherClassUiState>(TeacherClassUiState.Loading)
    val state: StateFlow<TeacherClassUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var levels: List<DuelLevel> = emptyList()

    init {
        viewModelScope.launch {
            // Without the levels the teacher simply cannot set new work until the next visit.
            val levels = try {
                classes.levels()
            } catch (_: AppError) {
                emptyList()
            }
            this@TeacherClassViewModel.levels = levels
            ready { it.copy(levels = levels) }
        }
    }

    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value !is TeacherClassUiState.Ready) _state.value = TeacherClassUiState.Loading
            reload()
        }
    }

    fun setShowBoard(show: Boolean) = change { classes.setShowBoard(classId, show) }

    fun setJoiningOpen(open: Boolean) = change { classes.setJoiningOpen(classId, open) }

    fun setNote(note: String) = change { classes.setNote(classId, note.trim().take(NOTE_MAX)) }

    fun resetCode() = change { classes.resetCode(classId) }

    /** Gives the class [levelNumber] to finish within [days] days. */
    fun setWork(levelNumber: Int, days: Int) = change {
        classes.setWork(classId, levelNumber, LocalDate.now().plusDays(days.toLong()))
    }

    fun removeStudent(userId: String) = change { classes.removeStudent(classId, userId) }

    fun close() {
        val ready = _state.value as? TeacherClassUiState.Ready ?: return
        if (ready.busy) return
        _state.value = ready.copy(busy = true, problem = null)
        viewModelScope.launch {
            try {
                classes.delete(classId)
                ready { it.copy(busy = false, closed = true) }
            } catch (e: AppError) {
                ready { it.copy(busy = false, problem = e.asClassProblem()) }
            }
        }
    }

    /** Makes one change and then reads the class again, so the screen shows what the server holds. */
    private fun change(action: suspend () -> Unit) {
        val ready = _state.value as? TeacherClassUiState.Ready ?: return
        if (ready.busy) return
        _state.value = ready.copy(busy = true, problem = null)
        viewModelScope.launch {
            try {
                action()
                reload()
            } catch (e: AppError) {
                ready { it.copy(busy = false, problem = e.asClassProblem()) }
            }
        }
    }

    private suspend fun reload() {
        try {
            _state.value = TeacherClassUiState.Ready(classes.report(classId), levels)
        } catch (e: AppError) {
            val gone = e is AppError.Server && e.code in GoneCodes
            when {
                gone -> _state.value = TeacherClassUiState.Failed(offline = false, gone = true)
                _state.value is TeacherClassUiState.Ready -> ready { it.copy(busy = false, problem = e.asClassProblem()) }
                else -> _state.value = TeacherClassUiState.Failed(e is AppError.Offline)
            }
        }
    }

    private fun ready(change: (TeacherClassUiState.Ready) -> TeacherClassUiState.Ready) {
        _state.update { if (it is TeacherClassUiState.Ready) change(it) else it }
    }

    companion object {
        const val NOTE_MAX = 200

        /** The days a teacher can give a class for its work. */
        val WorkDays = listOf(3, 7, 14)

        private val GoneCodes = setOf(ErrorCodes.CLASS_NOT_FOUND, ErrorCodes.NOT_CLASS_TEACHER)
    }
}
