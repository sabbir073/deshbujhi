package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.drawLandscape
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette

/**
 * A small landscape for a card or a dialog: the sun in the middle, the landmark of [level]
 * when there is one, and the doyel in front. The caller sets the size and the corners.
 */
@Composable
fun BannerScene(
    modifier: Modifier = Modifier,
    palette: ScenePalette = scenePalette(),
    level: Int? = null,
    pose: MascotPose? = null,
    poseSize: Dp = 110.dp,
    /** The size of the sun with its rings, for a scene that breathes. Read while drawing. */
    sunScale: () -> Float = { 1f },
) {
    val landmark = rememberLandmark(level ?: 1)
    Box(modifier) {
        SceneCanvas(Modifier.fillMaxSize()) {
            val height = sceneHeight
            drawLandscape(
                palette = palette,
                sun = Offset(SCENE_WIDTH / 2, height * SUN_HEIGHT),
                sunRadius = (height * SUN_SIZE).coerceAtMost(SUN_MAX) * sunScale(),
                horizon = height - HILL_HEIGHT,
                landmark = landmark.takeIf { level != null },
                landmarkX = if (pose == null) SCENE_WIDTH / 2 else LANDMARK_X,
                landmarkScale = height / LANDMARK_FULL_HEIGHT,
                palmX = PALM_X,
                palmScale = height / PALM_FULL_HEIGHT,
            )
        }
        if (pose != null) Mascot(pose, poseSize, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
    }
}

private const val SUN_HEIGHT = 0.5f
private const val SUN_SIZE = 0.28f
private const val SUN_MAX = 110f
private const val HILL_HEIGHT = 26f
private const val LANDMARK_X = 96f
private const val LANDMARK_FULL_HEIGHT = 300f
private const val PALM_X = 368f
private const val PALM_FULL_HEIGHT = 230f
