package com.smartlab.deshbujhi.feature.classroom

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshSwitch
import com.smartlab.deshbujhi.core.designsystem.component.DeshTextField
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.LevelArt
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ClassReport
import com.smartlab.deshbujhi.core.model.ClassStudent
import com.smartlab.deshbujhi.core.model.ClassWork
import com.smartlab.deshbujhi.core.model.DuelLevel
import com.smartlab.deshbujhi.core.model.MissedQuestion
import java.util.Locale

/** What is open on top of the teacher's screen. */
private sealed interface TeacherSheet {
    data object Manage : TeacherSheet
    data object Work : TeacherSheet
    data object Note : TeacherSheet
    data object ResetCode : TeacherSheet
    data object Close : TeacherSheet
    data class Remove(val student: ClassStudent) : TeacherSheet
}

/** The students a class shows before "সব দেখুন" opens the whole list. */
private const val STUDENTS_SHOWN = 5

/** A class as its teacher sees it: how it is doing, its work, the hardest questions and the students. */
@Composable
fun TeacherClassRoute(
    classId: String,
    onBack: () -> Unit,
    onShowCode: () -> Unit,
    viewModel: TeacherClassViewModel = hiltViewModel<TeacherClassViewModel, TeacherClassViewModel.Factory>(
        key = "teacher-class-$classId",
        creationCallback = { it.create(classId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<TeacherSheet?>(null) }

    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    val closed = (state as? TeacherClassUiState.Ready)?.closed == true
    LaunchedEffect(closed) { if (closed) onBack() }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val ready = state as? TeacherClassUiState.Ready
        DeshTopBar(ready?.report?.card?.name ?: stringResource(R.string.class_title), onBack, stringResource(R.string.class_back)) {
            if (ready != null) {
                DeshIconButton(DeshIcons.Settings, stringResource(R.string.class_manage), { sheet = TeacherSheet.Manage })
            }
        }
        when (val s = state) {
            TeacherClassUiState.Loading -> LoadingScreen()
            is TeacherClassUiState.Failed -> if (s.gone) {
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
            is TeacherClassUiState.Ready -> Report(
                state = s,
                onSetWork = { sheet = TeacherSheet.Work },
                onShowCode = onShowCode,
                onPickStudent = { sheet = TeacherSheet.Remove(it) },
            )
        }
    }

    val ready = state as? TeacherClassUiState.Ready ?: return
    when (val open = sheet) {
        TeacherSheet.Manage -> ManageSheet(
            report = ready.report,
            busy = ready.busy,
            onDismiss = { sheet = null },
            onShowCode = {
                sheet = null
                onShowCode()
            },
            onOpen = { sheet = it },
            onJoiningOpen = viewModel::setJoiningOpen,
            onShowBoard = viewModel::setShowBoard,
        )
        TeacherSheet.Work -> WorkSheet(
            levels = ready.levels,
            current = ready.report.work?.levelNumber,
            onDismiss = { sheet = null },
            onSet = { level, days ->
                sheet = null
                viewModel.setWork(level, days)
            },
        )
        TeacherSheet.Note -> NoteSheet(
            note = ready.report.note,
            onDismiss = { sheet = null },
            onSave = {
                sheet = null
                viewModel.setNote(it)
            },
        )
        TeacherSheet.ResetCode -> ConfirmDialog(
            title = stringResource(R.string.class_reset_title),
            body = stringResource(R.string.class_manage_reset_body),
            confirmLabel = stringResource(R.string.class_reset_yes),
            onConfirm = {
                sheet = null
                viewModel.resetCode()
            },
            onDismiss = { sheet = null },
        )
        TeacherSheet.Close -> ConfirmDialog(
            title = stringResource(R.string.class_delete_title),
            body = stringResource(R.string.class_delete_body),
            confirmLabel = stringResource(R.string.class_delete_yes),
            onConfirm = {
                sheet = null
                viewModel.close()
            },
            onDismiss = { sheet = null },
        )
        is TeacherSheet.Remove -> ConfirmDialog(
            title = stringResource(R.string.class_remove_title, open.student.displayName),
            body = stringResource(R.string.class_remove_body),
            confirmLabel = stringResource(R.string.class_remove_yes),
            onConfirm = {
                sheet = null
                viewModel.removeStudent(open.student.userId)
            },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun Report(
    state: TeacherClassUiState.Ready,
    onSetWork: () -> Unit,
    onShowCode: () -> Unit,
    onPickStudent: (ClassStudent) -> Unit,
) {
    val c = DeshTheme.colors
    val report = state.report
    var showAll by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(localDigits(report.card.students), R.string.class_stat_students, c.primarySoft, c.textBrand)
            StatTile(localDigits(report.playedThisWeek), R.string.class_stat_played, c.successSoft, c.successStrong)
            StatTile(
                localDigits(String.format(Locale.ROOT, "%.1f", report.averageScore)),
                R.string.class_stat_average,
                c.goldSoft,
                c.goldStrong,
            )
        }

        WorkCard(report.work, report.card.students, onSetWork)
        state.problem?.let {
            Text(it.text(), style = DeshTheme.typography.bodySmall, color = c.dangerStrong, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        MostMissed(report.mostMissed)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.class_students),
                style = DeshTheme.typography.titleSmall,
                color = c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (report.students.size > STUDENTS_SHOWN) {
                Text(
                    stringResource(if (showAll) R.string.class_students_less else R.string.class_students_all),
                    style = DeshTheme.typography.labelMedium,
                    color = c.textBrand,
                    modifier = Modifier.clickable(role = Role.Button) { showAll = !showAll }.padding(vertical = 6.dp),
                )
            }
        }
        if (report.students.isEmpty()) {
            SurfaceCard(Modifier.fillMaxWidth(), onClick = onShowCode) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.class_students_empty),
                        style = DeshTheme.typography.bodyMedium,
                        color = c.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(stringResource(R.string.class_students_code), style = DeshTheme.typography.labelMedium, color = c.textBrand)
                }
            }
        } else {
            val rounds = report.work?.rounds ?: 0
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (student in if (showAll) report.students else report.students.take(STUDENTS_SHOWN)) {
                    val done = rounds > 0 && student.roundsPassed >= rounds
                    StudentRow(
                        student = student,
                        name = student.displayName,
                        figure = if (rounds > 0) {
                            stringResource(R.string.class_rounds, localDigits(student.roundsPassed), localDigits(rounds))
                        } else {
                            stringResource(R.string.class_xp, localDigits(student.weekXp))
                        },
                        figureColor = if (done) c.successStrong else c.textSecondary,
                        onClick = { onPickStudent(student) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.StatTile(number: String, labelRes: Int, container: Color, content: Color) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(container, RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(number, style = DeshTheme.typography.headline, color = content, maxLines = 1)
        Text(
            stringResource(labelRes),
            style = DeshTheme.typography.caption,
            color = DeshTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/** The level the class works on and how many have passed it; a tap sets new work. */
@Composable
private fun WorkCard(work: ClassWork?, students: Int, onSetWork: () -> Unit) {
    val c = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onSetWork) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (work == null) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.class_work_none), style = DeshTheme.typography.labelLarge, color = c.textPrimary)
                    Text(stringResource(R.string.class_work_none_body), style = DeshTheme.typography.caption, color = c.textSecondary)
                }
                RowChevron()
            } else {
                LevelArt(work.levelNumber, 52.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.class_work_teacher, localDigits(work.levelNumber), work.title(isEnglish())),
                        style = DeshTheme.typography.labelLarge,
                        color = c.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(
                            R.string.class_work_passed,
                            dueText(work.dueOn),
                            localDigits(work.studentsPassed),
                            localDigits(students),
                        ),
                        style = DeshTheme.typography.caption,
                        color = c.textSecondary,
                    )
                    DeshProgressBar(
                        fraction = if (students > 0) work.studentsPassed.toFloat() / students else 0f,
                        modifier = Modifier.fillMaxWidth(),
                        color = c.success,
                    )
                }
            }
        }
    }
}

