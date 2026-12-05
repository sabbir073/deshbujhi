package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.DistrictAverage
import com.smartlab.deshbujhi.core.model.DistrictSummary
import java.text.Collator
import java.util.Locale

/** The best score of a round, which the district averages are measured against. */
private const val FULL_SCORE = 10f

private val CardShape = RoundedCornerShape(16.dp)
private val ComparisonShape = RoundedCornerShape(20.dp)

/** A name in the language the app is shown in; null when there is no name. */
@Composable
@ReadOnlyComposable
internal fun localName(bangla: String?, english: String?): String? =
    if (LocalConfiguration.current.locales[0].language == "en") english ?: bangla else bangla ?: english

/** The district on screen and how many play there. Tapping it opens the list of districts. */
@Composable
internal fun DistrictPicker(district: DistrictSummary?, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(CardShape)
            .clip(CardShape)
            .background(colors.surface)
            .border(2.dp, colors.border, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(DeshIcons.LocationOn), null, tint = colors.coral, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                district?.let { localName(it.nameBn, it.nameEn) } ?: stringResource(R.string.lb_no_district_title),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (district == null) {
                Text(
                    stringResource(R.string.lb_no_district_body),
                    style = DeshTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
        if (district != null) {
            Text(
                stringResource(R.string.lb_players, localGrouped(district.players.toLong())),
                style = DeshTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        Icon(painterResource(DeshIcons.KeyboardArrowDown), null, tint = colors.textSecondary, modifier = Modifier.size(24.dp))
    }
}

/** "Which district knows the country best": the best three, and the one on screen. */
@Composable
internal fun DistrictComparison(districts: List<DistrictAverage>, selectedId: Int?) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(ComparisonShape)
            .clip(ComparisonShape)
            .background(colors.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.lb_district_question),
            style = DeshTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
        districts.forEach { district ->
            val selected = district.id == selectedId
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${localDigits(district.rank)}. ${localName(district.nameBn, district.nameEn)}",
                    style = DeshTheme.typography.labelMedium,
                    color = if (selected) colors.textBrand else colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(92.dp),
                )
                Box(Modifier.weight(1f).height(8.dp).background(colors.surfaceMuted, Radius.full)) {
                    Box(
                        Modifier
                            .fillMaxWidth((district.average.toFloat() / FULL_SCORE).coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(if (selected) colors.primary else colors.gold, Radius.full),
                    )
                }
                Text(
                    stringResource(R.string.lb_average, localDigits(String.format(Locale.ROOT, "%.1f", district.average))),
                    style = DeshTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
internal fun DistrictSheet(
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
        Text(stringResource(R.string.lb_district_pick), style = DeshTheme.typography.titleMedium, color = colors.textPrimary)
        if (districts.isEmpty()) {
            Text(
                stringResource(R.string.lb_district_loading),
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
                        if (english) district.nameEn else district.nameBn,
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
