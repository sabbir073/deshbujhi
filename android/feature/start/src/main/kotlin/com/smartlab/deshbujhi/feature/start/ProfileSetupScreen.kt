package com.smartlab.deshbujhi.feature.start

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshSelectField
import com.smartlab.deshbujhi.core.designsystem.component.DeshTextField
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FieldState
import com.smartlab.deshbujhi.core.designsystem.component.FrameArt
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.model.AreaType
import com.smartlab.deshbujhi.core.model.District
import java.text.Collator

@Composable
fun ProfileSetupRoute(
    onBack: () -> Unit,
    onSaved: (askReminder: Boolean) -> Unit,
    viewModel: ProfileSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onSaved(state.askReminder) }

    ProfileSetupScreen(
        state = state,
        onBack = onBack,
        onAvatar = viewModel::pickAvatar,
        onPhoto = viewModel::usePhoto,
        onPhotoUnusable = viewModel::photoUnusable,
        onName = viewModel::changeName,
        onUsername = viewModel::changeUsername,
        onOpenDistricts = viewModel::loadDistricts,
        onDistrict = viewModel::pickDistrict,
        onAreaType = viewModel::pickAreaType,
        onSave = viewModel::save,
        onProblemShown = viewModel::problemShown,
    )
}

@Composable
private fun ProfileSetupScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onAvatar: (String) -> Unit,
    onPhoto: (ByteArray) -> Unit,
    onPhotoUnusable: () -> Unit,
    onName: (String) -> Unit,
    onUsername: (String) -> Unit,
    onOpenDistricts: () -> Unit,
    onDistrict: (Int) -> Unit,
    onAreaType: (AreaType) -> Unit,
    onSave: () -> Unit,
    onProblemShown: () -> Unit,
) {
    val colors = DeshTheme.colors
    val snackbar = remember { SnackbarHostState() }
    val photoPicker = rememberPhotoPicker(onPhoto, onPhotoUnusable)
    var pickingDistrict by rememberSaveable { mutableStateOf(false) }

    val problemText = state.problem?.let {
        stringResource(
            when (it) {
                ProfileProblem.OFFLINE -> R.string.start_offline
                ProfileProblem.FAILED -> R.string.start_profile_failed
                ProfileProblem.PHOTO_UNUSABLE -> R.string.start_photo_unusable
                ProfileProblem.PHOTO_BLOCKED -> R.string.start_photo_blocked
                ProfileProblem.TOO_MANY_PHOTOS -> R.string.start_photo_too_many
            },
        )
    }
    LaunchedEffect(problemText) {
        if (problemText != null) {
            snackbar.showSnackbar(problemText)
            onProblemShown()
        }
    }

    Box(Modifier.fillMaxSize().background(colors.canvas).windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
        Column(Modifier.fillMaxSize()) {
            DeshTopBar(
                title = stringResource(if (state.editing) R.string.start_profile_edit_title else R.string.start_profile_title),
                onNavigate = onBack,
                navigateLabel = stringResource(R.string.start_back),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AvatarCard(state.avatar, state.frame, state.uploadingPhoto, onAvatar, photoPicker)
                DeshTextField(
                    value = state.name,
                    onValueChange = onName,
                    label = stringResource(R.string.start_profile_name),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
                UsernameField(state.username, state.usernameCheck, onUsername)
                DeshSelectField(
                    value = state.districts.firstOrNull { it.id == state.districtId }?.localName().orEmpty(),
                    label = stringResource(R.string.start_profile_district),
                    placeholder = stringResource(R.string.start_profile_district_hint),
                    onClick = {
                        onOpenDistricts()
                        pickingDistrict = true
                    },
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.start_profile_area),
                        style = DeshTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AreaType.entries.forEach { type ->
                            DeshChip(
                                label = stringResource(type.label()),
                                selected = state.areaType == type,
                                onClick = { onAreaType(type) },
                            )
                        }
                    }
                }
                if (state.editing && state.google) GoogleSavedRow()
            }
            DeshButton(
                text = stringResource(if (state.editing) R.string.start_profile_save_edit else R.string.start_profile_save),
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                enabled = state.canSave,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }

    if (pickingDistrict) {
        DistrictSheet(
            districts = state.districts,
            selectedId = state.districtId,
            onPick = {
                onDistrict(it)
                pickingDistrict = false
            },
            onDismiss = { pickingDistrict = false },
        )
    }
}

/** The picture as others see it, with the frame the player wears, the drawn ones to change to, and the way to an own photo. */
@Composable
private fun AvatarCard(selected: String, frame: String?, uploading: Boolean, onPick: (String) -> Unit, onOwnPhoto: () -> Unit) {
    val sky = scenePalette().sky
    val current = AvatarArt.of(selected, selected)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.xl)
            .drawBehind {
                // The sun of the landscapes stands behind the picture, its rings run on under the choices.
                drawRect(sky[0])
                val sun = Offset(AVATAR_CENTRE.toPx(), size.height / 2)
                AVATAR_RINGS.forEachIndexed { index, radius -> drawCircle(sky[index + 1], radius.toPx(), sun) }
            }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(AVATAR_CENTRE * 2), contentAlignment = Alignment.Center) {
            FramedAvatar(current, 100.dp, DeshTheme.colors.gold, frame = FrameArt.of(frame))
            if (uploading) CircularProgressIndicator(Modifier.size(100.dp), color = Color.White, strokeWidth = 5.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.start_profile_pick_avatar),
                style = DeshTheme.typography.titleSmall,
                color = Color.White,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(end = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AvatarArt.drawn.withIndex().chunked(2).forEach { pair ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        pair.forEach { (index, art) -> AvatarChoice(art, index + 1, art == current, onPick) }
                    }
                }
            }
            DeshButton(
                text = stringResource(if (current.photo == null) R.string.start_photo_pick else R.string.start_photo_change),
                onClick = onOwnPhoto,
                modifier = Modifier.padding(end = 14.dp, top = 4.dp),
                style = DeshButtonStyle.Gold,
                size = DeshButtonSize.Medium,
                enabled = !uploading,
                iconRes = DeshIcons.PhotoCamera,
            )
        }
    }
}

