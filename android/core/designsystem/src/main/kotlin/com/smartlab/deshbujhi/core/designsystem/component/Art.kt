package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.R
import com.smartlab.deshbujhi.core.designsystem.Radius

/** The poses of the mascot, a doyel (magpie robin), as drawn on the Figma "Mascot & art" page. */
enum class MascotPose(@DrawableRes internal val drawable: Int) {
    Default(R.drawable.mascot_default),
    Wave(R.drawable.mascot_wave),
    Think(R.drawable.mascot_think),
    Cheer(R.drawable.mascot_cheer),
    Sad(R.drawable.mascot_sad),
    Sleep(R.drawable.mascot_sleep),
    Point(R.drawable.mascot_point),
    Book(R.drawable.mascot_book),
    Trophy(R.drawable.mascot_trophy),
    Timer(R.drawable.mascot_timer),
    Shocked(R.drawable.mascot_shocked),
    VictoryDay(R.drawable.mascot_victory_day),
    Ekushe(R.drawable.mascot_ekushe),
    IndependenceDay(R.drawable.mascot_independence_day),
    Boishakh(R.drawable.mascot_boishakh),
}

/** The mascot is decoration: screen readers skip it and read the text beside it. */
@Composable
fun Mascot(pose: MascotPose, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(pose.drawable), contentDescription = null, modifier = modifier.size(size))
}

/** The built-in profile pictures. The server stores the [key]. */
enum class AvatarArt(val key: String, @DrawableRes internal val drawable: Int) {
    Rafi("rafi", R.drawable.avatar_rafi),
    Nusrat("nusrat", R.drawable.avatar_nusrat),
    Ayesha("ayesha", R.drawable.avatar_ayesha),
    Tanvir("tanvir", R.drawable.avatar_tanvir),
    Mitu("mitu", R.drawable.avatar_mitu),
    Karim("karim", R.drawable.avatar_karim),
    Sadia("sadia", R.drawable.avatar_sadia),
    Jahid("jahid", R.drawable.avatar_jahid),
    ;

    companion object {
        /** An unknown or missing key falls back to a picture chosen from [seed], so it stays the same for a player. */
        fun of(key: String?, seed: String = ""): AvatarArt =
            entries.firstOrNull { it.key == key } ?: entries[(seed.hashCode() and Int.MAX_VALUE) % entries.size]
    }
}

@Composable
fun Avatar(art: AvatarArt, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(art.drawable),
        contentDescription = null,
        modifier = modifier.size(size).clip(Radius.full),
    )
}

/** The picture of a level, 1 to 20. Later levels reuse the pictures in order. */
@DrawableRes
fun levelArt(levelNumber: Int): Int = LEVEL_ART[(levelNumber - 1).mod(LEVEL_ART.size)]

@Composable
fun LevelArt(levelNumber: Int, size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(levelArt(levelNumber)), contentDescription = null, modifier = modifier.size(size))
}

private val LEVEL_ART = intArrayOf(
    R.drawable.art_level_01, R.drawable.art_level_02, R.drawable.art_level_03, R.drawable.art_level_04,
    R.drawable.art_level_05, R.drawable.art_level_06, R.drawable.art_level_07, R.drawable.art_level_08,
    R.drawable.art_level_09, R.drawable.art_level_10, R.drawable.art_level_11, R.drawable.art_level_12,
    R.drawable.art_level_13, R.drawable.art_level_14, R.drawable.art_level_15, R.drawable.art_level_16,
    R.drawable.art_level_17, R.drawable.art_level_18, R.drawable.art_level_19, R.drawable.art_level_20,
)

/** The picture of the topic a level belongs to: three levels share a topic, the last two are mixed. */
@DrawableRes
fun topicArt(levelNumber: Int): Int = TOPIC_ART[topicIndex(levelNumber).coerceAtMost(TOPIC_ART.lastIndex)]

/** Which topic a level belongs to, counted from 0. */
internal fun topicIndex(levelNumber: Int): Int = (levelNumber - 1).coerceAtLeast(0) / LEVELS_PER_TOPIC

@Composable
fun TopicArt(levelNumber: Int, size: Dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(topicArt(levelNumber)),
        contentDescription = null,
        modifier = modifier.size(size).clip(RoundedCornerShape(percent = TOPIC_CORNER_PERCENT)),
    )
}

private const val LEVELS_PER_TOPIC = 3
private const val TOPIC_CORNER_PERCENT = 26

private val TOPIC_ART = intArrayOf(
    R.drawable.art_topic_emergency,
    R.drawable.art_topic_documents,
    R.drawable.art_topic_utilities,
    R.drawable.art_topic_local_government,
    R.drawable.art_topic_rights,
    R.drawable.art_topic_state,
    R.drawable.art_topic_mixed,
)

/** A profile picture inside a coloured ring, as on the podium and the profile card. */
@Composable
fun FramedAvatar(art: AvatarArt, size: Dp, ring: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(size).background(ring, Radius.full).padding(size * FRAME_RING_FRACTION),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painterResource(art.drawable),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().clip(Radius.full),
        )
    }
}

private const val FRAME_RING_FRACTION = 0.07f
