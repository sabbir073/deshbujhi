package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.data.RewardInbox
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.model.Office
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

private val PopUpShape = RoundedCornerShape(28.dp)

@HiltViewModel
class NewOfficeCardsViewModel @Inject constructor(
    private val rewards: RewardInbox,
) : ViewModel() {
    val waiting: StateFlow<List<Office>> = rewards.offices

    fun seen(office: Office) = rewards.seen(office.key)
}

/**
 * Announces the office cards a round has just won, one pop-up after the other.
 * It shows nothing while no card is waiting.
 */
@Composable
fun NewOfficeCards(
    onOpenOffice: (key: String) -> Unit,
    viewModel: NewOfficeCardsViewModel = hiltViewModel(),
) {
    val waiting by viewModel.waiting.collectAsStateWithLifecycle()
    val office = waiting.firstOrNull() ?: return

    Dialog(onDismissRequest = { viewModel.seen(office) }) {
        NewOfficePopUp(
            office = office,
            onOpen = {
                viewModel.seen(office)
                onOpenOffice(office.key)
            },
            onLater = { viewModel.seen(office) },
        )
    }
}

@Composable
private fun NewOfficePopUp(office: Office, onOpen: () -> Unit, onLater: () -> Unit) {
    val colors = DeshTheme.colors
    val name = localName(office.nameBn, office.nameEn).orEmpty()
    Box(
        Modifier
            .widthIn(max = 348.dp)
            .softShadow(PopUpShape, raised = true)
            .clip(PopUpShape)
            .background(colors.surface)
            .verticalScroll(rememberScrollState()),
    ) {
        Column(
            modifier = Modifier.padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(248.dp).background(HeroBrush), contentAlignment = Alignment.Center) {
                OfficeFace(
                    office,
                    Modifier
                        .rotate(CARD_TILT)
                        .width(176.dp)
                        .softShadow(OfficeCardShape, raised = true)
                        .clip(OfficeCardShape)
                        .background(colors.surface),
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.office_new_title),
                    style = DeshTheme.typography.headline,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.office_new_body, name),
                    style = DeshTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                DeshButton(stringResource(R.string.office_new_open), onOpen, Modifier.fillMaxWidth())
                DeshButton(
                    stringResource(R.string.office_new_later),
                    onLater,
                    Modifier.width(160.dp),
                    style = DeshButtonStyle.Ghost,
                    size = DeshButtonSize.Medium,
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(36.dp)
                .clip(Radius.full)
                .background(Color.White.copy(alpha = CLOSE_ALPHA))
                .clickable(role = Role.Button, onClick = onLater),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(DeshIcons.Close),
                contentDescription = stringResource(R.string.office_close),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val CARD_TILT = 4f
private const val CLOSE_ALPHA = 0.2f
