package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshSwitch
import com.smartlab.deshbujhi.core.designsystem.component.DeshTextField
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits

/** A teacher opens a class: its name, the school, the levels it starts with and whether students see the board. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateClassRoute(
    onBack: () -> Unit,
    /** The class is open; the next screen shows its code. */
    onCreated: (classId: String) -> Unit,
    viewModel: CreateClassViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = DeshTheme.colors
    val english = isEnglish()

    LaunchedEffect(state.createdId) { state.createdId?.let(onCreated) }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        DeshTopBar(stringResource(R.string.class_create_title), onBack, stringResource(R.string.class_back))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TeacherHero()
            DeshTextField(
                value = state.name,
                onValueChange = viewModel::setName,
                label = stringResource(R.string.class_create_name),
                placeholder = stringResource(R.string.class_create_name_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            )
            DeshTextField(
                value = state.school,
                onValueChange = viewModel::setSchool,
                label = stringResource(R.string.class_create_school),
                placeholder = stringResource(R.string.class_create_school_hint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            )

            if (state.levels.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.class_create_levels), style = DeshTheme.typography.caption, color = c.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (level in state.levels) {
                            DeshChip(
                                label = if (english && level.titleEn.isNotBlank()) level.titleEn else level.titleBn,
                                selected = level.number in state.chosen,
                                onClick = { viewModel.toggleLevel(level.number) },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.class_create_levels_hint, localDigits(CreateClassUiState.LEVELS_MAX)),
                        style = DeshTheme.typography.caption,
                        color = c.textTertiary,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.class_create_board), style = DeshTheme.typography.labelLarge, color = c.textPrimary)
                    Text(stringResource(R.string.class_create_board_body), style = DeshTheme.typography.caption, color = c.textSecondary)
                }
                DeshSwitch(state.showBoard, viewModel::setShowBoard)
            }

            state.problem?.let { problem ->
                Text(
                    stringResource(
                        when (problem) {
                            CreateClassUiState.Problem.OFFLINE -> R.string.class_problem_offline
                            CreateClassUiState.Problem.LIMIT -> R.string.class_create_limit
                            CreateClassUiState.Problem.OTHER -> R.string.class_problem_other
                        },
                    ),
                    style = DeshTheme.typography.bodySmall,
                    color = c.dangerStrong,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        DeshButton(
            stringResource(R.string.class_create_action),
            viewModel::create,
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            enabled = state.canCreate,
        )
    }
}

@Composable
private fun TeacherHero() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(HeroBrush)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.class_create_hero_tag), style = DeshTheme.typography.labelMedium, color = Color.White)
            Text(stringResource(R.string.class_create_hero_title), style = DeshTheme.typography.titleMedium, color = Color.White)
        }
        Mascot(MascotPose.Book, 100.dp)
    }
}
