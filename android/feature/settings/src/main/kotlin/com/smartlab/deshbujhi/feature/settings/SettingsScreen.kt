package com.smartlab.deshbujhi.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.DeshSwitch
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localClockTime
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ThemeChoice

/** The language codes the app can be shown in. */
const val LANGUAGE_BANGLA = "bn"
const val LANGUAGE_ENGLISH = "en"

private enum class Sheet { Account, Language, Theme }

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenReminder: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenLegal: (LegalText) -> Unit,
    onOpenClasses: () -> Unit,
    onDeleteAccount: () -> Unit,
    /** The phone was signed out, so the app starts over as a new guest. */
    onSignedOut: () -> Unit,
    onChangeLanguage: (language: String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    val english = isEnglish()

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.settings_title), onBack, stringResource(R.string.settings_back))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Section(R.string.settings_section_account) {
                DeshListRow(
                    iconRes = DeshIcons.Person,
                    title = stringResource(R.string.settings_google),
                    subtitle = state.email?.let(::maskEmail) ?: stringResource(R.string.settings_google_guest),
                    onClick = { sheet = Sheet.Account },
                ) { RowChevron() }
                DeshListRow(
                    iconRes = DeshIcons.School,
                    title = stringResource(R.string.settings_classes),
                    subtitle = stringResource(R.string.settings_classes_body),
                    onClick = onOpenClasses,
                ) { RowChevron() }
            }
            Section(R.string.settings_section_play) {
                val reminder = state.reminder
                DeshListRow(
                    iconRes = DeshIcons.Notifications,
                    title = stringResource(R.string.settings_reminder),
                    subtitle = when {
                        reminder == null -> null
                        reminder.enabled -> stringResource(R.string.settings_reminder_daily, localClockTime(reminder.minuteOfDay, short = true))
                        else -> stringResource(R.string.settings_reminder_off)
                    },
                    onClick = onOpenReminder,
                ) { RowChevron() }
                ToggleRow(DeshIcons.VolumeUp, R.string.settings_sound, R.string.settings_sound_body, state.feel.sound, viewModel::setSound)
                ToggleRow(DeshIcons.MobileVibrate, R.string.settings_haptics, R.string.settings_haptics_body, state.feel.haptics, viewModel::setHaptics)
            }
            Section(R.string.settings_section_look) {
                DeshListRow(
                    iconRes = DeshIcons.Language,
                    title = stringResource(R.string.settings_language),
                    subtitle = stringResource(if (english) R.string.settings_language_en else R.string.settings_language_bn),
                    onClick = { sheet = Sheet.Language },
                ) { RowChevron() }
                DeshListRow(
                    iconRes = DeshIcons.Visibility,
                    title = stringResource(R.string.settings_theme),
                    subtitle = stringResource(state.feel.theme.label()),
                    onClick = { sheet = Sheet.Theme },
                ) { RowChevron() }
            }
            Section(R.string.settings_section_other) {
                DeshListRow(
                    iconRes = DeshIcons.Gavel,
                    title = stringResource(R.string.settings_sources),
                    subtitle = stringResource(R.string.settings_sources_body),
                    onClick = onOpenSources,
                ) { RowChevron() }
                DeshListRow(
                    iconRes = DeshIcons.Help,
                    title = stringResource(R.string.settings_help),
                    onClick = onOpenHelp,
                ) { RowChevron() }
                DeshListRow(
                    iconRes = DeshIcons.Lock,
                    title = stringResource(R.string.legal_privacy),
                    onClick = { onOpenLegal(LegalText.Privacy) },
                ) { RowChevron() }
                DeshListRow(
                    iconRes = DeshIcons.MenuBook,
                    title = stringResource(R.string.legal_terms),
                    onClick = { onOpenLegal(LegalText.Terms) },
                ) { RowChevron() }
            }
            Text(
                stringResource(R.string.settings_version, localDigits(appVersionName())),
                style = DeshTheme.typography.caption,
                color = DeshTheme.colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }

    when (sheet) {
        Sheet.Account -> AccountSheet(
            state = state,
            onDismiss = { sheet = null },
            onSignIn = {
                sheet = null
                onSignIn()
            },
            onSignOut = viewModel::signOut,
            onDelete = {
                sheet = null
                onDeleteAccount()
            },
        )
        Sheet.Language -> ChoiceSheet(
            title = stringResource(R.string.settings_language),
            note = stringResource(R.string.settings_language_note),
            choices = listOf(
                LANGUAGE_BANGLA to stringResource(R.string.settings_language_bn),
                LANGUAGE_ENGLISH to stringResource(R.string.settings_language_en),
            ),
            selected = if (english) LANGUAGE_ENGLISH else LANGUAGE_BANGLA,
            onChoose = { language ->
                sheet = null
                if ((language == LANGUAGE_ENGLISH) != english) onChangeLanguage(language)
            },
            onDismiss = { sheet = null },
        )
        Sheet.Theme -> ChoiceSheet(
            title = stringResource(R.string.settings_theme),
            note = null,
            choices = ThemeChoice.entries.map { it to stringResource(it.label()) },
            selected = state.feel.theme,
            onChoose = { theme ->
                sheet = null
                viewModel.setTheme(theme)
            },
            onDismiss = { sheet = null },
        )
        null -> Unit
    }
}

