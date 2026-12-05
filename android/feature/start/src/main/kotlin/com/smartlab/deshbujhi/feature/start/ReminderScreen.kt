package com.smartlab.deshbujhi.feature.start

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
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
    )
}

@Composable
private fun ReminderScreen(
    minuteOfDay: Int,
    onChangeTime: (hour: Int, minute: Int) -> Unit,
    onEnable: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = DeshTheme.colors
    val time = reminderTimeText(minuteOfDay)
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PicturePanel(PanelTint.Violet, 320.dp, gap = 16.dp) {
                SampleNotification(time)
                Mascot(MascotPose.Sleep, 160.dp)
            }
            HeadlineAndBody(
                headline = stringResource(R.string.start_reminder_title),
                body = stringResource(R.string.start_reminder_body),
            )
            Row(
                modifier = Modifier
                    .clip(Radius.full)
                    .background(colors.primarySoft)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.start_reminder_change)) { pickingTime = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(painterResource(DeshIcons.Schedule), null, tint = colors.textBrand, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(R.string.start_reminder_at, time),
                    style = DeshTheme.typography.labelMedium,
                    color = colors.textBrand,
                )
                Icon(painterResource(DeshIcons.Edit), null, tint = colors.textBrand, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.size(12.dp))
        DeshButton(stringResource(R.string.start_reminder_enable), onEnable, Modifier.fillMaxWidth())
        Spacer(Modifier.size(12.dp))
        DeshButton(stringResource(R.string.start_reminder_skip), onSkip, Modifier.fillMaxWidth(), style = DeshButtonStyle.Ghost)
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

/** A picture of the reminder as it will look in the notification shade. */
@Composable
private fun SampleNotification(time: String) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 22.dp)
            .fillMaxWidth()
            .softShadow(shape, raised = true)
            .background(colors.surface, shape)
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

/** The time as people say it: "রাত ৮:০০" in Bangla, "8:00 PM" in English. */
@Composable
private fun reminderTimeText(minuteOfDay: Int): String {
    val hour = minuteOfDay / MINUTES_PER_HOUR
    val minute = minuteOfDay % MINUTES_PER_HOUR
    val hourOnClock = (hour % HOURS_ON_CLOCK).let { if (it == 0) HOURS_ON_CLOCK else it }
    val clock = localDigits(String.format(Locale.ROOT, "%d:%02d", hourOnClock, minute))
    val partOfDay = when (hour) {
        in 0..3 -> R.string.start_time_late_night
        in 4..11 -> R.string.start_time_morning
        in 12..14 -> R.string.start_time_noon
        in 15..17 -> R.string.start_time_afternoon
        in 18..19 -> R.string.start_time_evening
        else -> R.string.start_time_night
    }
    return stringResource(partOfDay, clock)
}

private const val HOURS_ON_CLOCK = 12
