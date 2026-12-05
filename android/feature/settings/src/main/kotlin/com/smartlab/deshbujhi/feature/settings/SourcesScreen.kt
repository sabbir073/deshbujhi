package com.smartlab.deshbujhi.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard

/** Where the questions come from, and what the game does not claim to be. */
@Composable
fun SourcesRoute(onBack: () -> Unit) {
    val c = DeshTheme.colors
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
            Row(
                modifier = Modifier.fillMaxWidth().background(c.primarySoft, RoundedCornerShape(20.dp)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.sources_promise_title), style = DeshTheme.typography.titleSmall, color = c.textPrimary)
                    Text(stringResource(R.string.sources_promise_body), style = DeshTheme.typography.bodySmall, color = c.textSecondary)
                }
                Mascot(MascotPose.Book, 90.dp)
            }
            SourceRow(DeshIcons.Gavel, R.string.sources_laws, R.string.sources_laws_body)
            SourceRow(DeshIcons.AccountBalanceFilled, R.string.sources_sites, R.string.sources_sites_body)
            SourceRow(DeshIcons.MenuBook, R.string.sources_constitution, R.string.sources_constitution_body)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.goldSoft, RoundedCornerShape(20.dp))
                    .border(1.5.dp, c.gold, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(DeshIcons.Info), contentDescription = null, tint = c.goldStrong, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.sources_disclaimer), style = DeshTheme.typography.titleSmall, color = c.textPrimary)
                }
                for (line in listOf(R.string.sources_disclaimer_game, R.string.sources_disclaimer_change, R.string.sources_disclaimer_independent)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            painterResource(DeshIcons.Check),
                            contentDescription = null,
                            tint = c.goldStrong,
                            modifier = Modifier.padding(top = 2.dp).size(16.dp),
                        )
                        Text(stringResource(line), style = DeshTheme.typography.bodySmall, color = c.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceRow(icon: Int, title: Int, body: Int) {
    val c = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(icon, c.surfaceMuted, c.textBrand, size = 40.dp, corner = 12.dp, iconSize = 22.dp)
            Column {
                Text(stringResource(title), style = DeshTheme.typography.labelLarge, color = c.textPrimary)
                Text(stringResource(body), style = DeshTheme.typography.caption, color = c.textSecondary)
            }
        }
    }
}
