package com.smartlab.deshbujhi.feature.start

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.paleSkyText
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why a Google sign-in did not finish. Shown once. */
enum class SignInProblem { NO_ACCOUNT, OFFLINE, FAILED }

data class SignInUiState(
    val level: Int = 1,
    /** Blank when this build cannot offer Google sign-in. */
    val googleClientId: String = "",
    val busy: Boolean = false,
    val problem: SignInProblem? = null,
    /** Set when the sign-in worked: whether the player's profile form is already filled in. */
    val signedInProfileComplete: Boolean? = null,
)

@HiltViewModel
class SignInViewModel @Inject constructor(private val session: SessionRepository) : ViewModel() {

    private val _state = MutableStateFlow(
        SignInUiState(level = session.player.value?.currentLevel ?: 1, googleClientId = session.googleWebClientId),
    )
    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    /** Called with the ID token once Google has shown its account picker. */
    fun signInWithGoogle(idToken: String) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                session.signInWithGoogle(idToken)
                val complete = session.player.value?.profileComplete ?: false
                _state.update { it.copy(busy = false, signedInProfileComplete = complete) }
            } catch (e: AppError) {
                val problem = if (e is AppError.Offline) SignInProblem.OFFLINE else SignInProblem.FAILED
                _state.update { it.copy(busy = false, problem = problem) }
            }
        }
    }

    /** Google could not give a token: the phone has no account, or something else went wrong. */
    fun googleUnavailable(noAccount: Boolean) {
        _state.update { it.copy(problem = if (noAccount) SignInProblem.NO_ACCOUNT else SignInProblem.FAILED) }
    }

    fun problemShown() {
        _state.update { it.copy(problem = null) }
    }
}

@Composable
fun SignInRoute(
    onClose: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSignedIn: (profileComplete: Boolean) -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.signedInProfileComplete) { state.signedInProfileComplete?.let(onSignedIn) }

    SignInScreen(
        state = state,
        onClose = onClose,
        onOpenTerms = onOpenTerms,
        onOpenPrivacy = onOpenPrivacy,
        onGoogle = {
            val host = activity ?: return@SignInScreen
            scope.launch {
                when (val answer = askGoogleForIdToken(host, state.googleClientId)) {
                    is GoogleAnswer.Token -> viewModel.signInWithGoogle(answer.idToken)
                    GoogleAnswer.Cancelled -> Unit
                    GoogleAnswer.NoAccount -> viewModel.googleUnavailable(noAccount = true)
                    GoogleAnswer.Failed -> viewModel.googleUnavailable(noAccount = false)
                }
            }
        },
        onProblemShown = viewModel::problemShown,
    )
}

@Composable
private fun SignInScreen(
    state: SignInUiState,
    onClose: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onGoogle: () -> Unit,
    onProblemShown: () -> Unit,
) {
    val colors = DeshTheme.colors
    val snackbar = remember { SnackbarHostState() }
    val problemText = state.problem?.let { problem ->
        stringResource(
            when (problem) {
                SignInProblem.NO_ACCOUNT -> R.string.start_sign_in_no_account
                SignInProblem.OFFLINE -> R.string.start_offline
                SignInProblem.FAILED -> R.string.start_sign_in_failed
            },
        )
    }
    LaunchedEffect(problemText) {
        if (problemText != null) {
            snackbar.showSnackbar(problemText)
            onProblemShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        ScenePage(
            sheetTop = 500.dp,
            scene = {
                LandscapeScene(
                    level = state.level,
                    palette = scenePalette(ScenePalette.Dawn),
                    sunX = 206f,
                    sunAbove = 210f,
                    sunRadius = 120f,
                    landmarkX = 210f,
                    landmarkScale = 0.9f,
                    palmX = 386f,
                    ground = 56f,
                    pose = MascotPose.Cheer,
                    poseSize = 116.dp,
                    poseAlignment = Alignment.BottomStart,
                )
            },
            header = {
                Column {
                    DeshTopBar("", onClose, stringResource(R.string.start_close), close = true, contentColor = paleSkyText)
                    FittingText(
                        stringResource(R.string.start_sign_in_progress, localDigits(state.level)),
                        style = DeshTheme.typography.display,
                        color = paleSkyText,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    )
                }
            },
            footer = {
                // Google asks for its own logo on a plain light or dark button.
                DeshButton(
                    text = stringResource(R.string.start_sign_in_google),
                    onClick = onGoogle,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy && state.googleClientId.isNotBlank(),
                    iconRes = DeshIcons.Google,
                    tintIcon = false,
                    containerColor = if (colors.isDark) Color.White else Ink,
                    contentColor = if (colors.isDark) Ink else Color.White,
                )
                DeshButton(
                    text = stringResource(R.string.start_sign_in_guest),
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Neutral,
                )
                Text(
                    text = stringResource(R.string.start_sign_in_terms),
                    style = DeshTheme.typography.caption,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegalLink(stringResource(R.string.start_terms_link), onOpenTerms)
                    LegalLink(stringResource(R.string.start_privacy_link), onOpenPrivacy)
                }
            },
        ) {
            HeadlineAndBody(
                headline = stringResource(R.string.start_sign_in_title),
                body = stringResource(R.string.start_sign_in_body),
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }
}

/** A text link under the buttons, tall enough for a finger. */
@Composable
private fun LegalLink(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = DeshTheme.typography.caption,
        color = DeshTheme.colors.textBrand,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
    )
}
