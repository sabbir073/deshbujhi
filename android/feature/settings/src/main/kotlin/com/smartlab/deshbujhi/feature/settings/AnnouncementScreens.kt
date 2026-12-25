package com.smartlab.deshbujhi.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.component.BannerScene
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AnnouncementAction
import com.smartlab.deshbujhi.core.model.AnnouncementKind
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One message in full. */
@Composable
fun AnnouncementRoute(
    id: String,
    onBack: () -> Unit,
    onAction: (AnnouncementAction) -> Unit,
    viewModel: AnnouncementsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val english = isEnglish()
    val message = (state as? AnnouncementsUiState.Ready)?.all?.firstOrNull { it.id == id }

    LaunchedEffect(message?.id) { if (message != null) viewModel.opened(id) }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.inbox_title), onBack, stringResource(R.string.settings_back))
        when (val s = state) {
            AnnouncementsUiState.Loading -> LoadingScreen()
            is AnnouncementsUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load)
            is AnnouncementsUiState.Ready ->
                if (message == null) {
                    MessageScreen(
                        title = stringResource(R.string.inbox_gone_title),
                        message = stringResource(R.string.inbox_gone_body),
                        actionLabel = stringResource(R.string.settings_back),
                        onAction = onBack,
                    )
                } else {
                    Detail(message, english, onAction)
                }
        }
    }
}

@Composable
private fun Detail(message: Announcement, english: Boolean, onAction: (AnnouncementAction) -> Unit) {
    val c = DeshTheme.colors
    val look = message.kind.look()
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnnouncementBanner(message.kind, Modifier.fillMaxWidth().height(180.dp).clip(Radius.xl), mascotSize = 130)
            Tag(
                text = stringResource(look.label),
                container = look.container(),
                contentColor = look.tint(),
                iconRes = look.icon,
            )
            Text(message.title(english), style = DeshTheme.typography.headline, color = c.textPrimary)
            Text(fullDate(message), style = DeshTheme.typography.bodySmall, color = c.textSecondary)
            Text(message.body(english), style = DeshTheme.typography.bodyLarge, color = c.textSecondary)
        }
        val action = message.action
        if (action != null) {
            DeshButton(
                stringResource(action.label()),
                onClick = { onAction(action) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun fullDate(message: Announcement): String {
    val locale = if (isEnglish()) Locale.ENGLISH else Locale.forLanguageTag("bn")
    val date = message.publishedAt.atZone(ZoneId.systemDefault()).toLocalDate()
    return localDigits(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)))
}

internal fun AnnouncementAction.label(): Int = when (this) {
    AnnouncementAction.PLAY -> R.string.inbox_action_play
    AnnouncementAction.EVENT -> R.string.inbox_action_event
    AnnouncementAction.REMINDER -> R.string.inbox_action_reminder
}

/** The icon, colours and name of a kind of message. */
internal class KindLook(
    val icon: Int,
    val label: Int,
    val container: @Composable () -> Color,
    val tint: @Composable () -> Color,
)

internal fun AnnouncementKind.look(): KindLook = when (this) {
    AnnouncementKind.EVENT -> KindLook(DeshIcons.Flag, R.string.inbox_kind_event, { DeshTheme.colors.successSoft }, { DeshTheme.colors.successStrong })
    AnnouncementKind.LEVELS -> KindLook(DeshIcons.MenuBook, R.string.inbox_kind_levels, { DeshTheme.colors.primarySoft }, { DeshTheme.colors.textBrand })
    AnnouncementKind.MAINTENANCE -> KindLook(DeshIcons.Construction, R.string.inbox_kind_maintenance, { DeshTheme.colors.gold }, { DeshTheme.colors.onGold })
    AnnouncementKind.NEWS -> KindLook(DeshIcons.Campaign, R.string.inbox_kind_news, { DeshTheme.colors.coralSoft }, { DeshTheme.colors.coral })
}

/** The picture at the top of a message: a landscape with the light of its kind, and the mascot. */
@Composable
internal fun AnnouncementBanner(kind: AnnouncementKind, modifier: Modifier = Modifier, mascotSize: Int) {
    val (light, pose) = when (kind) {
        AnnouncementKind.EVENT -> ScenePalette.Day to MascotPose.Cheer
        AnnouncementKind.LEVELS -> ScenePalette.Dusk to MascotPose.Book
        AnnouncementKind.MAINTENANCE -> ScenePalette.Night to MascotPose.Sleep
        AnnouncementKind.NEWS -> ScenePalette.Dawn to MascotPose.Wave
    }
    BannerScene(modifier, scenePalette(light), pose = pose, poseSize = mascotSize.dp)
}