private val AVATAR_CENTRE = 78.dp
private val AVATAR_RINGS = listOf(216.dp, 146.dp, 84.dp)

@Composable
private fun AvatarChoice(art: AvatarArt, number: Int, isSelected: Boolean, onPick: (String) -> Unit) {
    val name = stringResource(R.string.start_profile_avatar_label, localDigits(number))
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .then(if (isSelected) Modifier.border(3.dp, DeshTheme.colors.gold, CircleShape) else Modifier)
            .clickable(role = Role.RadioButton) { onPick(art.key) }
            .semantics {
                contentDescription = name
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Avatar(art, 46.dp)
    }
}

@Composable
private fun GoogleSavedRow() {
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(DeshIcons.VerifiedFilled)
            Text(
                stringResource(R.string.start_profile_google_saved),
                style = DeshTheme.typography.titleSmall,
                color = DeshTheme.colors.textPrimary,
            )
        }
    }
}

@Composable
private fun UsernameField(username: String, check: UsernameCheck, onChange: (String) -> Unit) {
    val (state, message) = when (check) {
        UsernameCheck.FREE -> FieldState.Valid to R.string.start_username_free
        UsernameCheck.TAKEN -> FieldState.Error to R.string.start_username_taken
        UsernameCheck.TOO_SHORT -> FieldState.Default to R.string.start_username_rule
        UsernameCheck.CHECKING -> FieldState.Default to R.string.start_username_checking
        UsernameCheck.UNKNOWN -> FieldState.Default to R.string.start_username_rule
    }
    DeshTextField(
        value = username,
        onValueChange = onChange,
        label = stringResource(R.string.start_profile_username),
        state = state,
        message = stringResource(message),
        prefix = "@",
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
    )
}

@Composable
private fun DistrictSheet(
    districts: List<District>,
    selectedId: Int?,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DeshTheme.colors
    // The server orders by English name; the list is read in the app's language.
    val locale = LocalConfiguration.current.locales[0]
    val english = locale.language == "en"
    val sorted = remember(districts, locale) {
        val collator = Collator.getInstance(locale)
        districts.sortedWith { a, b ->
            collator.compare(if (english) a.nameEn else a.nameBn, if (english) b.nameEn else b.nameBn)
        }
    }
    DeshBottomSheet(onDismiss) {
        Text(
            stringResource(R.string.start_profile_district_pick),
            style = DeshTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        if (districts.isEmpty()) {
            Text(
                stringResource(R.string.start_profile_district_loading),
                style = DeshTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            items(sorted, key = { it.id }) { district ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) { onPick(district.id) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        district.localName(),
                        style = DeshTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (district.id == selectedId) {
                        Icon(painterResource(DeshIcons.Check), null, tint = colors.primary, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

/** The district's name in the language the app is shown in. */
@Composable
private fun District.localName(): String =
    if (LocalConfiguration.current.locales[0].language == "en") nameEn else nameBn

private fun AreaType.label(): Int = when (this) {
    AreaType.CITY_CORPORATION -> R.string.start_area_city
    AreaType.POURASHAVA -> R.string.start_area_pourashava
    AreaType.UNION_PARISHAD -> R.string.start_area_union
}
