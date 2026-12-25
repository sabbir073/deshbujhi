package com.smartlab.deshbujhi.feature.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import com.smartlab.deshbujhi.core.designsystem.isEnglish

/** The size of the sheet the borders are drawn on. */
internal const val MAP_WIDTH = 364f
internal const val MAP_HEIGHT = 517f

/** One district on the map: its name, where the name stands, and its borders. */
internal class DistrictShape(
    val id: Int,
    val nameBn: String,
    val nameEn: String,
    val label: Offset,
    /** Every island is a ring of its own. */
    val rings: List<List<Offset>>,
) {
    val path: Path = Path().apply { rings.forEach { addPath(pathOf(it)) } }

    /** The border of the mainland, along which the second light grows. */
    val coast: Path = pathOf(rings.maxBy(List<Offset>::size))

    private val bounds: Rect = path.getBounds()

    operator fun contains(point: Offset): Boolean = bounds.contains(point) && rings.any { it.encloses(point) }
}

@Composable
internal fun DistrictShape.name(): String = if (isEnglish()) nameEn else nameBn

private fun pathOf(ring: List<Offset>) = Path().apply {
    moveTo(ring.first().x, ring.first().y)
    ring.drop(1).forEach { lineTo(it.x, it.y) }
    close()
}

/** Counts how often a line from [point] to the right crosses the ring: an odd number means inside. */
internal fun List<Offset>.encloses(point: Offset): Boolean {
    var inside = false
    var previous = last()
    for (corner in this) {
        if ((corner.y > point.y) != (previous.y > point.y)) {
            val crossing = previous.x + (point.y - previous.y) / (corner.y - previous.y) * (corner.x - previous.x)
            if (point.x < crossing) inside = !inside
        }
        previous = corner
    }
    return inside
}

/**
 * The district a tap at [point] means. A small district is hard to hit, so its name's place
 * counts within [reach] even when the finger is just over the border.
 */
internal fun List<DistrictShape>.at(point: Offset, reach: Float): DistrictShape? {
    val nearest = minByOrNull { (it.label - point).getDistanceSquared() }
    if (nearest != null && (nearest.label - point).getDistance() <= reach) return nearest
    return firstOrNull { point in it }
}

/** Reads the 64 districts. Each line has the id, both names, the place of the name and the rings. */
internal fun loadDistrictShapes(context: Context): List<DistrictShape> =
    context.resources.openRawResource(R.raw.districts).bufferedReader().useLines { lines ->
        lines.filter(String::isNotBlank).map(::parseDistrict).toList()
    }

internal fun parseDistrict(line: String): DistrictShape {
    val (id, bn, en, label, rings) = line.split('|')
    return DistrictShape(id.toInt(), bn, en, pointOf(label), rings.split(';').map { ring -> ring.split(' ').map(::pointOf) })
}

private fun pointOf(text: String) = Offset(text.substringBefore(',').toFloat(), text.substringAfter(',').toFloat())
