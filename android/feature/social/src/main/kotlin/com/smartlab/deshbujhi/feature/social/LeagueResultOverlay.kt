package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.StatTile
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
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

    val (light, pose) = when (result.outcome) {
        LeagueOutcome.PROMOTED -> ScenePalette.Dusk to MascotPose.Trophy
        LeagueOutcome.STAYED -> ScenePalette.Dusk to MascotPose.Wave
        LeagueOutcome.DEMOTED -> ScenePalette.Late to MascotPose.Sad
    }
    ScenePage(
        sheetTop = 480.dp,
        scene = {
            LandscapeScene(level = null, palette = scenePalette(light), sunX = 206f, sunAbove = 160f, sunRadius = 120f, palmX = 376f)
            Mascot(pose, 200.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp))
        },
        header = {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp)) {
                Text(stringResource(R.string.league_result_label), style = DeshTheme.typography.titleSmall, color = colors.gold)
                FittingText(title, DeshTheme.typography.display, Color.White, Modifier.semantics { heading() })
            }
        },
        footer = { DeshButton(button, onDone, Modifier.fillMaxWidth()) },
    ) {
        Text(body, style = DeshTheme.typography.bodyLarge, color = colors.textPrimary)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(place, stringResource(R.string.league_tile_place), Modifier.weight(1f))
            StatTile(localGrouped(result.xp.toLong()), stringResource(R.string.league_tile_xp), Modifier.weight(1f))
            StatTile("+" + localDigits(result.coins), stringResource(R.string.league_tile_coins), Modifier.weight(1f))
        }
        LeagueLadder(result.tierAfter)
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

private const val OTHER_DOT_ALPHA = 0.5f
