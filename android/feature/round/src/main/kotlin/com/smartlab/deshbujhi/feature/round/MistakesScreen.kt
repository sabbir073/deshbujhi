package com.smartlab.deshbujhi.feature.round

import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PracticeRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StatePill
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.TopicArt
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Mistake
import com.smartlab.deshbujhi.core.model.MistakeList
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The chip that shows every level. */
private const val ALL_LEVELS = 0

private val HeroShape = RoundedCornerShape(24.dp)
private val RowShape = RoundedCornerShape(20.dp)

sealed interface MistakesUiState {
    data object Loading : MistakesUiState

    data class Failed(val offline: Boolean) : MistakesUiState

    data class Ready(val list: MistakeList) : MistakesUiState
}

@HiltViewModel
class MistakesViewModel @Inject constructor(
    private val practice: PracticeRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<MistakesUiState>(MistakesUiState.Loading)
    val state: StateFlow<MistakesUiState> = _state.asStateFlow()

    init {
        // Loads at once, and again whenever a practice changed the list.
        viewModelScope.launch { practice.listVersion.collect { load(quiet = it > 0) } }
    }

    fun retry() {
        viewModelScope.launch { load(quiet = false) }
    }

    private suspend fun load(quiet: Boolean) {
        if (!quiet || _state.value !is MistakesUiState.Ready) _state.value = MistakesUiState.Loading
        _state.value = try {
            MistakesUiState.Ready(practice.mistakes())
        } catch (e: AppError) {
            MistakesUiState.Failed(offline = e is AppError.Offline)
        }
    }
}

/**
 * The "my mistakes" list. [onPractice] starts a practice of one level, or of every
 * level for 0. [onBack] is null where the list is a main tab with nothing to go back to.
 */
@Composable
fun MistakesRoute(
    onPractice: (levelNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: MistakesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Opened as a screen of its own it reaches the edges of the phone; inside the
    // collection tab the tab already keeps clear of the status bar.
    val edges = if (onBack != null) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier
    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).then(edges)) {
        if (onBack != null) {
            DeshTopBar(stringResource(R.string.mistakes_title), onBack, stringResource(R.string.round_back))
        } else {
            Text(
                stringResource(R.string.mistakes_title),
                style = DeshTheme.typography.titleLarge,
                color = DeshTheme.colors.textPrimary,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
            )
        }
        when (val s = state) {
            MistakesUiState.Loading -> LoadingScreen()
            is MistakesUiState.Failed -> LoadFailed(s.offline, onRetry = viewModel::retry)
            is MistakesUiState.Ready -> if (s.list.total == 0) NoMistakes(onBack) else MistakesList(s.list, onPractice)
        }
    }
}

@Composable
private fun MistakesList(list: MistakeList, onPractice: (Int) -> Unit) {
    var level by rememberSaveable { mutableIntStateOf(ALL_LEVELS) }
    // A level whose last mistake was just learned has no chip any more.
    val shownLevel = level.takeIf { chosen -> list.topics.any { it.levelNumber == chosen } } ?: ALL_LEVELS
    val shown = list.items.filter { shownLevel == ALL_LEVELS || it.levelNumber == shownLevel }

    LazyColumn(
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "hero") { Hero(list.total, onPractice = { onPractice(shownLevel) }) }
        if (list.topics.size > 1) {
            item(key = "topics") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeshChip(stringResource(R.string.mistakes_all), shownLevel == ALL_LEVELS, onClick = { level = ALL_LEVELS })
                    list.topics.forEach { topic ->
                        DeshChip(topic.title, shownLevel == topic.levelNumber, onClick = { level = topic.levelNumber })
                    }
                }
            }
        }
        items(shown, key = { it.questionId }) { mistake ->
            MistakeRow(mistake, list.learnTarget, onClick = { onPractice(mistake.levelNumber) })
        }
    }
}

@Composable
private fun Hero(total: Int, onPractice: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .background(HeroBrush)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.mistakes_count, localDigits(total)),
                style = DeshTheme.typography.headline,
                color = Color.White,
            )
            Text(
                stringResource(R.string.mistakes_hero_body),
                style = DeshTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
            )
            DeshButton(
                text = stringResource(R.string.mistakes_practise),
                onClick = onPractice,
                modifier = Modifier.padding(top = 6.dp).width(170.dp),
                style = DeshButtonStyle.Gold,
                size = DeshButtonSize.Medium,
            )
        }
        Mascot(MascotPose.Book, 110.dp)
    }
}

@Composable
private fun MistakeRow(mistake: Mistake, learnTarget: Int, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(RowShape)
            .clip(RowShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TopicArt(mistake.levelNumber, 48.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                mistake.prompt,
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            when {
                mistake.learnedCount > 0 -> Pill(
                    stringResource(R.string.mistakes_learned, localDigits(mistake.learnedCount), localDigits(learnTarget)),
                    colors.successSoft,
                    colors.successStrong,
                )
                mistake.timesWrong > 1 -> Pill(
                    stringResource(R.string.mistakes_times_wrong, localDigits(mistake.timesWrong)),
                    colors.dangerSoft,
                    colors.dangerStrong,
                )
                else -> Pill(
                    stringResource(R.string.mistakes_times_wrong, localDigits(mistake.timesWrong)),
                    colors.goldSoft,
                    colors.goldStrong,
                )
            }
        }
        RowChevron()
    }
}

@Composable
private fun Pill(text: String, container: Color, content: Color) {
    Text(
        text,
        style = DeshTheme.typography.caption,
        color = content,
        modifier = Modifier
            .background(container, Radius.full)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun NoMistakes(onBack: (() -> Unit)?) {
    StateScreen(
        pose = MascotPose.Cheer,
        title = stringResource(R.string.mistakes_empty_headline),
        message = stringResource(R.string.mistakes_empty_body),
        pill = StatePill(DeshIcons.TaskAlt, stringResource(R.string.mistakes_empty_title)),
        // On the Collection tab there is no screen to go back to, so the button is left out.
        actionLabel = onBack?.let { stringResource(R.string.mistakes_empty_action) },
        onAction = onBack ?: {},
    )
}
