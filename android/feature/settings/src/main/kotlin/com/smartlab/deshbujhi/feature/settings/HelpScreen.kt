package com.smartlab.deshbujhi.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StatePill
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.softShadow

private val Faq = listOf(
    R.string.help_q_pass to R.string.help_a_pass,
    R.string.help_q_timer to R.string.help_a_timer,
    R.string.help_q_reset to R.string.help_a_reset,
    R.string.help_q_report to R.string.help_a_report,
    R.string.help_q_privacy to R.string.help_a_privacy,
)

/** The common questions with a search, and a way to write to the team. */
@Composable
fun HelpRoute(onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    // The first answer is open, as in the design; -1 means all are closed.
    var open by rememberSaveable { mutableStateOf(0) }
    val context = LocalContext.current
    val email = stringResource(R.string.help_email)
    val subject = stringResource(R.string.help_email_subject)

    val entries = Faq.map { (question, answer) -> stringResource(question) to stringResource(answer) }
    val wanted = query.trim()
    val shown = entries.withIndex().filter { (_, qa) ->
        wanted.isEmpty() || qa.first.contains(wanted, ignoreCase = true) || qa.second.contains(wanted, ignoreCase = true)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        DeshTopBar(stringResource(R.string.help_title), onBack, stringResource(R.string.settings_back))
        SearchField(query, onChange = { query = it }, Modifier.padding(horizontal = 24.dp))
        if (shown.isEmpty()) {
            StateScreen(
                pose = MascotPose.Think,
                title = stringResource(R.string.help_none_title),
                message = stringResource(R.string.help_none_body),
                modifier = Modifier.weight(1f),
                pill = StatePill(DeshIcons.Search, "“$wanted”"),
                actionLabel = stringResource(R.string.help_none_clear),
                onAction = { query = "" },
            )
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for ((index, qa) in shown) {
                    FaqCard(qa.first, qa.second, expanded = open == index, onToggle = { open = if (open == index) -1 else index })
                }
            }
        }
        WriteToUs(
            onClick = {
                val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                }
                try {
                    context.startActivity(mail)
                } catch (_: ActivityNotFoundException) {
                    // A phone without a mail app: the address is on the web page too.
                }
            },
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = DeshTheme.colors
    val hint = stringResource(R.string.help_search)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, Radius.full)
            .border(1.5.dp, c.border, Radius.full)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(DeshIcons.Search), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
        BasicTextField(
            value = value,
            onValueChange = { onChange(it.take(MAX_QUERY)) },
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            singleLine = true,
            textStyle = DeshTheme.typography.bodyLarge.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.primary),
            decorationBox = { field ->
                Box {
                    if (value.isEmpty()) Text(hint, style = DeshTheme.typography.bodyLarge, color = c.textTertiary)
                    field()
                }
            },
        )
    }
}

@Composable
private fun FaqCard(question: String, answer: String, expanded: Boolean, onToggle: () -> Unit) {
    val c = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (expanded) Modifier.softShadow(shape) else Modifier)
            .clip(shape)
            .background(c.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(if (expanded) R.string.help_collapse else R.string.help_expand),
                onClick = onToggle,
            )
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(question, style = DeshTheme.typography.labelLarge, color = c.textPrimary, modifier = Modifier.weight(1f))
            Icon(
                painterResource(if (expanded) DeshIcons.Remove else DeshIcons.Add),
                contentDescription = null,
                tint = c.textBrand,
                modifier = Modifier.size(22.dp),
            )
        }
        AnimatedVisibility(expanded) {
            Text(answer, style = DeshTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun WriteToUs(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = DeshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.primarySoft)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(DeshIcons.Mail), contentDescription = null, tint = c.textBrand, modifier = Modifier.size(22.dp))
        Text(stringResource(R.string.help_more), style = DeshTheme.typography.labelLarge, color = c.textBrand)
    }
}

private const val MAX_QUERY = 40
