package com.smartlab.deshbujhi.feature.social

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.CollectionRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onStatus
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Office
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

    when (val s = state) {
        is OfficeCardUiState.Ready -> OfficeCard(s.office, onClose, modifier)
        else -> Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
            DeshTopBar(stringResource(R.string.office_card_title), onClose, stringResource(R.string.social_back))
            when (s) {
                is OfficeCardUiState.Failed -> FailedScreen(offline = s.offline, onRetry = { viewModel.load(officeKey) })
                OfficeCardUiState.Gone -> MessageScreen(
                    title = stringResource(R.string.office_gone_title),
                    message = stringResource(R.string.office_gone_body),
                    actionLabel = stringResource(R.string.office_close),
                    onAction = onClose,
                )
                else -> LoadingScreen()
            }
        }
    }
}

@Composable
private fun OfficeCard(office: Office, onClose: () -> Unit, modifier: Modifier) {
    val colors = DeshTheme.colors
    val context = LocalContext.current
    val english = LocalConfiguration.current.locales[0].language == "en"
    val name = localName(office.nameBn, office.nameEn).orEmpty()
    val chooserTitle = stringResource(R.string.col_share)
    val shareText = stringResource(R.string.office_share_text, name, localName(office.summaryBn, office.summaryEn).orEmpty())
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) ShareSheet(Shareable.Made(Shareable.Kind.OFFICE, office.key), shareText, onDismiss = { sharing = false })
    ScenePage(
        sheetTop = 346.dp,
        modifier = modifier,
        spacing = 18.dp,
        scene = { LandscapeScene(office.levelNumber, sunX = 206f, landmarkX = 206f, landmarkScale = 1f, palmX = 44f) },
        header = {
            DeshTopBar("", onClose, stringResource(R.string.social_back), contentColor = Color.White) {
                HeroIconButton(DeshIcons.Share, chooserTitle, onClick = { sharing = true })
            }
        },
        // The first number of a hotline can be called straight away.
        footer = office.hotline.takeIf { it.isNotBlank() }?.let { hotline ->
            {
                DeshButton(
                    stringResource(R.string.office_call, localDigits(hotline.westernDigits())),
                    onClick = { context.open(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", hotline.westernDigits(), null))) },
                    Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        Column {
            Text(name, style = DeshTheme.typography.headline, color = colors.textPrimary, modifier = Modifier.semantics { heading() })
            RarityLine(office.rarity, long = true)
        }
        Section(stringResource(R.string.office_does), if (english) office.doesEn else office.doesBn, ticks = true)
        Section(
            localName(office.whenTitleBn, office.whenTitleEn).orEmpty(),
            if (english) office.whenEn else office.whenBn,
            ticks = false,
        )
        Source(
            title = localName(office.sourceTitleBn, office.sourceTitleEn).orEmpty(),
            onOpen = if (office.sourceUrl.isEmpty()) null else ({ context.open(Intent(Intent.ACTION_VIEW, Uri.parse(office.sourceUrl))) }),
        )
    }
}

@Composable
private fun Section(title: String, lines: List<String>, ticks: Boolean) {
    if (lines.isEmpty()) return
    val colors = DeshTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = DeshTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier.semantics { heading() },
        )
        lines.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (ticks) {
                    Box(Modifier.padding(top = 2.dp).size(20.dp).background(colors.success, Radius.full), contentAlignment = Alignment.Center) {
                        Icon(painterResource(DeshIcons.Check), null, tint = colors.onStatus, modifier = Modifier.size(14.dp))
                    }
                }
                Text(line, style = DeshTheme.typography.bodyLarge, color = colors.textPrimary)
            }
        }
    }
}

/** Where the facts come from. It opens the source in the browser when the source is online. */
@Composable
private fun Source(title: String, onOpen: (() -> Unit)?) {
    if (title.isBlank()) return
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(DeshIcons.Gavel)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.office_source), style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
                Text(title, style = DeshTheme.typography.bodySmall, color = colors.textSecondary)
            }
            if (onOpen != null) {
                Icon(painterResource(DeshIcons.NorthEast), null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // A device without a browser or a dialler has nowhere to open this.
    }
}

/** The team may write a number in Bangla digits; a dialler needs plain ones. */
private fun String.westernDigits(): String = map { if (it.isDigit()) it.digitToInt().digitToChar() else it }.joinToString("")