/** The questions most students got wrong, so the teacher knows what to talk through in class. */
@Composable
private fun MostMissed(questions: List<MissedQuestion>) {
    val c = DeshTheme.colors
    val english = isEnglish()
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(DeshIcons.BarChart), contentDescription = null, tint = c.coral, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.class_missed), style = DeshTheme.typography.titleSmall, color = c.textPrimary)
            }
            if (questions.isEmpty()) {
                Text(stringResource(R.string.class_missed_empty), style = DeshTheme.typography.bodySmall, color = c.textSecondary)
            }
            for (question in questions) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            question.prompt(english),
                            style = DeshTheme.typography.bodySmall,
                            color = c.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            stringResource(R.string.class_missed_percent, localDigits(question.wrongPercent)),
                            style = DeshTheme.typography.labelSmall,
                            color = c.coral,
                        )
                    }
                    DeshProgressBar(question.wrongPercent / 100f, Modifier.fillMaxWidth(), track = c.coralSoft, color = c.coral)
                }
            }
        }
    }
}

/** The settings of a class: its code, its work, the note, who may join, the board, and closing it. */
@Composable
private fun ManageSheet(
    report: ClassReport,
    busy: Boolean,
    onDismiss: () -> Unit,
    onShowCode: () -> Unit,
    onOpen: (TeacherSheet) -> Unit,
    onJoiningOpen: (Boolean) -> Unit,
    onShowBoard: (Boolean) -> Unit,
) {
    val c = DeshTheme.colors
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(stringResource(R.string.class_manage), style = DeshTheme.typography.titleLarge, color = c.textPrimary)
        DeshListRow(DeshIcons.QrCode2, stringResource(R.string.class_manage_code), subtitle = report.card.code, onClick = onShowCode) { RowChevron() }
        DeshListRow(DeshIcons.Edit, stringResource(R.string.class_manage_work), onClick = { onOpen(TeacherSheet.Work) }) { RowChevron() }
        DeshListRow(
            DeshIcons.Campaign,
            stringResource(R.string.class_manage_note),
            subtitle = report.note.ifBlank { stringResource(R.string.class_manage_note_empty) },
            onClick = { onOpen(TeacherSheet.Note) },
        ) { RowChevron() }
        DeshListRow(
            DeshIcons.PersonAdd,
            stringResource(R.string.class_manage_joining),
            subtitle = stringResource(R.string.class_manage_joining_body),
        ) { DeshSwitch(report.joiningOpen, if (busy) null else onJoiningOpen) }
        DeshListRow(
            DeshIcons.Group,
            stringResource(R.string.class_create_board),
            subtitle = stringResource(R.string.class_create_board_body),
        ) { DeshSwitch(report.showBoard, if (busy) null else onShowBoard) }
        DeshListRow(
            DeshIcons.Refresh,
            stringResource(R.string.class_manage_reset),
            subtitle = stringResource(R.string.class_manage_reset_body),
            onClick = { onOpen(TeacherSheet.ResetCode) },
        )
        DeshListRow(
            DeshIcons.Delete,
            stringResource(R.string.class_manage_delete),
            iconTint = c.dangerStrong,
            iconContainer = c.dangerSoft,
            onClick = { onOpen(TeacherSheet.Close) },
        )
    }
}

