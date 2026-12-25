package com.smartlab.deshbujhi.feature.start

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.smartlab.deshbujhi.core.data.HomeLoader
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Long enough to read the name, short enough not to feel like waiting. */
private const val SPLASH_MILLIS = 1500L

/** After this the app opens anyway, and home goes on loading by itself. */
private const val LONGEST_SPLASH_MILLIS = 8000L

/** The line moves this long to a new place, and is seen full before the app opens. */
private const val LINE_MILLIS = 450

data class SplashUiState(
    /** False until the phone has been asked for a saved opening screen; nothing but colour shows before that. */
    val ready: Boolean = false,
    /** The opening screen the team set in the admin, or null for the built-in one. */
    val custom: Pair<SplashLook, Bitmap>? = null,
    /** How much of the start is done, from 0 to 1. */
    val progress: Float = 0f,
    /** Null while the splash is showing; then whether the intro was already seen. */
    val onboarded: Boolean? = null,
)

@HiltViewModel
class SplashViewModel internal constructor(
    onboarded: suspend () -> Boolean,
    savedSplash: suspend () -> Pair<SplashLook, Bitmap>?,
    prepareHome: suspend (onProgress: (Float) -> Unit) -> Unit,
) : ViewModel() {

    @Inject
    constructor(settings: AppSettingsRepository, appStatus: AppStatusRepository, home: HomeLoader) :
        this(settings::onboarded, appStatus::savedSplash, home::prepare)

    private val _state = MutableStateFlow(SplashUiState())
    val state: StateFlow<SplashUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = SplashUiState(ready = true, custom = savedSplash())
            val shortest = launch { delay(SPLASH_MILLIS - LINE_MILLIS) }
            progressTo(STARTED)
            val seen = onboarded()
            // A new player sees the introduction first, and nothing is asked of the server before it.
            if (seen) withTimeoutOrNull(LONGEST_SPLASH_MILLIS) { prepareHome { progressTo(STARTED + (ALMOST - STARTED) * it) } }
            shortest.join()
            progressTo(1f)
            delay(LINE_MILLIS.toLong())
            _state.update { it.copy(onboarded = seen) }
        }
    }

    private fun progressTo(progress: Float) = _state.update { it.copy(progress = progress) }

    private companion object {
        const val STARTED = 0.12f
        const val ALMOST = 0.92f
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
        custom != null -> CustomSplash(custom.first, custom.second, state.progress)
        else -> BuiltInSplash(state.progress)
    }
}

/** The opening screen from the admin: its picture, darkened behind the name and the note. */
@Composable
private fun CustomSplash(look: SplashLook, picture: Bitmap, progress: Float) {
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
        SplashFoot(progress)
    }
}

@Composable
private fun BuiltInSplash(progress: Float) {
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
        SplashFoot(progress)
    }
}

/** The note that we are no government app, and under it the loading line at the very bottom. */
@Composable
private fun BoxScope.SplashFoot(progress: Float) {
    val filled by animateFloatAsState(progress, tween(LINE_MILLIS), label = "loading")
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.start_independent_note),
            style = DeshTheme.typography.labelSmall,
            color = DeshTheme.colors.onBrandMuted,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.start_loading),
            style = DeshTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
        )
        val gold = DeshTheme.colors.gold
        Canvas(Modifier.fillMaxWidth().height(3.dp).clip(Radius.full).background(Color.White.copy(alpha = 0.22f))) {
            drawRoundRect(gold, size = Size(size.width * filled, size.height), cornerRadius = CornerRadius(size.height / 2))
        }
    }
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
