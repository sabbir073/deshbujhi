package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.data.SocialRepository
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.LeagueEmblem
import com.smartlab.deshbujhi.core.designsystem.component.cssGradient
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.LEAGUE_PROMOTE_PLACES
import com.smartlab.deshbujhi.core.model.LEAGUE_TIERS
import com.smartlab.deshbujhi.core.model.LeagueOutcome
import com.smartlab.deshbujhi.core.model.LeagueResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class LeagueResultViewModel @Inject constructor(
    private val social: SocialRepository,
    private val session: SessionRepository,
) : ViewModel() {
    private val _result = MutableStateFlow<LeagueResult?>(null)
    val result: StateFlow<LeagueResult?> = _result.asStateFlow()

    init {
        // The result can wait: a failure here only means it shows at the next start.
        viewModelScope.launch { _result.value = runCatching { social.leagueResult() }.getOrNull() }
    }

    fun seen() {
        _result.value = null
        viewModelScope.launch {
            runCatching {
                social.markLeagueResultSeen()
                // The coins of the week have been paid; show them on the home screen.
                session.refreshPlayer()
            }
        }
    }
}

/**
 * Tells the player once how their last league week ended: moved up, stayed or
 * moved down. It shows nothing while there is no new result.
 */
@Composable
fun LeagueResultOverlay(viewModel: LeagueResultViewModel = hiltViewModel()) {
    val result by viewModel.result.collectAsStateWithLifecycle()
    val shown = result ?: return
    Dialog(
        onDismissRequest = viewModel::seen,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        LeagueResultPage(shown, onDone = viewModel::seen)
    }
}

@Composable
private fun LeagueResultPage(result: LeagueResult, onDone: () -> Unit) {
    val colors = DeshTheme.colors
    val place = leaguePlace(result.rank)
    val after = leagueName(result.tierAfter)
    val title: String
    val body: String
    val button: String
    when (result.outcome) {
        LeagueOutcome.PROMOTED -> {
            title = stringResource(R.string.league_promoted_title, after)
            body = stringResource(R.string.league_promoted_body, leagueName(result.tierBefore), place)
            button = stringResource(R.string.league_promoted_button)
        }
        LeagueOutcome.STAYED -> {
            title = stringResource(R.string.league_stayed_title, after)
            body = if (result.tierAfter < LEAGUE_TIERS) {
                stringResource(
                    R.string.league_stayed_body,
                    place,
                    localDigits(LEAGUE_PROMOTE_PLACES),
                    leagueName(result.tierAfter + 1),
                )
            } else {
                stringResource(R.string.league_stayed_top_body, place)
            }
            button = stringResource(R.string.league_stayed_button)
        }
        LeagueOutcome.DEMOTED -> {
            title = stringResource(R.string.league_demoted_title, after)
            body = stringResource(R.string.league_demoted_body)
            button = stringResource(R.string.league_demoted_button)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(cssGradient(size, PAGE_GRADIENT_DEGREES, PageTop, PageBottom))
                // The two soft circles of the design, placed on its 412 wide frame.
                val unit = size.width / DESIGN_WIDTH
                val tint = Color.White.copy(alpha = CIRCLE_ALPHA)
                drawCircle(tint, 100f * unit, Offset(40f * unit, 200f * unit))
                drawCircle(tint, 90f * unit, Offset(370f * unit, 150f * unit))
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.league_result_label), style = DeshTheme.typography.labelLarge, color = colors.gold)
            LeagueEmblem(180.dp)
            Text(
                title,
                style = DeshTheme.typography.display,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                body,
                style = DeshTheme.typography.bodyLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ResultTile(place, stringResource(R.string.league_tile_place), Modifier.weight(1f))
                ResultTile(localGrouped(result.xp.toLong()), stringResource(R.string.league_tile_xp), Modifier.weight(1f))
                ResultTile("+" + localDigits(result.coins), stringResource(R.string.league_tile_coins), Modifier.weight(1f))
            }
            LeagueLadder(result.tierAfter)
            Spacer(Modifier.weight(1f))
            DeshButton(button, onDone, Modifier.fillMaxWidth(), style = DeshButtonStyle.Gold)
        }
    }
}

@Composable
private fun ResultTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = TILE_ALPHA), TileShape)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = DeshTheme.typography.titleMedium, color = Color.White)
        Text(label, style = DeshTheme.typography.caption, color = Color.White.copy(alpha = LABEL_ALPHA))
    }
}

/** The five leagues as dots, lowest first; the player's league is the big one. */
@Composable
private fun LeagueLadder(tier: Int) {
    val description = stringResource(R.string.league_ladder, leagueName(tier))
    Row(
        modifier = Modifier.height(40.dp).clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The gold is kept for the player's own league; the others share the rest in order.
        val others = OtherDots.iterator()
        for (step in 1..LEAGUE_TIERS) {
            if (step == tier) {
                Box(Modifier.size(40.dp).background(dotBrush(GoldDot), Radius.full))
            } else {
                Box(Modifier.size(28.dp).alpha(OTHER_DOT_ALPHA).background(dotBrush(others.next()), Radius.full))
            }
        }
    }
}

/** "3rd": a place in the words of the language. */
@Composable
internal fun leaguePlace(rank: Int): String {
    val places = stringArrayResource(R.array.league_places)
    return places.getOrNull(rank - 1) ?: stringResource(R.string.league_place_other, localDigits(rank))
}

/** The name of a league; a tier outside the ladder reads as the nearest one. */
@Composable
internal fun leagueName(tier: Int): String = stringResource(
    when (tier.coerceIn(1, LEAGUE_TIERS)) {
        1 -> R.string.league_name_1
        2 -> R.string.league_name_2
        3 -> R.string.league_name_3
        4 -> R.string.league_name_4
        else -> R.string.league_name_5
    },
)

/** The colour of a league's disc: bronze, silver, gold, blue and ruby going up. */
internal fun leagueBrush(tier: Int): Brush = dotBrush(TierDots[tier.coerceIn(1, LEAGUE_TIERS) - 1])

private fun dotBrush(colors: Pair<Color, Color>): Brush =
    Brush.linearGradient(listOf(colors.first, colors.second), start = Offset.Zero, end = Offset.Infinite)

private val BronzeDot = Color(0xFFE8B89A) to Color(0xFFA0583A)
private val SilverDot = Color(0xFFE6E2F5) to Color(0xFF9A97B0)
private val GoldDot = Color(0xFFFFE08A) to Color(0xFFDE9A00)
private val BlueDot = Color(0xFFBEEBFF) to Color(0xFF2FA8F5)
private val RubyDot = Color(0xFFFFB1C0) to Color(0xFFC42036)

private val TierDots = listOf(BronzeDot, SilverDot, GoldDot, BlueDot, RubyDot)

private val OtherDots = listOf(BronzeDot, SilverDot, BlueDot, RubyDot)

private val PageTop = Color(0xFF6A4BFF)
private val PageBottom = Color(0xFF2A1B7A)
private val TileShape = RoundedCornerShape(18.dp)

private const val PAGE_GRADIENT_DEGREES = 114.24
private const val DESIGN_WIDTH = 412f
private const val CIRCLE_ALPHA = 0.1f
private const val TILE_ALPHA = 0.12f
private const val LABEL_ALPHA = 0.8f
private const val OTHER_DOT_ALPHA = 0.5f
