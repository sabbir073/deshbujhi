package com.smartlab.deshbujhi.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BannerScene
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.onGold

/** Where the questions come from, and what the game does not claim to be. */
@Composable
fun SourcesRoute(onBack: () -> Unit) {
    val c = DeshTheme.colors
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(c.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.sources_title), onBack, stringResource(R.string.settings_back))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BannerScene(Modifier.fillMaxWidth().height(180.dp).clip(Radius.xl), level = 1, pose = MascotPose.Book, poseSize = 116.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.sources_promise_title), style = DeshTheme.typography.titleMedium, color = c.textPrimary)
                Text(stringResource(R.string.sources_promise_body), style = DeshTheme.typography.bodyMedium, color = c.textSecondary)
            }
            for (source in OfficialSources) {
                SourceRow(source, onOpen = { context.openOfficialSite(source.address) })
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.gold, Radius.xl)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(DeshIcons.Info), contentDescription = null, tint = c.onGold, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.sources_disclaimer), style = DeshTheme.typography.titleSmall, color = c.onGold)
                }
                for (line in listOf(R.string.sources_disclaimer_game, R.string.sources_disclaimer_change, R.string.sources_disclaimer_independent)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            painterResource(DeshIcons.Check),
                            contentDescription = null,
                            tint = c.onGold,
                            modifier = Modifier.padding(top = 2.dp).size(16.dp),
                        )
                        Text(stringResource(line), style = DeshTheme.typography.bodySmall, color = c.onGold)
                    }
                }
            }
            Text(stringResource(R.string.sources_credits), style = DeshTheme.typography.titleMedium, color = c.textPrimary)
            for (source in Credits) {
                SourceRow(source, onOpen = { context.openOfficialSite(source.address) })
            }
        }
    }
}

/** A place something in the app comes from. Its address is shown, so nobody has to take our word for it. */
private class OfficialSource(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val body: Int, val address: String)

private val OfficialSources = listOf(
    OfficialSource(DeshIcons.Gavel, R.string.sources_laws, R.string.sources_laws_body, "bdlaws.minlaw.gov.bd"),
    OfficialSource(DeshIcons.AccountBalanceFilled, R.string.sources_sites, R.string.sources_sites_body, "bangladesh.gov.bd"),
    OfficialSource(DeshIcons.MenuBook, R.string.sources_constitution, R.string.sources_constitution_body, "bdlaws.minlaw.gov.bd/act-367.html"),
)

/** What others made and let us use, with the terms they ask us to name. */
private val Credits = listOf(
    OfficialSource(DeshIcons.LocationOn, R.string.sources_borders, R.string.sources_borders_body, "www.geoboundaries.org"),
    OfficialSource(DeshIcons.Group, R.string.sources_census, R.string.sources_census_body, "bbs.gov.bd"),
    OfficialSource(DeshIcons.Visibility, R.string.sources_weather, R.string.sources_weather_body, "www.met.no/en"),
    OfficialSource(DeshIcons.MenuBook, R.string.sources_font, R.string.sources_font_body, "openfontlicense.org"),
)

@Composable
private fun SourceRow(source: OfficialSource, onOpen: () -> Unit) {
    val c = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(source.icon)
            Column(Modifier.weight(1f)) {
                Text(stringResource(source.title), style = DeshTheme.typography.titleSmall, color = c.textPrimary)
                Text(stringResource(source.body), style = DeshTheme.typography.caption, color = c.textSecondary)
                Text(source.address, style = DeshTheme.typography.caption, color = c.textBrand)
            }
            Icon(
                painterResource(DeshIcons.NorthEast),
                contentDescription = stringResource(R.string.sources_open),
                tint = c.textBrand,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun Context.openOfficialSite(address: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://$address")))
    } catch (_: ActivityNotFoundException) {
        // A phone without a browser: the address stays readable on the row.
    }
}
