package com.smartlab.deshbujhi.feature.classroom

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BannerScene
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.QrCode
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassCard
import com.smartlab.deshbujhi.core.model.ClassCode
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ClassCodeUiState {
    data object Loading : ClassCodeUiState
    data class Failed(val offline: Boolean) : ClassCodeUiState
    data class Ready(val card: ClassCard) : ClassCodeUiState
}

/** Reads the class whose code a teacher wants to hand out. */
@HiltViewModel(assistedFactory = ClassCodeViewModel.Factory::class)
class ClassCodeViewModel @AssistedInject constructor(
    @Assisted private val classId: String,
    private val classes: ClassRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(classId: String): ClassCodeViewModel
    }

    private val _state = MutableStateFlow<ClassCodeUiState>(ClassCodeUiState.Loading)
    val state: StateFlow<ClassCodeUiState> = _state.asStateFlow()

    fun load() {
        _state.value = ClassCodeUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                ClassCodeUiState.Ready(classes.report(classId).card)
            } catch (e: AppError) {
                ClassCodeUiState.Failed(e is AppError.Offline)
            }
        }
    }
}

/**
 * The code of a class, as letters and as a QR code, to copy or share.
 * It is where a teacher lands after opening a class, and where "কোড ও QR" leads later.
 */
@Composable
fun ClassCodeRoute(
    classId: String,
    /** True right after the class was opened, when the screen also congratulates. */
    justCreated: Boolean,
    onBack: () -> Unit,
    onGoToClass: () -> Unit,
    viewModel: ClassCodeViewModel = hiltViewModel<ClassCodeViewModel, ClassCodeViewModel.Factory>(
        key = "class-code-$classId",
        creationCallback = { it.create(classId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val title = (state as? ClassCodeUiState.Ready)?.card?.name ?: stringResource(R.string.class_code_heading)
        DeshTopBar(title, onBack, stringResource(R.string.class_back))
        when (val s = state) {
            ClassCodeUiState.Loading -> LoadingScreen()
            is ClassCodeUiState.Failed -> FailedScreen(s.offline, onRetry = viewModel::load)
            is ClassCodeUiState.Ready -> Code(s.card, justCreated, onGoToClass)
        }
    }
}

@Composable
private fun Code(card: ClassCard, justCreated: Boolean, onGoToClass: () -> Unit) {
    val c = DeshTheme.colors
    val context = LocalContext.current
    val code = card.code.orEmpty()
    val link = ClassCode.link(code)
    val copied = stringResource(R.string.class_code_copied)
    val shareText = stringResource(R.string.class_code_share_text, card.name, code)
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) ShareSheet(Shareable.Invitation(link), shareText, onDismiss = { sharing = false })
    val shareTitle = stringResource(R.string.class_code_share)

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BannerScene(
                Modifier.fillMaxWidth().height(180.dp).clip(Radius.xl),
                palette = scenePalette(ScenePalette.Day),
                level = 1,
                pose = if (justCreated) MascotPose.Cheer else MascotPose.Point,
                poseSize = 120.dp,
            )
            Text(
                stringResource(if (justCreated) R.string.class_code_created else R.string.class_code_heading),
                style = DeshTheme.typography.headline,
                color = c.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.class_code_body),
                style = DeshTheme.typography.bodyLarge,
                color = c.textSecondary,
                textAlign = TextAlign.Center,
            )
            CodeBoxes(code)
            val qrShape = RoundedCornerShape(24.dp)
            Box(Modifier.background(c.surface, qrShape).padding(16.dp)) {
                QrCode(link, stringResource(R.string.class_code_qr), c.textPrimary, Modifier.size(140.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeshButton(
                    stringResource(R.string.class_code_copy),
                    {
                        context.copyText(code)
                        Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                    },
                    Modifier.weight(1f),
                    style = DeshButtonStyle.Neutral,
                )
                DeshButton(shareTitle, { sharing = true }, Modifier.weight(1f), style = DeshButtonStyle.Neutral)
            }
        }
        DeshButton(
            stringResource(R.string.class_code_go),
            onGoToClass,
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
        )
    }
}

private fun Context.copyText(text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(text, text))
}
