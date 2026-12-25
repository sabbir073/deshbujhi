package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.smartlab.deshbujhi.core.designsystem.CappedFontScale
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.drawLandscape
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette

/** How far the scene runs on under the round corners of the sheet. */
val SHEET_OVERLAP = 40.dp

/** The least the sheet may show of itself before the scene gives way on a short phone. */
private const val SCENE_MAX_SHARE = 0.62f

/**
 * A page of design version 2: a scene at the top that runs under the status bar, and a sheet with
 * round corners over its lower edge. Scene and sheet scroll together, [footer] stays in place.
 *
 * [sheetTop] is where the sheet starts on the 915dp high frame of the design; on a shorter phone
 * the scene gets lower, so the first things on the sheet stay in view.
 */
@Composable
fun ScenePage(
    sheetTop: Dp,
    scene: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable BoxScope.() -> Unit = {},
    darkHeader: Boolean = true,
    /** The colour behind the text of the header when it is the same in both themes. Decides in place of [darkHeader]. */
    headerShade: Color? = null,
    sheetPadding: PaddingValues = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
    spacing: Dp = 12.dp,
    /** The most of the page the scene may take, for a page that is mostly scene. */
    maxShare: Float = SCENE_MAX_SHARE,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    sheet: @Composable ColumnScope.() -> Unit,
) {
    val canvas = DeshTheme.colors.canvas
    when {
        headerShade != null -> StatusBarIcons(light = headerShade.luminance() < MIDDLE_LIGHT)
        darkHeader -> LightStatusBarIcons()
    }
    Column(modifier.fillMaxSize().background(canvas)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val top = minOf(sheetTop, maxHeight * maxShare).coerceAtLeast(minOf(sheetTop, MIN_SCENE))
            val pageHeight = maxHeight
            val scroll = rememberScrollState()
            Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Box(Modifier.fillMaxWidth().height(top + SHEET_OVERLAP), content = scene)
                // The scene has a fixed height, so its words grow only as far as they fit.
                CappedFontScale {
                    Box(
                        Modifier.fillMaxWidth().height(top).windowInsetsPadding(WindowInsets.statusBars),
                        content = header,
                    )
                }
                Column {
                    Spacer(Modifier.height(top))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = pageHeight - top)
                            .clip(Radius.sheet)
                            .background(canvas)
                            .padding(sheetPadding),
                        verticalArrangement = Arrangement.spacedBy(spacing),
                        content = sheet,
                    )
                }
            }
            StatusBarShade(headerShade ?: if (darkHeader) DeshTheme.colors.hero else canvas) { scroll.value }
        }
        if (footer != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = footer,
            )
        }
    }
}

private val MIN_SCENE = 260.dp

/** From here on dark icons can be read better than white ones. */
private const val MIDDLE_LIGHT = 0.18f

/** Keeps the clock and the icons of the phone readable once the page has scrolled under them. */
@Composable
private fun StatusBarShade(color: Color, scrolled: () -> Int) {
    Spacer(
        Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).drawBehind {
            drawRect(color, alpha = (scrolled() / SHADE_AFTER.toPx()).coerceIn(0f, 1f))
        },
    )
}

private val SHADE_AFTER = 32.dp

/**
 * The scene of an ordinary page: the sun over the trees, the landmark of [level] on a hill, a palm,
 * and the doyel. Positions are in the units of the design, counted from where the sheet starts.
 */
@Composable
fun BoxScope.LandscapeScene(
    level: Int?,
    palette: ScenePalette = scenePalette(),
    sunX: Float = 292f,
    sunAbove: Float = 170f,
    sunRadius: Float = 88f,
    landmarkX: Float = 118f,
    landmarkScale: Float = 0.8f,
    palmX: Float? = 34f,
    ground: Float = 46f,
    pose: MascotPose? = null,
    poseSize: Dp = 116.dp,
    poseAlignment: Alignment = Alignment.BottomEnd,
    poseModifier: Modifier = Modifier,
    /** How far the sun still is under its place, for a sunrise. Read while drawing. */
    sunBelow: () -> Float = { 0f },
) {
    val landmark = rememberLandmark(level ?: 1)
    SceneCanvas(Modifier.fillMaxSize()) {
        val sheetTop = sceneHeight - SHEET_OVERLAP.toPx() * 412f / size.width
        drawLandscape(
            palette = palette,
            sun = Offset(sunX, sheetTop - sunAbove + sunBelow()),
            sunRadius = sunRadius,
            horizon = sheetTop - ground,
            landmark = landmark.takeIf { level != null },
            landmarkX = landmarkX,
            landmarkScale = landmarkScale,
            palmX = palmX,
        )
    }
    if (pose != null) {
        Mascot(
            pose,
            poseSize,
            Modifier.align(poseAlignment).padding(horizontal = 36.dp).offset(y = -(SHEET_OVERLAP + (ground - 22f).dp)).then(poseModifier),
        )
    }
}

/** A headline that steps down in size until it fits on [maxLines] lines. */
@Composable
fun FittingText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    minSize: TextUnit = 16.sp,
    textAlign: TextAlign = TextAlign.Start,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = textAlign, lineHeight = HEADLINE_LINE_HEIGHT),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minOf(minSize.value, style.fontSize.value).sp, maxFontSize = style.fontSize, stepSize = 1.sp),
    )
}

private val HEADLINE_LINE_HEIGHT = 1.35.em
