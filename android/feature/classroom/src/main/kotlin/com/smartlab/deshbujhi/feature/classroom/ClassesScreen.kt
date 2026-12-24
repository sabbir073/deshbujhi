package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.SectionHeader
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onBrandMuted
import com.smartlab.deshbujhi.core.model.ClassCard

private enum class HubDialog { SignIn, Leave }

/** "আমার ক্লাস": the classes the player teaches, the one they study in, and the ways into a new one. */
@Composable
fun ClassesRoute(
    onBack: () -> Unit,
    onJoin: () -> Unit,
    onCreate: () -> Unit,
    onSignIn: () -> Unit,
    onOpenTeaching: (classId: String) -> Unit,
    onOpenJoined: (classId: String) -> Unit,
    viewModel: ClassesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<HubDialog?>(null) }

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.class_title), onBack, stringResource(R.string.class_back))
        when (val s = state) {
            ClassesUiState.Loading -> LoadingScreen()
            is ClassesUiState.Failed -> FailedScreen(s.offline, onRetry = viewModel::refresh)
            is ClassesUiState.Ready -> {
                val create = { if (s.isGuest) dialog = HubDialog.SignIn else onCreate() }
                if (s.classes.isEmpty) {
                    StateScreen(
                        pose = MascotPose.Book,
                        title = stringResource(R.string.class_hub_empty_title),
                        message = stringResource(R.string.class_hub_empty_body),
                        actionLabel = stringResource(R.string.class_hub_join),
                        onAction = onJoin,
                        secondaryLabel = stringResource(R.string.class_hub_create),
                        onSecondary = create,
                    )
                } else {
                    ClassList(
                        state = s,
                        onJoin = onJoin,
                        onCreate = create,
                        onOpenTeaching = onOpenTeaching,
                        onOpenJoined = onOpenJoined,
                        onLeave = { dialog = HubDialog.Leave },
                    )
                }
            }
        }
    }

    when (dialog) {
        HubDialog.SignIn -> ConfirmDialog(
            title = stringResource(R.string.class_signin_title),
            body = stringResource(R.string.class_signin_body),
            confirmLabel = stringResource(R.string.class_signin_action),
            onConfirm = {
                dialog = null
                onSignIn()
            },
            onDismiss = { dialog = null },
            danger = false,
        )
        HubDialog.Leave -> ConfirmDialog(
            title = stringResource(R.string.class_leave_title),
            body = stringResource(R.string.class_leave_body),
            confirmLabel = stringResource(R.string.class_leave_yes),
            onConfirm = {
                dialog = null
                viewModel.leave()
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun ClassList(
    state: ClassesUiState.Ready,
    onJoin: () -> Unit,
    onCreate: () -> Unit,
    onOpenTeaching: (String) -> Unit,
    onOpenJoined: (String) -> Unit,
    onLeave: () -> Unit,
) {
    val c = DeshTheme.colors
    val classes = state.classes
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val joined = classes.joined
        if (joined != null) {
            SectionTitle(R.string.class_hub_joined)
            ClassRow(
                card = joined,
                line = stringResource(R.string.class_teacher_line, joined.teacherName, localDigits(joined.students)),
                onClick = { onOpenJoined(joined.id) },
            )
            DeshButton(
                stringResource(R.string.class_hub_leave),
                onLeave,
                Modifier.align(Alignment.End),
                style = DeshButtonStyle.Ghost,
                size = DeshButtonSize.Medium,
                enabled = !state.leaving,
                contentColor = c.dangerStrong,
            )
        }
        if (classes.teaching.isNotEmpty()) {
            SectionTitle(R.string.class_hub_teaching)
            for (card in classes.teaching) {
                ClassRow(
                    card = card,
                    line = stringResource(R.string.class_students_count, localDigits(card.students)),
                    onClick = { onOpenTeaching(card.id) },
                )
            }
        }
        state.problem?.let {
            Text(it.text(), style = DeshTheme.typography.bodySmall, color = c.dangerStrong, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (joined == null) {
                DeshButton(stringResource(R.string.class_hub_join), onJoin, Modifier.fillMaxWidth())
            }
            if (state.canCreate) {
                DeshButton(
                    stringResource(R.string.class_hub_create),
                    onCreate,
                    Modifier.fillMaxWidth(),
                    style = if (joined == null) DeshButtonStyle.Neutral else DeshButtonStyle.Primary,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(textRes: Int) = SectionHeader(stringResource(textRes))

/** A class as a card: the school tile, its name and a line about it. */
@Composable
private fun ClassRow(card: ClassCard, line: String, onClick: () -> Unit) {
    val c = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ClassTile()
            Column(Modifier.weight(1f)) {
                Text(card.name, style = DeshTheme.typography.titleSmall, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (card.school.isNotBlank()) {
                    Text(card.school, style = DeshTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(line, style = DeshTheme.typography.caption, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            RowChevron()
        }
    }
}

/** The tile with the school icon that stands for a class. */
@Composable
internal fun ClassTile() {
    IconTile(DeshIcons.School, container = DeshTheme.colors.primary, tint = DeshTheme.colors.textOnPrimary)
}

/** The coloured tile at the top of a class page, with the doyel beside the words. */
@Composable
internal fun ClassHero(title: String, line: String, pose: MascotPose) {
    val c = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), shape = Radius.xl, color = c.primary, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = DeshTheme.typography.titleLarge, color = c.textOnPrimary)
                Text(line, style = DeshTheme.typography.bodySmall, color = c.onBrandMuted)
            }
            Mascot(pose, 92.dp)
        }
    }
}
