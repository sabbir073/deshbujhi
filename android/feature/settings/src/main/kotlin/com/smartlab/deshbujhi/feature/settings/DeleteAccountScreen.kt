package com.smartlab.deshbujhi.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BannerScene
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette

/**
 * The last step before an account is deleted: what goes, how long it can still
 * come back, and a word to type so it cannot happen by a slip of the thumb.
 */
@Composable
fun DeleteAccountRoute(
    onBack: () -> Unit,
    /** The account is gone from this phone, so the app starts over as a new guest. */
    onDeleted: () -> Unit,
    viewModel: DeleteAccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = DeshTheme.colors
    val word = stringResource(R.string.delete_confirm_word)
    // A phone without a Bangla keyboard can type the English word instead.
    val typed = state.typed.trim()
    val confirmed = typed.equals(word, ignoreCase = true) || typed.equals(CONFIRM_WORD_LATIN, ignoreCase = true)

    LaunchedEffect(state.deleted) { if (state.deleted) onDeleted() }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        DeshTopBar(stringResource(R.string.delete_title), onBack, stringResource(R.string.settings_back))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BannerScene(
                Modifier.fillMaxWidth().height(170.dp).clip(Radius.xl),
                palette = scenePalette(ScenePalette.Late),
                pose = MascotPose.Sad,
                poseSize = 120.dp,
            )
            Text(stringResource(R.string.delete_headline), style = DeshTheme.typography.headline, color = c.textPrimary, modifier = Modifier.fillMaxWidth())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.dangerSoft, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.delete_what), style = DeshTheme.typography.titleSmall, color = c.dangerStrong)
                for (item in listOf(R.string.delete_item_profile, R.string.delete_item_progress, R.string.delete_item_social)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(painterResource(DeshIcons.Delete), contentDescription = null, tint = c.dangerStrong, modifier = Modifier.size(18.dp))
                        Text(stringResource(item), style = DeshTheme.typography.bodyMedium, color = c.textPrimary)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(painterResource(DeshIcons.History), contentDescription = null, tint = c.info, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(if (state.isGuest) R.string.delete_guest_note else R.string.delete_grace),
                    style = DeshTheme.typography.bodySmall,
                    color = c.textPrimary,
                )
            }

            ConfirmField(
                label = stringResource(R.string.delete_confirm_label, if (word == CONFIRM_WORD_LATIN) word else "$word / $CONFIRM_WORD_LATIN"),
                value = state.typed,
                onChange = viewModel::type,
                enabled = !state.deleting,
            )

            val problem = state.problem
            if (problem != null) {
                Text(
                    stringResource(
                        if (problem == DeleteAccountUiState.Problem.OFFLINE) R.string.delete_problem_offline else R.string.delete_problem_other,
                    ),
                    style = DeshTheme.typography.bodySmall,
                    color = c.dangerStrong,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DeshButton(
                stringResource(R.string.delete_action),
                viewModel::delete,
                Modifier.fillMaxWidth(),
                style = DeshButtonStyle.Danger,
                enabled = confirmed && !state.deleting,
            )
            DeshButton(stringResource(R.string.delete_cancel), onBack, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
}

private const val CONFIRM_WORD_LATIN = "DELETE"

@Composable
private fun ConfirmField(label: String, value: String, onChange: (String) -> Unit, enabled: Boolean) {
    val c = DeshTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(16.dp))
            .border(2.dp, c.danger, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(label, style = DeshTheme.typography.caption, color = c.dangerStrong)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            textStyle = DeshTheme.typography.bodyLarge.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.danger),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
        )
    }
}
