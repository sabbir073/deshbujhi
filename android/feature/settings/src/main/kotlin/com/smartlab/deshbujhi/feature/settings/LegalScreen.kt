package com.smartlab.deshbujhi.feature.settings

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar

/** The two legal texts the app carries. The same words stand on the website. */
enum class LegalText(@StringRes internal val title: Int, @RawRes internal val body: Int) {
    Privacy(R.string.legal_privacy, R.raw.legal_privacy),
    Terms(R.string.legal_terms, R.raw.legal_terms),
}

/**
 * The privacy policy or the terms of use, read inside the app in the language the app
 * runs in. The text is written by `web/app-legal.mjs` from the pages of the website.
 */
@Composable
fun LegalRoute(text: LegalText, onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = DeshTheme.colors
    val links = TextLinkStyles(SpanStyle(color = colors.primary, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline))
    // Read again when the language changes: the phone then picks the other file.
    val body = remember(text, LocalConfiguration.current, links) {
        val html = context.resources.openRawResource(text.body).bufferedReader().use { it.readText() }
        AnnotatedString.fromHtml(withoutHeadline(html), linkStyles = links)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(text.title), onBack, stringResource(R.string.settings_back))
        Text(
            text = body,
            style = DeshTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}

/** The page starts with its name, which the top bar already shows. */
internal fun withoutHeadline(html: String): String = html.replaceFirst(Regex("^\\s*<h1>.*?</h1>\\s*", RegexOption.DOT_MATCHES_ALL), "")
