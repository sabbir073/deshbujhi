package com.smartlab.deshbujhi.feature.start

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.clickable
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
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

    Box(Modifier.fillMaxSize().background(colors.canvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        // The buttons stand under the text, never over it, so on a short screen the text scrolls clear of them.
        Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth()) {
                DeshIconButton(DeshIcons.Close, stringResource(R.string.start_close), onClose)
            }
            PicturePanel(PanelTint.Gold, 300.dp, gap = 10.dp) {
                Row(
                    modifier = Modifier
                        .softShadow(Radius.full, raised = true)
                        .background(colors.surface, Radius.full)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(painterResource(DeshIcons.CheckCircleFilled), null, tint = colors.success, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.start_sign_in_progress, localDigits(state.level)),
                        style = DeshTheme.typography.labelMedium,
                        color = colors.textPrimary,
                    )
                }
                Mascot(MascotPose.Book, 170.dp)
            }
            HeadlineAndBody(
                headline = stringResource(R.string.start_sign_in_title),
                body = stringResource(R.string.start_sign_in_body),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DeshButton(
                text = stringResource(R.string.start_sign_in_google),
                onClick = onGoogle,
                modifier = Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Neutral,
                enabled = !state.busy && state.googleClientId.isNotBlank(),
                iconRes = DeshIcons.Google,
                tintIcon = false,
                contentColor = colors.textPrimary,
            )
            DeshButton(
                text = stringResource(R.string.start_sign_in_guest),
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Ghost,
            )
            Text(
                text = stringResource(R.string.start_sign_in_terms),
                style = DeshTheme.typography.caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LegalLink(stringResource(R.string.start_terms_link), onOpenTerms)
                LegalLink(stringResource(R.string.start_privacy_link), onOpenPrivacy)
            }
            Spacer(Modifier.size(0.dp))
        }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter))
    }
}

/** A text link under the buttons, tall enough for a finger. */
@Composable
private fun LegalLink(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = DeshTheme.typography.caption,
        color = DeshTheme.colors.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
    )
}
