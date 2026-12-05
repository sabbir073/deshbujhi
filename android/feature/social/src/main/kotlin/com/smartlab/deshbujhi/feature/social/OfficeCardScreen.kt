package com.smartlab.deshbujhi.feature.social

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.CollectionRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.TopicArt
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.component.topicBrush
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Office
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val HeroShape = RoundedCornerShape(28.dp)
private val SectionShape = RoundedCornerShape(20.dp)

sealed interface OfficeCardUiState {
    data object Loading : OfficeCardUiState

    data class Failed(val offline: Boolean) : OfficeCardUiState

    /** The office was taken out of the directory. */
    data object Gone : OfficeCardUiState

    data class Ready(val office: Office) : OfficeCardUiState
}

@HiltViewModel
class OfficeCardViewModel @Inject constructor(
    private val collection: CollectionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<OfficeCardUiState>(OfficeCardUiState.Loading)
    val state: StateFlow<OfficeCardUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load(key: String) {
        if (loadJob?.isActive == true || _state.value is OfficeCardUiState.Ready) return
        loadJob = viewModelScope.launch {
            _state.value = OfficeCardUiState.Loading
            _state.value = try {
                collection.office(key)?.let { OfficeCardUiState.Ready(it) } ?: OfficeCardUiState.Gone
            } catch (e: AppError) {
                OfficeCardUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }
}

/** One office: what it does, when to go or call, and where the facts come from. */
@Composable
fun OfficeCardRoute(
    officeKey: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OfficeCardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(officeKey) { viewModel.load(officeKey) }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.office_card_title), onClose, stringResource(R.string.office_close), close = true)
        when (val s = state) {
            OfficeCardUiState.Loading -> LoadingScreen()
            is OfficeCardUiState.Failed -> MessageScreen(
                title = stringResource(if (s.offline) R.string.social_offline_title else R.string.social_error_title),
                message = stringResource(if (s.offline) R.string.social_offline_body else R.string.social_error_body),
                actionLabel = stringResource(R.string.social_retry),
                onAction = { viewModel.load(officeKey) },
            )
            OfficeCardUiState.Gone -> MessageScreen(
                title = stringResource(R.string.office_gone_title),
                message = stringResource(R.string.office_gone_body),
                actionLabel = stringResource(R.string.office_close),
                onAction = onClose,
            )
            is OfficeCardUiState.Ready -> OfficeCard(s.office)
        }
    }
}

@Composable
private fun OfficeCard(office: Office) {
    val colors = DeshTheme.colors
    val context = LocalContext.current
    val english = LocalConfiguration.current.locales[0].language == "en"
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
                .softShadow(HeroShape, raised = true)
                .clip(HeroShape)
                .background(topicBrush(office.levelNumber))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TopicArt(office.levelNumber, 120.dp)
            Text(
                localName(office.nameBn, office.nameEn).orEmpty(),
                style = DeshTheme.typography.headline,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            RarityBadge(office.rarity)
        }
        Section(
            iconRes = DeshIcons.TaskAlt,
            tint = colors.success,
            title = stringResource(R.string.office_does),
            lines = if (english) office.doesEn else office.doesBn,
        )
        Section(
            iconRes = DeshIcons.Info,
            tint = colors.info,
            title = localName(office.whenTitleBn, office.whenTitleEn).orEmpty(),
            lines = if (english) office.whenEn else office.whenBn,
        )
        Source(
            title = localName(office.sourceTitleBn, office.sourceTitleEn).orEmpty(),
            onOpen = if (office.sourceUrl.isEmpty()) null else ({ context.openLink(office.sourceUrl) }),
        )
    }
}

@Composable
private fun Section(@DrawableRes iconRes: Int, tint: Color, title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(SectionShape)
            .clip(SectionShape)
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(iconRes), null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                title,
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() },
            )
        }
        lines.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(DeshIcons.Check), null, tint = tint, modifier = Modifier.padding(top = 3.dp).size(16.dp))
                Text(line, style = DeshTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        }
    }
}

/** Where the facts come from. It opens the source in the browser when the source is online. */
@Composable
private fun Source(title: String, onOpen: (() -> Unit)?) {
    if (title.isBlank()) return
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SectionShape)
            .background(colors.primarySoft)
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(DeshIcons.Gavel), null, tint = colors.textBrand, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.office_source), style = DeshTheme.typography.caption, color = colors.textBrand)
            Text(title, style = DeshTheme.typography.labelLarge, color = colors.textPrimary)
        }
        if (onOpen != null) {
            Icon(painterResource(DeshIcons.NorthEast), null, tint = colors.textBrand, modifier = Modifier.size(20.dp))
        }
    }
}

private fun Context.openLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // A phone without a browser has nowhere to open the source.
    }
}
