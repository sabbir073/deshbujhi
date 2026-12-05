package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.scanQrCode
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ClassCard

/**
 * A student joins a class: the code, typed or scanned, then a look at the class before joining.
 * [linkCode] is the code of an invite link the app was opened with.
 */
@Composable
fun JoinClassRoute(
    linkCode: String?,
    onBack: () -> Unit,
    onJoined: (classId: String) -> Unit,
    viewModel: JoinClassViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = DeshTheme.colors
    val context = LocalContext.current
    val focus = remember { FocusRequester() }

    LaunchedEffect(state.joinedId) { state.joinedId?.let(onJoined) }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(linkCode) { linkCode?.let(viewModel::type) }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        DeshTopBar(stringResource(R.string.class_join_title), onBack, stringResource(R.string.class_back))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.class_join_prompt), style = DeshTheme.typography.titleMedium, color = c.textPrimary, textAlign = TextAlign.Center)

            // The boxes are the face of one text field, so the keyboard, paste and screen readers work as usual.
            val fieldLabel = stringResource(R.string.class_join_field)
            BasicTextField(
                value = state.code,
                onValueChange = viewModel::type,
                modifier = Modifier.focusRequester(focus).semantics { contentDescription = fieldLabel },
                singleLine = true,
                textStyle = TextStyle(color = Color.Transparent),
                cursorBrush = SolidColor(Color.Transparent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    // A password keyboard commits every letter at once; a word being composed would fight the clean-up of the code.
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.join() }),
                decorationBox = { CodeBoxes(state.code, active = true) },
            )

            Row(
                modifier = Modifier
                    .clip(Radius.full)
                    .background(c.primarySoft)
                    .clickable(role = Role.Button) { context.scanQrCode(viewModel::scanned, viewModel::scanFailed) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(painterResource(DeshIcons.QrCode2), contentDescription = null, tint = c.textBrand, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.class_join_scan), style = DeshTheme.typography.labelLarge, color = c.textBrand)
            }

            state.preview?.let { ClassPreview(it) }
            state.notice?.let { notice ->
                Text(
                    stringResource(notice.text()),
                    style = DeshTheme.typography.bodySmall,
                    color = c.dangerStrong,
                    textAlign = TextAlign.Center,
                )
            }
        }
        DeshButton(
            stringResource(R.string.class_join_action),
            viewModel::join,
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            enabled = state.canJoin,
        )
    }
}

/** The class behind the code, framed in green: found, and ready to join. */
@Composable
private fun ClassPreview(card: ClassCard) {
    val c = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(shape)
            .background(c.surface, shape)
            .border(1.5.dp, c.success, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ClassTile()
            Column {
                Text(card.name, style = DeshTheme.typography.titleSmall, color = c.textPrimary)
                if (card.school.isNotBlank()) {
                    Text(card.school, style = DeshTheme.typography.bodySmall, color = c.textSecondary)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Avatar(AvatarArt.of(card.teacherAvatar, card.id), 28.dp)
            Text(
                stringResource(R.string.class_teacher_line, card.teacherName, localDigits(card.students)),
                style = DeshTheme.typography.bodySmall,
                color = c.textSecondary,
            )
        }
    }
}

private fun JoinNotice.text(): Int = when (this) {
    JoinNotice.NOT_FOUND -> R.string.class_join_not_found
    JoinNotice.CLOSED -> R.string.class_join_closed
    JoinNotice.FULL -> R.string.class_join_full
    JoinNotice.OWN -> R.string.class_join_own
    JoinNotice.ALREADY -> R.string.class_join_already
    JoinNotice.SCAN_FAILED -> R.string.class_join_scan_failed
    JoinNotice.OFFLINE -> R.string.class_problem_offline
    JoinNotice.OTHER -> R.string.class_problem_other
}