private fun ThemeChoice.label(): Int = when (this) {
    ThemeChoice.SYSTEM -> R.string.settings_theme_system
    ThemeChoice.LIGHT -> R.string.settings_theme_light
    ThemeChoice.DARK -> R.string.settings_theme_dark
}

@Composable
private fun appVersionName(): String {
    val context = LocalContext.current
    return runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
}

/** A labelled group of rows on one white card. */
@Composable
private fun Section(label: Int, rows: @Composable () -> Unit) {
    Text(
        stringResource(label),
        style = DeshTheme.typography.labelMedium,
        color = DeshTheme.colors.textBrand,
        modifier = Modifier.padding(top = 4.dp),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DeshTheme.colors.surface)
            .padding(vertical = 4.dp),
    ) {
        rows()
    }
}

@Composable
private fun ToggleRow(icon: Int, title: Int, body: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    DeshListRow(
        iconRes = icon,
        title = stringResource(title),
        subtitle = stringResource(body),
        onClick = { onChange(!checked) },
    ) {
        // The whole row toggles, so the switch itself only shows the state.
        DeshSwitch(checked, onCheckedChange = null)
    }
}

@Composable
private fun AccountSheet(
    state: SettingsUiState,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = DeshTheme.colors
    DeshBottomSheet(onDismiss) {
        val email = state.email
        if (state.isGuest || email == null) {
            Mascot(MascotPose.Wave, 110.dp)
            Text(stringResource(R.string.account_guest_title), style = DeshTheme.typography.titleLarge, color = c.textPrimary, textAlign = TextAlign.Center)
            Text(stringResource(R.string.account_guest_body), style = DeshTheme.typography.bodyMedium, color = c.textSecondary, textAlign = TextAlign.Center)
            if (state.canSignIn) {
                DeshButton(
                    stringResource(R.string.account_sign_in),
                    onSignIn,
                    Modifier.fillMaxWidth(),
                    style = DeshButtonStyle.Neutral,
                    iconRes = DeshIcons.Google,
                    tintIcon = false,
                )
            }
        } else {
            Text(stringResource(R.string.settings_google), style = DeshTheme.typography.titleLarge, color = c.textPrimary)
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(c.primarySoft, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(stringResource(R.string.account_signed_in_as), style = DeshTheme.typography.caption, color = c.textSecondary)
                Text(email, style = DeshTheme.typography.latinLabel, color = c.textPrimary)
            }
            Text(stringResource(R.string.account_sign_out_note), style = DeshTheme.typography.bodySmall, color = c.textSecondary, textAlign = TextAlign.Center)
            DeshButton(
                stringResource(R.string.account_sign_out),
                onSignOut,
                Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Neutral,
                iconRes = DeshIcons.Logout,
                enabled = !state.signingOut,
            )
        }
        DeshButton(
            stringResource(R.string.account_delete),
            onDelete,
            style = DeshButtonStyle.Ghost,
            size = DeshButtonSize.Medium,
            contentColor = c.dangerStrong,
        )
    }
}

/** A sheet to pick one of a few options, with a tick on the current one. */
@Composable
private fun <T> ChoiceSheet(
    title: String,
    note: String?,
    choices: List<Pair<T, String>>,
    selected: T,
    onChoose: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = DeshTheme.colors
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(title, style = DeshTheme.typography.titleLarge, color = c.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((value, label) in choices) {
                val chosen = value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (chosen) c.primarySoft else c.surfaceMuted)
                        .clickable(role = Role.RadioButton) { onChoose(value) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        label,
                        style = DeshTheme.typography.titleSmall,
                        color = if (chosen) c.textBrand else c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Box(Modifier.size(22.dp)) {
                        if (chosen) Icon(painterResource(DeshIcons.Check), contentDescription = null, tint = c.textBrand)
                    }
                }
            }
        }
        if (note != null) Text(note, style = DeshTheme.typography.bodySmall, color = c.textSecondary)
    }
}
