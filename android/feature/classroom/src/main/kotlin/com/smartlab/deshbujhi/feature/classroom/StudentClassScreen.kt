package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LevelArt
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ClassWork

private const val HERO_LINE_ALPHA = 0.85f

/** "আমার ক্লাস": the class a player studies in, with this week's work, the teacher's note and the board. */
@Composable
fun StudentClassRoute(
    classId: String,
    onBack: () -> Unit,
    /** Opens a level, to play the work of the class. */
    onOpenLevel: (levelNumber: Int) -> Unit,
    viewModel: StudentClassViewModel = hiltViewModel<StudentClassViewModel, StudentClassViewModel.Factory>(
        key = "student-class-$classId",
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
        DeshTopBar(stringResource(R.string.class_title), onBack, stringResource(R.string.class_back))
        when (val s = state) {
            StudentClassUiState.Loading -> LoadingScreen()
            is StudentClassUiState.Failed -> if (s.gone) {
                StateScreen(
                    pose = MascotPose.Think,
                    title = stringResource(R.string.class_gone_title),
                    message = stringResource(R.string.class_gone_body),
                    actionLabel = stringResource(R.string.class_back),
                    onAction = onBack,
                )
            } else {
                FailedScreen(s.offline, onRetry = viewModel::load)
            }
            is StudentClassUiState.Ready -> Room(s, onOpenLevel)
        }
    }
}

@Composable
private fun Room(state: StudentClassUiState.Ready, onOpenLevel: (Int) -> Unit) {
    val c = DeshTheme.colors
    val room = state.room
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .classGradient(159.51)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(room.card.name, style = DeshTheme.typography.titleLarge, color = Color.White)
            Text(
                stringResource(R.string.class_hero_line, room.card.teacherName, localDigits(room.card.students)),
                style = DeshTheme.typography.bodySmall,
                color = Color.White.copy(alpha = HERO_LINE_ALPHA),
            )
        }

        val work = room.work
        if (work != null) {
            WorkCard(work, state.workLocked, state.myLevel, onOpenLevel)
        } else {
            Text(
                stringResource(R.string.class_work_none_student),
                style = DeshTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(20.dp)).padding(16.dp),
            )
        }

        if (room.note.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.infoSoft, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(painterResource(DeshIcons.Campaign), contentDescription = null, tint = c.info, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.class_note, room.note), style = DeshTheme.typography.bodySmall, color = c.textPrimary)
            }
        }

        Text(stringResource(R.string.class_board), style = DeshTheme.typography.titleSmall, color = c.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (student in room.board) {
                val mine = student.userId == state.myId
                StudentRow(
                    student = student,
                    name = if (mine) stringResource(R.string.class_board_you) else student.displayName,
                    figure = stringResource(R.string.class_xp, localDigits(student.weekXp)),
                    figureColor = c.textBrand,
                    rank = localDigits(student.rank),
                    highlighted = mine,
                )
            }
        }
        if (!room.boardShown) {
            Text(stringResource(R.string.class_board_hidden), style = DeshTheme.typography.caption, color = c.textSecondary)
        }
    }
}

/** This week's work, framed in gold: the level, how far the player is, and the way into it. */
@Composable
private fun WorkCard(work: ClassWork, locked: Boolean, myLevel: Int, onOpenLevel: (Int) -> Unit) {
    val c = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(shape)
            .background(c.surface, shape)
            .border(2.dp, c.gold, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.class_work_week),
                style = DeshTheme.typography.titleSmall,
                color = c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Tag(dueText(work.dueOn), container = c.goldSoft, contentColor = c.goldStrong)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LevelArt(work.levelNumber, 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.class_work_student, localDigits(work.levelNumber), work.title(isEnglish())),
                    style = DeshTheme.typography.labelLarge,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.class_work_rounds, localDigits(work.roundsPassed), localDigits(work.rounds)),
                    style = DeshTheme.typography.caption,
                    color = c.textSecondary,
                )
                DeshProgressBar(
                    fraction = if (work.rounds > 0) work.roundsPassed.toFloat() / work.rounds else 0f,
                    modifier = Modifier.width(180.dp),
                )
            }
        }
        if (locked) {
            Text(
                stringResource(R.string.class_work_locked, localDigits(work.levelNumber - 1)),
                style = DeshTheme.typography.caption,
                color = c.textSecondary,
            )
            DeshButton(
                stringResource(R.string.class_work_my_level),
                { onOpenLevel(myLevel) },
                Modifier.fillMaxWidth(),
                size = DeshButtonSize.Medium,
            )
        } else {
            val label = when {
                work.roundsPassed == 0 -> R.string.class_work_start
                work.roundsPassed >= work.rounds -> R.string.class_work_again
                else -> R.string.class_work_continue
            }
            DeshButton(stringResource(label), { onOpenLevel(work.levelNumber) }, Modifier.fillMaxWidth(), size = DeshButtonSize.Medium)
        }
    }
}
