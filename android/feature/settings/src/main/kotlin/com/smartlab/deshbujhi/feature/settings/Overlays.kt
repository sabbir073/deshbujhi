package com.smartlab.deshbujhi.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StatePill
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AnnouncementAction

/**
 * The message that opens by itself over the home screen. It shows at most once
 * for each time the app is opened, and never again once the player has seen it.
 */
@Composable
fun AnnouncementPopup(
    onAction: (AnnouncementAction) -> Unit,
    viewModel: PopupViewModel = hiltViewModel(),
) {
    val popup by viewModel.popup.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.check()
        onPauseOrDispose { }
    }
    val message = popup ?: return
    PopupCard(
        message = message,
        onClose = viewModel::close,
        onAction = { action ->
            viewModel.close()
            onAction(action)
        },
    )
}

@Composable
private fun PopupCard(message: Announcement, onClose: () -> Unit, onAction: (AnnouncementAction) -> Unit) {
    val c = DeshTheme.colors
    val english = isEnglish()
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 348.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(c.surface)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                AnnouncementBanner(message.kind, Modifier.fillMaxWidth().height(150.dp), mascotSize = 140)
                val closeLabel = stringResource(R.string.popup_close)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(DeshIcons.Close), contentDescription = closeLabel, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(message.title(english), style = DeshTheme.typography.headline, color = c.textPrimary, textAlign = TextAlign.Center)
                Text(message.summary(english), style = DeshTheme.typography.bodyLarge, color = c.textSecondary, textAlign = TextAlign.Center)
            }
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val action = message.action
                if (action != null) {
                    DeshButton(stringResource(action.label()), { onAction(action) }, Modifier.fillMaxWidth())
                    DeshButton(stringResource(R.string.popup_later), onClose, style = DeshButtonStyle.Ghost, size = DeshButtonSize.Medium)
                } else {
                    DeshButton(stringResource(R.string.popup_ok), onClose, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/**
 * Stands in front of the whole app when this build is too old to work with the
 * server, or while the service is closed for maintenance. Otherwise shows [content].
 */
@Composable
fun AppGate(
    viewModel: AppGateViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.check(System.currentTimeMillis())
        onPauseOrDispose { }
    }

    when (val s = state) {
        GateState.Open -> content()
        GateState.UpdateRequired -> UpdateRequired()
        is GateState.Maintenance -> Maintenance(s, onRetry = { viewModel.check(System.currentTimeMillis(), force = true) })
    }
}

@Composable
private fun UpdateRequired() {
    val context = LocalContext.current
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    LightStatusBarIcons()
    BackHandler { /* There is nothing to go back to until the app is updated. */ }
    Box(Modifier.fillMaxSize().background(HeroBrush)) {
        Box(Modifier.offset(x = (-80).dp, y = 120.dp).size(200.dp).background(Color.White.copy(alpha = 0.06f), CircleShape))
        Box(Modifier.align(Alignment.CenterEnd).offset(x = 70.dp, y = 150.dp).size(180.dp).background(Color.White.copy(alpha = 0.06f), CircleShape))
        StateScreen(
            pose = MascotPose.Point,
            title = stringResource(R.string.gate_update_title),
            message = stringResource(R.string.gate_update_body),
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            pill = StatePill(DeshIcons.SystemUpdateAlt, stringResource(R.string.gate_update_pill, localDigits(version))),
            actionLabel = stringResource(R.string.gate_update_action),
            onAction = {
                // The store page of this very app; a debug build has no page, so the suffix is dropped.
                val appId = context.packageName.removeSuffix(".debug")
                val store = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appId")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    context.startActivity(store)
                } catch (_: ActivityNotFoundException) {
                    val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$appId"))
                    runCatching { context.startActivity(web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            },
            onHero = true,
        )
    }
}

@Composable
private fun Maintenance(state: GateState.Maintenance, onRetry: () -> Unit) {
    val custom = (state.messageEn.takeIf { isEnglish() } ?: state.messageBn)?.takeIf { it.isNotBlank() }
    Box(Modifier.fillMaxSize().background(DeshTheme.colors.canvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        StateScreen(
            pose = MascotPose.Sleep,
            title = stringResource(R.string.gate_maintenance_title),
            message = custom ?: stringResource(R.string.gate_maintenance_body),
            pill = StatePill(DeshIcons.Construction, stringResource(R.string.gate_maintenance_pill)),
            actionLabel = stringResource(R.string.gate_maintenance_action),
            onAction = onRetry,
        )
    }
}
