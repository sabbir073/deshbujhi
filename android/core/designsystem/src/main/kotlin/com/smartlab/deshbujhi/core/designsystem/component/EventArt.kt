package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.smartlab.deshbujhi.core.designsystem.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The look of a national-day event, as drawn on the Figma "Events" page: the
 * colours of its screens, the mascot's dress and its limited badge. The server
 * names a look by its [key]. The looks keep their colours in the dark theme.
 */
enum class EventArt(
    val key: String,
    private val from: Color,
    private val to: Color,
    val mascot: MascotPose,
    @DrawableRes internal val badge: Int,
    /** The big disc behind the mascot; transparent for a look without one. */
    val disc: Color,
    /** The chip on the home screen's event card. */
    val chipContainer: Color,
    val chipContent: Color,
    /** A day of remembrance: no confetti, no cheering, no countdown. */
    val calm: Boolean = false,
    /** The folk pattern drawn on the disc. */
    val alpona: Boolean = false,
) {
    VictoryDay(
        key = "victory_day",
        from = Color(0xFF00835F),
        to = Color(0xFF003D2C),
        mascot = MascotPose.VictoryDay,
        badge = R.drawable.event_badge_victory_day,
        disc = Color(0xFFF42A41),
        chipContainer = Color(0xFFDDF7EA),
        chipContent = Color(0xFF12925A),
    ),
    Ekushe(
        key = "ekushe",
        from = Color(0xFF2B2540),
        to = Color(0xFF0E0B1C),
        mascot = MascotPose.Ekushe,
        badge = R.drawable.event_badge_ekushe,
        disc = Color.Transparent,
        chipContainer = Color(0xFFEEEBFB),
        chipContent = Color(0xFF2B2540),
        calm = true,
    ),
    IndependenceDay(
        key = "independence_day",
        from = Color(0xFFD81F3A),
        to = Color(0xFF6E0A1A),
        mascot = MascotPose.IndependenceDay,
        badge = R.drawable.event_badge_independence_day,
        disc = Color(0xFF006A4E),
        chipContainer = Color(0xFFFFE0E5),
        chipContent = Color(0xFFC8102E),
    ),
    Boishakh(
        key = "boishakh",
        from = Color(0xFFFF5A36),
        to = Color(0xFFB3121C),
        mascot = MascotPose.Boishakh,
        badge = R.drawable.event_badge_boishakh,
        disc = Color.White.copy(alpha = 0.14f),
        chipContainer = Color(0xFFFFF0E0),
        chipContent = Color(0xFFC0141C),
        alpona = true,
    ),
    ;

    /**
     * The background of the look for an area of [size]. The festive looks run
     * at the CSS angle [degrees] the design gives for that area; the calm one
     * always runs straight down.
     */
    fun brush(size: Size, degrees: Double): Brush =
        if (calm) Brush.verticalGradient(listOf(from, to), endY = size.height) else cssGradient(size, degrees, from, to)

    companion object {
        /** A look this version does not know is drawn as Victory Day, in the flag's own colours. */
        fun of(key: String): EventArt = entries.firstOrNull { it.key == key } ?: VictoryDay

        /** The look of an event badge by the badge's icon key, or null for an ordinary badge. */
        fun ofBadge(icon: String): EventArt? = entries.firstOrNull { it.key == icon }
    }
}

/** The limited badge of an event, drawn whole from the design. */
@Composable
fun EventBadge(art: EventArt, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(art.badge), contentDescription = null, modifier = modifier.size(size))
}

/** The Shaheed Minar in front of the red sun, the picture of the 21 February event page. */
@Composable
fun ShaheedMinar(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.event_shaheed_minar), contentDescription = null, modifier = modifier)
}

/** The alpona pattern of Pohela Boishakh. [small] is the cut drawn for discs of 150dp and less. */
@Composable
fun Alpona(size: Dp, modifier: Modifier = Modifier, small: Boolean = false) {
    Image(
        painterResource(if (small) R.drawable.event_alpona_small else R.drawable.event_alpona),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/** A two-colour gradient the way CSS draws `linear-gradient(<degrees>deg, from 14.286%, to 85.714%)`. */
fun cssGradient(size: Size, degrees: Double, from: Color, to: Color): Brush {
    val angle = Math.toRadians(degrees)
    val across = sin(angle).toFloat()
    val down = -cos(angle).toFloat()
    val half = (abs(size.width * across) + abs(size.height * down)) / 2
    val centre = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(
        GRADIENT_START to from,
        GRADIENT_END to to,
        start = Offset(centre.x - across * half, centre.y - down * half),
        end = Offset(centre.x + across * half, centre.y + down * half),
    )
}

private const val GRADIENT_START = 0.143f
private const val GRADIENT_END = 0.857f

/** The large alpona as a painter, for a card that draws its own background. */
@Composable
fun alponaPainter(): androidx.compose.ui.graphics.painter.Painter = painterResource(R.drawable.event_alpona)
