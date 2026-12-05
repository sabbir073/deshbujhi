package com.smartlab.deshbujhi.feature.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Long enough to read the name, short enough not to feel like waiting. */
private const val SPLASH_MILLIS = 1100L

@HiltViewModel
class SplashViewModel @Inject constructor(settings: AppSettingsRepository) : ViewModel() {

    /** Null while the splash is showing; then whether the intro was already seen. */
    private val _onboarded = MutableStateFlow<Boolean?>(null)
    val onboarded: StateFlow<Boolean?> = _onboarded.asStateFlow()

    init {
        viewModelScope.launch {
            val seen = settings.onboarded()
            delay(SPLASH_MILLIS)
            _onboarded.value = seen
        }
    }
}

@Composable
fun SplashRoute(
    onDone: (onboarded: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val onboarded by viewModel.onboarded.collectAsStateWithLifecycle()
    LaunchedEffect(onboarded) { onboarded?.let(onDone) }
    SplashScreen()
}

@Composable
private fun SplashScreen() {
    val white = Color.White
    Box(Modifier.fillMaxSize().background(HeroBrush)) {
        DecoCircle(Modifier.align(Alignment.TopEnd).offset(x = 90.dp, y = (-60).dp), 300)
        DecoCircle(Modifier.align(Alignment.BottomStart).offset(x = (-110).dp, y = 70.dp), 340)

        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(MascotPose.Wave, 190.dp)
            Text(
                text = stringResource(R.string.start_app_name),
                style = DeshTheme.typography.display.copy(fontSize = 54.sp, lineHeight = 64.sp),
                color = white,
            )
            Text(
                text = stringResource(R.string.start_tagline),
                style = DeshTheme.typography.bodyLarge,
                color = white.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = stringResource(R.string.start_independent_note),
            style = DeshTheme.typography.caption,
            color = white.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 24.dp),
        )
    }
}

@Composable
private fun DecoCircle(modifier: Modifier, sizeDp: Int) {
    Box(modifier.size(sizeDp.dp).background(Color.White.copy(alpha = 0.06f), CircleShape))
}
