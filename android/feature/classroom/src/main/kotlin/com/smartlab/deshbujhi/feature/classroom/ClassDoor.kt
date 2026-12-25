package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.MyClasses
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Where the door of a class leads. */
enum class ClassSide { LOOKING, TEACHER, STUDENT, GONE, OFFLINE, FAILED }

internal fun MyClasses.sideOf(classId: String): ClassSide = when {
    teaching.any { it.id == classId } -> ClassSide.TEACHER
    joined?.id == classId -> ClassSide.STUDENT
    else -> ClassSide.GONE
}

/** A notification names a class only; whether the player teaches it or studies in it is asked here. */
@HiltViewModel
class ClassDoorViewModel @Inject constructor(private val classes: ClassRepository) : ViewModel() {
    private val _side = MutableStateFlow(ClassSide.LOOKING)
    val side: StateFlow<ClassSide> = _side.asStateFlow()

    fun look(classId: String) {
        _side.value = ClassSide.LOOKING
        viewModelScope.launch {
            _side.value = try {
                classes.mine().sideOf(classId)
            } catch (e: AppError) {
                if (e is AppError.Offline) ClassSide.OFFLINE else ClassSide.FAILED
            }
        }
    }
}

/** The way into a class from a notification. It gives way to the class at once. */
@Composable
fun ClassDoorRoute(
    classId: String,
    onBack: () -> Unit,
    onTeacher: () -> Unit,
    onStudent: () -> Unit,
    viewModel: ClassDoorViewModel = hiltViewModel(),
) {
    val side by viewModel.side.collectAsStateWithLifecycle()
    LaunchedEffect(classId) { viewModel.look(classId) }
    LaunchedEffect(side) {
        if (side == ClassSide.TEACHER) onTeacher()
        if (side == ClassSide.STUDENT) onStudent()
    }
    Column(Modifier.fillMaxSize().background(DeshTheme.colors.canvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        DeshTopBar(stringResource(R.string.class_title), onBack, stringResource(R.string.class_back))
        when (side) {
            ClassSide.GONE -> ClassGone(onBack)
            ClassSide.OFFLINE, ClassSide.FAILED -> FailedScreen(side == ClassSide.OFFLINE, onRetry = { viewModel.look(classId) })
            else -> LoadingScreen()
        }
    }
}
