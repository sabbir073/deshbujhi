package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.SectionHeader
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ClassMember
import com.smartlab.deshbujhi.core.model.Relation

/** Everybody in the class, the teacher on top. The teacher takes students out here. */
@Composable
fun ClassMembersRoute(
    classId: String,
    onBack: () -> Unit,
    onOpenPlayer: (userId: String) -> Unit,
    onDuel: (userId: String) -> Unit,
    viewModel: ClassMembersViewModel = hiltViewModel<ClassMembersViewModel, ClassMembersViewModel.Factory>(
        key = "class-members-$classId",
        creationCallback = { it.create(classId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.class_members), onBack, stringResource(R.string.class_back))
        when (val s = state) {
            ClassMembersUiState.Loading -> LoadingScreen()
            is ClassMembersUiState.Failed -> if (s.gone) ClassGone(onBack) else FailedScreen(s.offline, onRetry = viewModel::load)
            is ClassMembersUiState.Ready -> Members(s, onOpenPlayer, onDuel, viewModel::addFriend, viewModel::removeStudent)
        }
    }
}

/** The class was closed, or the player is not in it any more. */
@Composable
internal fun ClassGone(onBack: () -> Unit) = StateScreen(
    pose = MascotPose.Think,
    title = stringResource(R.string.class_gone_title),
    message = stringResource(R.string.class_gone_body),
    actionLabel = stringResource(R.string.class_back),
    onAction = onBack,
)

@Composable
private fun Members(
    state: ClassMembersUiState.Ready,
    onOpenPlayer: (String) -> Unit,
    onDuel: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    var menuFor by remember { mutableStateOf<ClassMember?>(null) }
    var removing by remember { mutableStateOf<ClassMember?>(null) }
    val row: @Composable (ClassMember, Boolean) -> Unit = { member, student ->
        MemberRow(
            member = member,
            busy = member.userId in state.busy,
            onOpen = { onOpenPlayer(member.userId) },
            onDuel = { onDuel(member.userId) },
            onAdd = { onAdd(member.userId) },
            onMenu = if (student && state.teaching) ({ menuFor = member }) else null,
        )
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.problem?.let { problem ->
            item { Text(problem.text(), style = DeshTheme.typography.bodyMedium, color = DeshTheme.colors.dangerStrong) }
        }
        item { SectionHeader(stringResource(R.string.class_teacher)) }
        item { row(state.members.teacher, false) }
        val students = state.members.students
        item { SectionHeader(stringResource(R.string.class_students_count, localDigits(students.size))) }
        items(students, key = { it.userId }) { row(it, true) }
    }
    menuFor?.let { member ->
        DeshBottomSheet({ menuFor = null }, horizontalAlignment = Alignment.Start) {
            Text(member.displayName, style = DeshTheme.typography.titleLarge, color = DeshTheme.colors.textPrimary)
            DeshListRow(
                DeshIcons.Person,
                stringResource(R.string.class_member_profile),
                onClick = {
                    menuFor = null
                    onOpenPlayer(member.userId)
                },
            )
            DeshListRow(
                DeshIcons.Remove,
                stringResource(R.string.class_member_remove),
                iconTint = DeshTheme.colors.dangerStrong,
                iconContainer = DeshTheme.colors.dangerSoft,
                onClick = {
                    menuFor = null
                    removing = member
                },
            )
        }
    }
    removing?.let { member ->
        ConfirmDialog(
            title = stringResource(R.string.class_remove_title, member.displayName),
            body = stringResource(R.string.class_remove_body),
            confirmLabel = stringResource(R.string.class_remove_yes),
            onConfirm = {
                removing = null
                onRemove(member.userId)
            },
            onDismiss = { removing = null },
        )
    }
}

/** One person. A tap opens the profile; the button is the next step the relation allows. */
@Composable
private fun MemberRow(member: ClassMember, busy: Boolean, onOpen: () -> Unit, onDuel: () -> Unit, onAdd: () -> Unit, onMenu: (() -> Unit)?) {
    val c = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PlayerAvatar(AvatarArt.of(member.avatar, member.userId), 44.dp, member.frame)
        Column(Modifier.weight(1f)) {
            Text(
                if (member.relation == Relation.SELF) stringResource(R.string.class_member_you, member.displayName) else member.displayName,
                style = DeshTheme.typography.titleSmall,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(
                    if (member.relation == Relation.REQUESTED) R.string.class_member_requested else R.string.class_member_level,
                    localDigits(member.level),
                ),
                style = DeshTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (member.relation) {
            Relation.NONE -> DeshButton(stringResource(R.string.class_member_add), onAdd, size = DeshButtonSize.Medium, enabled = !busy)
            Relation.INCOMING -> DeshButton(
                stringResource(R.string.class_member_accept),
                onAdd,
                style = DeshButtonStyle.Success,
                size = DeshButtonSize.Medium,
                enabled = !busy,
            )
            Relation.FRIENDS -> DeshIconButton(
                DeshIcons.Swords,
                stringResource(R.string.class_member_duel, member.displayName),
                onDuel,
                container = c.surfaceMuted,
                tint = c.textBrand,
            )
            Relation.REQUESTED, Relation.SELF, Relation.BLOCKED -> Unit
        }
        if (onMenu != null) DeshIconButton(DeshIcons.MoreVert, stringResource(R.string.class_member_more), onMenu, container = Color.Transparent)
    }
}
