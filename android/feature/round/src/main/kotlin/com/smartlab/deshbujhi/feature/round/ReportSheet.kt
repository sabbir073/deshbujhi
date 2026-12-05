package com.smartlab.deshbujhi.feature.round

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PracticeRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ReportReason
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The server takes at most this many characters of detail. */
private const val MAX_DETAIL = 500

enum class ReportStatus { Idle, Sending, Sent, Failed }

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val practice: PracticeRepository,
) : ViewModel() {

    private val _status = MutableStateFlow(ReportStatus.Idle)
    val status: StateFlow<ReportStatus> = _status.asStateFlow()

    fun send(questionId: String, reason: ReportReason, detail: String) {
        if (_status.value == ReportStatus.Sending) return
        _status.value = ReportStatus.Sending
        viewModelScope.launch {
            _status.value = try {
                practice.report(questionId, reason, detail)
                ReportStatus.Sent
            } catch (_: AppError) {
                ReportStatus.Failed
            }
        }
    }

    /** Makes the sheet ready for the next question. */
    fun reset() {
        _status.value = ReportStatus.Idle
    }
}

/** Lets the player tell the reviewers what is wrong with the question [questionId]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReportSheet(
    questionId: String,
    onDismiss: () -> Unit,
    onSent: () -> Unit,
    viewModel: ReportViewModel = hiltViewModel(),
) {
    val colors = DeshTheme.colors
    val status by viewModel.status.collectAsStateWithLifecycle()
    var reason by rememberSaveable(questionId) { mutableStateOf(ReportReason.WRONG_ANSWER) }
    var detail by rememberSaveable(questionId) { mutableStateOf("") }

    LaunchedEffect(status) {
        if (status == ReportStatus.Sent) {
            viewModel.reset()
            onSent()
        }
    }

    DeshBottomSheet(
        onDismiss = {
            viewModel.reset()
            onDismiss()
        },
        horizontalAlignment = androidx.compose.ui.Alignment.Start,
    ) {
        Text(stringResource(R.string.report_title), style = DeshTheme.typography.headline, color = colors.textPrimary)
        Text(stringResource(R.string.report_question), style = DeshTheme.typography.labelLarge, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReportReason.entries.forEach { option ->
                DeshChip(stringResource(option.label), selected = option == reason, onClick = { reason = option })
            }
        }
        DetailField(detail, onChange = { detail = it.take(MAX_DETAIL) })
        Text(
            stringResource(if (status == ReportStatus.Failed) R.string.report_failed else R.string.report_note),
            style = DeshTheme.typography.bodySmall,
            color = if (status == ReportStatus.Failed) colors.dangerStrong else colors.textTertiary,
        )
        DeshButton(
            text = stringResource(R.string.report_send),
            onClick = { viewModel.send(questionId, reason, detail) },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = status != ReportStatus.Sending,
        )
    }
}

@Composable
private fun DetailField(value: String, onChange: (String) -> Unit) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val label = stringResource(R.string.report_detail_label)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .background(colors.canvas, shape)
            .border(2.dp, colors.primary, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = DeshTheme.typography.caption, color = colors.textBrand)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = DeshTheme.typography.bodyMedium.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            maxLines = 4,
            decorationBox = { field ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            stringResource(R.string.report_detail_hint),
                            style = DeshTheme.typography.bodyMedium,
                            color = colors.textTertiary,
                        )
                    }
                    field()
                }
            },
        )
    }
}

private val ReportReason.label: Int
    @StringRes get() = when (this) {
        ReportReason.WRONG_ANSWER -> R.string.report_reason_wrong_answer
        ReportReason.OUTDATED -> R.string.report_reason_outdated
        ReportReason.TYPO -> R.string.report_reason_typo
        ReportReason.UNCLEAR -> R.string.report_reason_unclear
        ReportReason.BROKEN_SOURCE -> R.string.report_reason_broken_source
        ReportReason.OTHER -> R.string.report_reason_other
    }
