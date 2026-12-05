package com.smartlab.deshbujhi.feature.social

import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.StatePill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.CollectionRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.TopicArt
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Office
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val RowShape = RoundedCornerShape(20.dp)

/** Where the player lives decides which local offices serve them. */
enum class OfficeArea { ALL, CITY, UNION }

data class OfficeDirectoryUiState(
    val offices: Shelf<List<Office>> = Shelf.Loading,
    val query: String = "",
    val area: OfficeArea = OfficeArea.ALL,
) {
    /** The offices that match the search and the chosen area, in the order of the directory. */
    val results: List<Office>
        get() {
            val all = (offices as? Shelf.Ready)?.value ?: return emptyList()
            val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
            return all.filter { office ->
                val inArea = when (area) {
                    OfficeArea.ALL -> true
                    OfficeArea.CITY -> office.servesCity
                    OfficeArea.UNION -> office.servesUnion
                }
                inArea && words.all { it in office.searchText }
            }
        }
}

/** Everything about an office that a search should find, in both languages. */
private val Office.searchText: String
    get() = (listOf(nameBn, nameEn, summaryBn, summaryEn, reachBn, reachEn) + doesBn + doesEn + whenBn + whenEn)
        .joinToString(" ")
        .lowercase()

@HiltViewModel
class OfficeDirectoryViewModel @Inject constructor(
    private val collection: CollectionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OfficeDirectoryUiState())
    val state: StateFlow<OfficeDirectoryUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value.offices !is Shelf.Ready) _state.update { it.copy(offices = Shelf.Loading) }
            val loaded = try {
                Shelf.Ready(collection.offices().items)
            } catch (e: AppError) {
                _state.value.offices as? Shelf.Ready ?: Shelf.Failed(offline = e is AppError.Offline)
            }
            _state.update { it.copy(offices = loaded) }
        }
    }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun pick(area: OfficeArea) = _state.update { it.copy(area = area) }
}

/** The directory: every office the game knows, to search by name or by what you need done. */
@Composable
fun OfficeDirectoryRoute(
    onBack: () -> Unit,
    onOpenOffice: (key: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OfficeDirectoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.office_directory_title), onBack, stringResource(R.string.office_back))
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchField(state.query, viewModel::search)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AreaChip(R.string.office_area_all, OfficeArea.ALL, state.area, viewModel::pick)
                AreaChip(R.string.office_area_city, OfficeArea.CITY, state.area, viewModel::pick)
                AreaChip(R.string.office_area_union, OfficeArea.UNION, state.area, viewModel::pick)
            }
            ShelfContent(state.offices, viewModel::load) {
                val results = remember(state) { state.results }
                Results(results, state.query, onClear = { viewModel.search("") }, onOpenOffice)
            }
        }
    }
}

@Composable
private fun AreaChip(label: Int, area: OfficeArea, selected: OfficeArea, onPick: (OfficeArea) -> Unit) {
    DeshChip(stringResource(label), area == selected, onClick = { onPick(area) })
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val colors = DeshTheme.colors
    val clear = stringResource(R.string.office_search_clear)
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = DeshTheme.typography.bodyLarge.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { field ->
            Row(
                modifier = Modifier
                    .background(colors.surface, Radius.full)
                    .border(2.dp, colors.primary, Radius.full)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(painterResource(DeshIcons.Search), null, tint = colors.primary, modifier = Modifier.size(22.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.office_search_hint),
                            style = DeshTheme.typography.bodyLarge,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    field()
                }
                if (query.isNotEmpty()) {
                    Icon(
                        painterResource(DeshIcons.Close),
                        contentDescription = clear,
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(Radius.full)
                            .clickable(role = Role.Button) { onChange("") },
                    )
                }
            }
        },
    )
}

@Composable
private fun Results(results: List<Office>, query: String, onClear: () -> Unit, onOpenOffice: (String) -> Unit) {
    if (results.isEmpty()) {
        StateScreen(
            pose = MascotPose.Think,
            title = stringResource(R.string.office_none_title),
            message = stringResource(R.string.office_none_body),
            pill = StatePill(DeshIcons.Search, "“${query.trim()}”").takeIf { query.isNotBlank() },
            actionLabel = stringResource(R.string.office_none_clear).takeIf { query.isNotBlank() },
            onAction = onClear,
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "count") {
            Text(
                stringResource(R.string.office_results, localDigits(results.size)),
                style = DeshTheme.typography.labelMedium,
                color = DeshTheme.colors.textTertiary,
            )
        }
        items(results, key = { it.key }) { office ->
            OfficeRow(office, onClick = { onOpenOffice(office.key) })
        }
    }
}

@Composable
private fun OfficeRow(office: Office, onClick: () -> Unit) {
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
        TopicArt(office.levelNumber, 52.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                localName(office.nameBn, office.nameEn).orEmpty(),
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
            )
            Text(
                localName(office.summaryBn, office.summaryEn).orEmpty(),
                style = DeshTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(painterResource(DeshIcons.LocationOn), null, tint = colors.coral, modifier = Modifier.size(14.dp))
                Text(
                    localName(office.reachBn, office.reachEn).orEmpty(),
                    style = DeshTheme.typography.caption,
                    color = colors.coral,
                )
            }
        }
        RowChevron()
    }
}
