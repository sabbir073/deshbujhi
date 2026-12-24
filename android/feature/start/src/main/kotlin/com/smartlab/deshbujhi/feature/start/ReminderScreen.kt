package com.smartlab.deshbujhi.feature.start

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localClockTime
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MINUTES_PER_HOUR = 60

data class ReminderUiState(
    val minuteOfDay: Int = ReminderSettings.DEFAULT_MINUTE_OF_DAY,
    /** True once the answer is saved and the screen can close. */
    val answered: Boolean = false,
)

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val settings: AppSettingsRepository,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    private val _state = MutableStateFlow(ReminderUiState())
    val state: StateFlow<ReminderUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = settings.reminder()
            _state.update { it.copy(minuteOfDay = saved.minuteOfDay) }
        }
    }

    fun changeTime(hour: Int, minute: Int) = _state.update { it.copy(minuteOfDay = hour * MINUTES_PER_HOUR + minute) }

    /** Saves the choice. [enabled] is false when the player said no, or refused notifications. */
    fun answer(enabled: Boolean) {
        viewModelScope.launch {
            val minuteOfDay = _state.value.minuteOfDay
            settings.saveReminder(enabled, minuteOfDay)
            if (enabled) scheduler.schedule(minuteOfDay) else scheduler.cancel()
            _state.update { it.copy(answered = true) }
        }
    }
}

@Composable
fun ReminderRoute(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: ReminderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(state.answered) { if (state.answered) onDone() }

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.answer(enabled = granted)
    }

    ReminderScreen(
        minuteOfDay = state.minuteOfDay,
        onChangeTime = viewModel::changeTime,
        onEnable = {
            // Before Android 13 an app may post notifications without asking.
            val mustAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (mustAsk) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else viewModel.answer(enabled = true)
        },
        onSkip = { viewModel.answer(enabled = false) },
        onBack = onBack,
    )
}

@Composable
private fun ReminderScreen(
    minuteOfDay: Int,
    onChangeTime: (hour: Int, minute: Int) -> Unit,
    onEnable: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val time = localClockTime(minuteOfDay)
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    ScenePage(
        sheetTop = 470.dp,
        scene = {
            LandscapeScene(
                level = 1,
                palette = ScenePalette.Night,
                sunX = 206f,
                sunAbove = 190f,
                sunRadius = 84f,
                landmarkX = 140f,
                palmX = null,
                ground = 56f,
                pose = MascotPose.Sleep,
                poseSize = 124.dp,
            )
        },
        header = {
            Column {
                // Leaves the reminder as it was; "not now" below is the answer that turns it off.
                DeshTopBar(stringResource(R.string.start_reminder_bar), onBack, stringResource(R.string.start_back), contentColor = Color.White)
                SampleNotification(time)
            }
        },
        footer = {
            DeshButton(stringResource(R.string.start_reminder_enable), onEnable, Modifier.fillMaxWidth())
            DeshButton(stringResource(R.string.start_reminder_skip), onSkip, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        },
        spacing = 18.dp,
    ) {
        HeadlineAndBody(
            headline = stringResource(R.string.start_reminder_title),
            body = stringResource(R.string.start_reminder_body),
        )
        TimeRow(time, onClick = { pickingTime = true })
    }

    if (pickingTime) {
        TimeDialog(
            minuteOfDay = minuteOfDay,
            onPick = { hour, minute ->
                onChangeTime(hour, minute)
                pickingTime = false
            },
            onDismiss = { pickingTime = false },
        )
    }
}

/** The time of the reminder, which a tap changes. */
@Composable
private fun TimeRow(time: String, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(DeshIcons.Schedule)
            Text(
                stringResource(R.string.start_reminder_at, time),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painterResource(DeshIcons.Edit),
                contentDescription = stringResource(R.string.start_reminder_change),
                tint = colors.textBrand,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** A picture of the reminder as it will look in the notification shade. */
@Composable
private fun SampleNotification(time: String) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .background(colors.canvas, Radius.lg)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).background(colors.primary, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(DeshIcons.LocalFireDepartmentFilled), null, tint = colors.gold, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(
                stringResource(R.string.start_reminder_sample_source, time),
                style = DeshTheme.typography.caption,
                color = colors.textTertiary,
            )
            Text(
                stringResource(R.string.start_reminder_sample_text),
                style = DeshTheme.typography.labelMedium,
                color = colors.textPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(minuteOfDay: Int, onPick: (hour: Int, minute: Int) -> Unit, onDismiss: () -> Unit) {
    val picker = rememberTimePickerState(
        initialHour = minuteOfDay / MINUTES_PER_HOUR,
        initialMinute = minuteOfDay % MINUTES_PER_HOUR,
        is24Hour = false,
    )
    DeshDialog(onDismiss) {
        Text(
            stringResource(R.string.start_reminder_change),
            style = DeshTheme.typography.titleMedium,
            color = DeshTheme.colors.textPrimary,
        )
        TimePicker(picker)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeshButton(
                text = stringResource(R.string.start_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = DeshButtonStyle.Neutral,
                size = DeshButtonSize.Medium,
            )
            DeshButton(
                text = stringResource(R.string.start_ok),
                onClick = { onPick(picker.hour, picker.minute) },
                modifier = Modifier.weight(1f),
                size = DeshButtonSize.Medium,
            )
        }
    }
}

