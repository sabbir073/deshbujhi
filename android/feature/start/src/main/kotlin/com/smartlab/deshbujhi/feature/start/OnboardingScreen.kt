package com.smartlab.deshbujhi.feature.start

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StatKind
import com.smartlab.deshbujhi.core.designsystem.component.StatPill
import com.smartlab.deshbujhi.core.designsystem.component.TimerPill
import com.smartlab.deshbujhi.core.designsystem.component.TimerState
import com.smartlab.deshbujhi.core.designsystem.component.pressEdge
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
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
    val colors = DeshTheme.colors
    val pager = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val lastPage = pager.currentPage == PAGE_COUNT - 1

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(48.dp), contentAlignment = Alignment.CenterEnd) {
            if (!lastPage) {
                Text(
                    text = stringResource(R.string.start_skip),
                    style = DeshTheme.typography.labelMedium,
                    color = colors.textBrand,
                    modifier = Modifier
                        .clip(Radius.full)
                        .clickable(role = Role.Button, onClick = onFinish)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                )
            }
        }

        // The page takes the room between the top and the button, and scrolls when a short
        // screen or large text needs more, so the button never leaves the screen.
        HorizontalPager(state = pager, verticalAlignment = Alignment.Top, modifier = Modifier.weight(1f)) { page ->
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                val panelHeight = panelHeight()
                when (page) {
                    0 -> LearnPanel(panelHeight)
                    1 -> RoundPanel(panelHeight)
                    else -> RewardsPanel(panelHeight)
                }
                HeadlineAndBody(
                    headline = stringResource(PAGE_HEADLINES[page]),
                    body = stringResource(PAGE_BODIES[page]),
                )
            }
        }

        PagerDots(current = pager.currentPage)
        DeshButton(
            text = stringResource(if (lastPage) R.string.start_begin else R.string.start_next),
            onClick = {
                if (lastPage) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
    }
}

private val PAGE_HEADLINES = intArrayOf(R.string.start_page1_title, R.string.start_page2_title, R.string.start_page3_title)
private val PAGE_BODIES = intArrayOf(R.string.start_page1_body, R.string.start_page2_body, R.string.start_page3_body)

/** The picture is 400dp tall in the design; shorter phones get a shorter one so the button stays on screen. */
@Composable
private fun panelHeight(): Dp {
    val screen = LocalConfiguration.current.screenHeightDp
    return (screen - ROOM_FOR_TEXT_AND_BUTTON_DP).coerceIn(MIN_PANEL_DP, MAX_PANEL_DP).dp
}

private const val ROOM_FOR_TEXT_AND_BUTTON_DP = 400
private const val MIN_PANEL_DP = 240
private const val MAX_PANEL_DP = 400

@Composable
private fun LearnPanel(height: Dp) {
    val colors = DeshTheme.colors
    val cardShape = RoundedCornerShape(20.dp)
    PicturePanel(PanelTint.Violet, height, gap = 24.dp) {
        Column(
            modifier = Modifier
                .softShadow(cardShape, raised = true)
                .background(colors.surface, cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.start_sample_question),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SampleAnswer(stringResource(R.string.start_sample_right), right = true)
                SampleAnswer(stringResource(R.string.start_sample_wrong), right = false)
            }
        }
        Mascot(MascotPose.Point, 170.dp)
    }
}

@Composable
private fun SampleAnswer(text: String, right: Boolean) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .background(if (right) colors.successSoft else colors.surfaceMuted, shape)
            .then(if (right) Modifier.border(1.5.dp, colors.success, shape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (right) {
            Icon(painterResource(DeshIcons.CheckCircleFilled), null, tint = colors.success, modifier = Modifier.size(20.dp))
        }
        Text(text, style = DeshTheme.typography.labelMedium, color = if (right) colors.textPrimary else colors.textSecondary)
    }
}

@Composable
private fun RoundPanel(height: Dp) {
    val colors = DeshTheme.colors
    PicturePanel(PanelTint.Violet, height) {
        TimerPill(time = stringResource(R.string.start_sample_timer), fractionLeft = 0.75f, state = TimerState.Calm)
        Mascot(MascotPose.Timer, 190.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(SAMPLE_ROUND_QUESTIONS) { index ->
                val wrong = index == SAMPLE_ROUND_QUESTIONS - 1
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(if (wrong) colors.danger else colors.success, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(localDigits(index + 1), style = DeshTheme.typography.labelSmall, color = colors.textOnPrimary)
                }
            }
        }
    }
}

@Composable
private fun RewardsPanel(height: Dp) {
    val colors = DeshTheme.colors
    PicturePanel(PanelTint.Violet, height, gap = 12.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatPill(StatKind.Streak, localDigits(7), stringResource(R.string.start_sample_streak))
            StatPill(StatKind.Xp, localDigits(520), stringResource(R.string.start_sample_xp))
            StatPill(StatKind.Coins, localDigits(120), stringResource(R.string.start_sample_coins))
        }
        Mascot(MascotPose.Trophy, 200.dp)
        Row(
            modifier = Modifier
                .pressEdge(colors.primaryStrong, 4.dp, 999.dp)
                .background(colors.primary, Radius.full)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(DeshIcons.WorkspacePremiumFilled), null, tint = colors.gold, modifier = Modifier.size(22.dp))
            Text(stringResource(R.string.start_sample_level_passed), style = DeshTheme.typography.labelLarge, color = colors.textOnPrimary)
        }
    }
}

@Composable
private fun PagerDots(current: Int) {
    val colors = DeshTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PAGE_COUNT) { index ->
            val width by animateDpAsState(if (index == current) 24.dp else 8.dp, label = "dot")
            Box(
                Modifier
                    .width(width)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (index == current) colors.primary else colors.borderStrong),
            )
        }
    }
}