/** Picks the level the class works on next and how many days it gets. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkSheet(levels: List<DuelLevel>, current: Int?, onDismiss: () -> Unit, onSet: (level: Int, days: Int) -> Unit) {
    val c = DeshTheme.colors
    val english = isEnglish()
    var level by rememberSaveable { mutableStateOf(current) }
    var days by rememberSaveable { mutableIntStateOf(TeacherClassViewModel.WorkDays[1]) }
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(stringResource(R.string.class_setwork_title), style = DeshTheme.typography.titleLarge, color = c.textPrimary)
        Text(stringResource(R.string.class_setwork_level), style = DeshTheme.typography.caption, color = c.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in levels) {
                val title = if (english && option.titleEn.isNotBlank()) option.titleEn else option.titleBn
                DeshChip(
                    label = stringResource(R.string.class_level_chip, localDigits(option.number), title),
                    selected = option.number == level,
                    onClick = { level = option.number },
                )
            }
        }
        Text(stringResource(R.string.class_setwork_days), style = DeshTheme.typography.caption, color = c.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in TeacherClassViewModel.WorkDays) {
                DeshChip(
                    label = stringResource(R.string.class_setwork_days_option, localDigits(option)),
                    selected = option == days,
                    onClick = { days = option },
                )
            }
        }
        DeshButton(
            stringResource(R.string.class_setwork_action),
            { level?.let { onSet(it, days) } },
            Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = level != null,
        )
    }
}

/** The one line a teacher leaves for the class. */
@Composable
private fun NoteSheet(note: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(note) }
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(stringResource(R.string.class_manage_note), style = DeshTheme.typography.titleLarge, color = DeshTheme.colors.textPrimary)
        DeshTextField(
            value = text,
            onValueChange = { text = it.take(TeacherClassViewModel.NOTE_MAX) },
            label = stringResource(R.string.class_manage_note),
            placeholder = stringResource(R.string.class_manage_note_empty),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        DeshButton(stringResource(R.string.class_note_save), { onSave(text) }, Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}
