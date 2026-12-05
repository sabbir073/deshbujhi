package com.smartlab.deshbujhi.feature.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassCard
import com.smartlab.deshbujhi.core.model.ClassCode
import com.smartlab.deshbujhi.core.model.ErrorCodes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the student is told when a code does not lead into a class. */
enum class JoinNotice { NOT_FOUND, CLOSED, FULL, OWN, ALREADY, SCAN_FAILED, OFFLINE, OTHER }

data class JoinClassUiState(
    val code: String = "",
    /** The class behind the code, shown so the student can check it is the right one. */
    val preview: ClassCard? = null,
    val checking: Boolean = false,
    val joining: Boolean = false,
    val notice: JoinNotice? = null,
    /** The id of the class once the student is in. */
    val joinedId: String? = null,
) {
    val canJoin: Boolean get() = preview != null && !joining
}

/** A student types or scans the code of a class, checks the class and joins it. */
@HiltViewModel
class JoinClassViewModel @Inject constructor(
    private val classes: ClassRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(JoinClassUiState())
    val state: StateFlow<JoinClassUiState> = _state.asStateFlow()

    private var lookup: Job? = null

    fun type(text: String) {
        val code = ClassCode.clean(text)
        if (code == _state.value.code) return
        lookup?.cancel()
        _state.update { it.copy(code = code, preview = null, checking = false, notice = null) }
        if (code.length == ClassCode.LENGTH) look(code)
    }

    /** [text] is what the scanner read: a class link or a bare code. */
    fun scanned(text: String) {
        val code = ClassCode.parse(text)
        if (code == null) scanFailed() else type(code)
    }

    fun scanFailed() = _state.update { it.copy(notice = JoinNotice.SCAN_FAILED) }

    private fun look(code: String) {
        _state.update { it.copy(checking = true) }
        lookup = viewModelScope.launch {
            try {
                val card = classes.preview(code)
                _state.update { it.copy(preview = card, checking = false) }
            } catch (e: AppError) {
                _state.update { it.copy(checking = false, notice = e.asJoinNotice()) }
            }
        }
    }

    fun join() {
        val form = _state.value
        if (!form.canJoin) return
        _state.update { it.copy(joining = true, notice = null) }
        viewModelScope.launch {
            try {
                val card = classes.join(form.code)
                _state.update { it.copy(joining = false, joinedId = card.id) }
            } catch (e: AppError) {
                _state.update { it.copy(joining = false, notice = e.asJoinNotice()) }
            }
        }
    }
}

private fun AppError.asJoinNotice(): JoinNotice = when (this) {
    is AppError.Offline -> JoinNotice.OFFLINE
    is AppError.Server -> when (code) {
        ErrorCodes.CLASS_NOT_FOUND -> JoinNotice.NOT_FOUND
        ErrorCodes.CLASS_CLOSED -> JoinNotice.CLOSED
        ErrorCodes.CLASS_FULL -> JoinNotice.FULL
        ErrorCodes.CLASS_OWN -> JoinNotice.OWN
        ErrorCodes.ALREADY_IN_CLASS -> JoinNotice.ALREADY
        else -> JoinNotice.OTHER
    }
    else -> JoinNotice.OTHER
}
