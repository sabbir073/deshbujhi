package com.smartlab.deshbujhi.feature.start

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BadgeStamp
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.paleSkyText
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 3
private const val SAMPLE_ROUND_QUESTIONS = 10

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val settings: AppSettingsRepository) : ViewModel() {

    /** Remembers that the intro was seen, so it is shown only on the first launch. */
    fun finish(onSaved: () -> Unit) {
        viewModelScope.launch {
            settings.setOnboarded()
            onSaved()
        }
    }
}

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    OnboardingScreen(onFinish = { viewModel.finish(onFinished) })
}

@Composable
private fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val lastPage = pager.currentPage == PAGE_COUNT - 1

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Column(Modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        Box(Modifier.weight(1f)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page -> WelcomePage(page) }
            if (!lastPage) SkipButton(onFinish, Modifier.align(Alignment.TopEnd))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PagerDots(current = pager.currentPage)
            DeshButton(
                text = stringResource(if (lastPage) R.string.start_begin else R.string.start_next),
                onClick = {
                    if (lastPage) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SkipButton(onClick: () -> Unit, modifier: Modifier) {
    Text(
        text = stringResource(R.string.start_skip),
        style = DeshTheme.typography.labelMedium,
        color = Color.White,
        modifier = modifier
            .statusBarsPadding()
            .padding(8.dp)
            .clip(Radius.full)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

/** One page: a landscape that shows what the app is about, and the words for it on the sheet. */
@Composable
private fun WelcomePage(page: Int) {
    ScenePage(
        sheetTop = 590.dp,
        maxShare = 0.72f,
        scene = {
            when (page) {
                0 -> WelcomeScene(level = 8, scenePalette(), MascotPose.Point)
                1 -> WelcomeScene(level = 1, scenePalette(ScenePalette.Dawn), MascotPose.Timer)
                else -> WelcomeScene(level = 4, scenePalette(ScenePalette.Late), MascotPose.Trophy)
            }
        },
        header = {
            Box(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 64.dp)) {
                when (page) {
                    0 -> SampleQuestion()
                    1 -> SampleRound()
                    else -> SampleRewards()
                }
            }
        },
    ) {
        HeadlineAndBody(headline = stringResource(PAGE_HEADLINES[page]), body = stringResource(PAGE_BODIES[page]))
    }
}

private val PAGE_HEADLINES = intArrayOf(R.string.start_page1_title, R.string.start_page2_title, R.string.start_page3_title)
private val PAGE_BODIES = intArrayOf(R.string.start_page1_body, R.string.start_page2_body, R.string.start_page3_body)

@Composable
private fun BoxScope.WelcomeScene(level: Int, palette: ScenePalette, pose: MascotPose) {
    LandscapeScene(
        level = level,
        palette = palette,
        sunX = 206f,
        sunAbove = 290f,
        sunRadius = 104f,
        landmarkX = 206f,
        landmarkScale = 1.05f,
        palmX = 384f,
        ground = 90f,
        pose = pose,
        poseSize = 112.dp,
        poseAlignment = Alignment.BottomStart,
    )
}

@Composable
private fun SampleQuestion() {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier.widthIn(max = 320.dp).background(colors.canvas, Radius.xl).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.start_sample_question), style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SampleAnswer(stringResource(R.string.start_sample_right), chosen = true, Modifier.weight(1f))
            SampleAnswer(stringResource(R.string.start_sample_wrong), chosen = false, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SampleAnswer(text: String, chosen: Boolean, modifier: Modifier) {
    val colors = DeshTheme.colors
    Box(
        modifier = modifier
            .background(if (chosen) colors.primary else colors.surfaceMuted, Radius.lg)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = DeshTheme.typography.labelLarge, color = if (chosen) colors.textOnPrimary else colors.textPrimary)
    }
}

/** The clock of a round and its ten questions, nine of them right. */
@Composable
private fun SampleRound() {
    val colors = DeshTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.start_sample_timer), style = DeshTheme.typography.timer, color = paleSkyText)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(SAMPLE_ROUND_QUESTIONS) { index ->
                val right = index < SAMPLE_ROUND_QUESTIONS - 1
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(if (right) colors.gold else Color.White, Radius.full),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(localDigits(index + 1), style = DeshTheme.typography.labelSmall, color = colors.onGold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SampleRewards() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FittingText(
            stringResource(R.string.start_sample_level_passed),
            style = DeshTheme.typography.display,
            color = Color.White,
            maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((icon, color) in SampleBadges) BadgeStamp(icon, color, Modifier.width(76.dp))
        }
    }
}

private val SampleBadges = listOf("fire" to "orange", "trophy" to "gold", "swords" to "purple")

@Composable
private fun PagerDots(current: Int) {
    val colors = DeshTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PAGE_COUNT) { index ->
            val width by animateDpAsState(if (index == current) 24.dp else 8.dp, label = "dot")
            Box(
                Modifier
                    .size(width = width, height = 8.dp)
                    .background(if (index == current) colors.primary else colors.borderStrong, Radius.full),
            )
        }
    }
}
