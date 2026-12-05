package com.smartlab.deshbujhi.feature.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.DuelLevel
import com.smartlab.deshbujhi.core.model.ErrorCodes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateClassUiState(
    val name: String = "",
    val school: String = "",
    /** The levels a class can start with; empty until they are loaded. */
    val levels: List<DuelLevel> = emptyList(),
    val chosen: Set<Int> = emptySet(),
    val showBoard: Boolean = true,
    val creating: Boolean = false,
    val problem: Problem? = null,
    /** The id of the class once it is open. */
    val createdId: String? = null,
) {
    enum class Problem { OFFLINE, LIMIT, OTHER }

    val canCreate: Boolean get() = name.trim().length >= NAME_MIN && !creating

    companion object {
        const val NAME_MIN = 2
        const val NAME_MAX = 40
        const val SCHOOL_MAX = 60
        const val LEVELS_MAX = 4
    }
}

/** The form a teacher fills in to open a class. */
@HiltViewModel
class CreateClassViewModel @Inject constructor(
    private val classes: ClassRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CreateClassUiState())
    val state: StateFlow<CreateClassUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Without the levels the class simply starts with no work; the teacher sets it later.
            val levels = try {
                classes.levels()
            } catch (_: AppError) {
                emptyList()
            }
            _state.update { it.copy(levels = levels) }
        }
    }

    fun setName(text: String) = _state.update { it.copy(name = text.take(CreateClassUiState.NAME_MAX), problem = null) }

    fun setSchool(text: String) = _state.update { it.copy(school = text.take(CreateClassUiState.SCHOOL_MAX), problem = null) }

    fun setShowBoard(show: Boolean) = _state.update { it.copy(showBoard = show) }

    fun toggleLevel(number: Int) = _state.update {
        val chosen = when {
            number in it.chosen -> it.chosen - number
            it.chosen.size < CreateClassUiState.LEVELS_MAX -> it.chosen + number
            else -> it.chosen
        }
        it.copy(chosen = chosen)
    }

    fun create() {
        val form = _state.value
        if (!form.canCreate) return
        _state.update { it.copy(creating = true, problem = null) }
        viewModelScope.launch {
            try {
                val card = classes.create(form.name.trim(), form.school.trim(), form.showBoard, form.chosen.sorted())
                _state.update { it.copy(creating = false, createdId = card.id) }
            } catch (e: AppError) {
                val problem = when {
                    e is AppError.Offline -> CreateClassUiState.Problem.OFFLINE
                    e is AppError.Server && e.code == ErrorCodes.CLASS_LIMIT -> CreateClassUiState.Problem.LIMIT
                    else -> CreateClassUiState.Problem.OTHER
                }
                _state.update { it.copy(creating = false, problem = problem) }
            }
        }
    }
}
