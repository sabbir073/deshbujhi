package com.smartlab.deshbujhi.feature.start

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.AppStatusRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.parseHexColor
import com.smartlab.deshbujhi.core.designsystem.onBrandMuted
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.StopState
import com.smartlab.deshbujhi.core.designsystem.scene.drawHill
import com.smartlab.deshbujhi.core.designsystem.scene.drawLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.drawPalm
import com.smartlab.deshbujhi.core.designsystem.scene.drawRouteStep
import com.smartlab.deshbujhi.core.designsystem.scene.drawSky
import com.smartlab.deshbujhi.core.designsystem.scene.drawStop
import com.smartlab.deshbujhi.core.designsystem.scene.drawTrees
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.model.SplashLook
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Long enough to read the name, short enough not to feel like waiting. */
private const val SPLASH_MILLIS = 1500L

data class SplashUiState(
    /** False until the phone has been asked for a saved opening screen; nothing but colour shows before that. */
    val ready: Boolean = false,
    /** The opening screen the team set in the admin, or null for the built-in one. */
    val custom: Pair<SplashLook, Bitmap>? = null,
    /** Null while the splash is showing; then whether the intro was already seen. */
    val onboarded: Boolean? = null,
)

@HiltViewModel
class SplashViewModel @Inject constructor(
    settings: AppSettingsRepository,
    appStatus: AppStatusRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SplashUiState())
    val state: StateFlow<SplashUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = SplashUiState(ready = true, custom = appStatus.savedSplash())
            val seen = settings.onboarded()
            delay(SPLASH_MILLIS)
            _state.value = _state.value.copy(onboarded = seen)
        }
    }
}

@Composable
fun SplashRoute(
    onDone: (onboarded: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.onboarded) { state.onboarded?.let(onDone) }
    LightStatusBarIcons()
    val custom = state.custom
    when {
        !state.ready -> Box(Modifier.fillMaxSize().background(SystemSplashColor))
        custom != null -> CustomSplash(custom.first, custom.second)
        else -> BuiltInSplash()
    }
}

/** The opening screen from the admin: its picture, darkened behind the name and the note. */
@Composable
private fun CustomSplash(look: SplashLook, picture: Bitmap) {
    val background = parseHexColor(look.background) ?: SystemSplashColor
    val shade = lerp(background, Color.Black, SHADE_DARKNESS)
    val english = LocalConfiguration.current.locales[0].language == "en"
    val line = if (english && look.lineEn.isNotBlank()) look.lineEn else look.lineBn
    Box(Modifier.fillMaxSize().background(background)) {
        Image(
            bitmap = remember(picture) { picture.asImageBitmap() },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to shade.copy(alpha = SHADE_ALPHA),
                    TOP_SHADE_END to shade.copy(alpha = 0f),
                    BOTTOM_SHADE_START to shade.copy(alpha = 0f),
                    1f to shade.copy(alpha = SHADE_ALPHA),
                ),
            ),
        )
        Column(
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 24.dp, end = 24.dp, top = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.start_app_name), style = DeshTheme.typography.timer, color = Color.White)
            if (line.isNotBlank()) {
                FittingText(line, DeshTheme.typography.headline, DeshTheme.colors.gold, textAlign = TextAlign.Center)
            }
        }
        IndependentNote()
    }
}

@Composable
private fun BuiltInSplash() {
    Box(Modifier.fillMaxSize()) {
        StartScene()
        Column(
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 24.dp, end = 24.dp, top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FittingText(
                stringResource(R.string.start_app_name),
                DeshTheme.typography.brand,
                Color.White,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.start_tagline),
                style = DeshTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
        IndependentNote()
    }
}

@Composable
private fun BoxScope.IndependentNote() {
    Text(
        text = stringResource(R.string.start_independent_note),
        style = DeshTheme.typography.labelSmall,
        color = DeshTheme.colors.onBrandMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    )
}

/** The sun behind the fort gate, with the doyel at the start of the route. Fills a whole screen. */
@Composable
internal fun StartScene() {
    val palette = scenePalette()
    val gate = rememberLandmark(FORT_GATE)
    val line = DeshTheme.colors.gold
    BoxWithConstraints(Modifier.fillMaxSize()) {
        SceneCanvas(Modifier.fillMaxSize()) {
            val horizon = sceneHeight * HORIZON
            val route = horizon + 32f
            drawSky(palette, Offset(206f, horizon - 180f), 120f)
            drawTrees(palette.farGround, horizon - 90f)
            drawTrees(palette.midGround, horizon - 72f, phase = 2)
            drawLandmark(gate, palette, 206f, horizon - 74f, 1.1f)
            drawHill(palette.nearGround, horizon)
            drawPalm(palette.nearGround, 30f, horizon + 6f, 1.5f)
            drawPalm(palette.nearGround, 392f, horizon + 6f, 1.25f, mirrored = true)
            drawRouteStep(line, route)
            drawStop(StopState.Done, Offset(60f, route + 36f), line, palette.nearGround)
            drawStop(StopState.Current, Offset(300f, route), line, palette.nearGround)
        }
        val unit = maxWidth / SCENE_WIDTH
        Mascot(
            MascotPose.Cheer,
            unit * 124,
            // The feet of the doyel stand on the stop.
            Modifier.offset(x = unit * (300 - 62), y = maxHeight * HORIZON + unit * (32 - 124)),
        )
    }
}

private const val FORT_GATE = 10
private const val HORIZON = 0.69f

/** The colour of Android's own splash, so the change to ours is not seen. */
private val SystemSplashColor = Color(0xFF4326E8)
private const val SHADE_DARKNESS = 0.55f
private const val SHADE_ALPHA = 0.85f
private const val TOP_SHADE_END = 0.4f
private const val BOTTOM_SHADE_START = 0.84f
