package com.smartlab.deshbujhi.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale

/** Where the pictures uploaded in the admin come from. The app provides it; previews have none. */
interface PictureSource {
    fun inMemory(path: String): Bitmap?

    suspend fun load(path: String): Bitmap?
}

val LocalPictures = staticCompositionLocalOf<PictureSource> {
    object : PictureSource {
        override fun inMemory(path: String): Bitmap? = null

        override suspend fun load(path: String): Bitmap? = null
    }
}

/** A picture from our server. It draws nothing until it is there, then fades in over what lies behind. */
@Composable
fun RemotePicture(
    path: String,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val pictures = LocalPictures.current
    var picture by remember(path) { mutableStateOf(pictures.inMemory(path)) }
    val alpha = remember(path) { Animatable(if (picture == null) 0f else 1f) }
    LaunchedEffect(path) {
        if (picture == null) picture = pictures.load(path)
        alpha.animateTo(1f, tween(FADE_MILLIS))
    }
    picture?.let {
        Image(
            bitmap = remember(it) { it.asImageBitmap() },
            contentDescription = null,
            contentScale = contentScale,
            alignment = alignment,
            modifier = modifier.graphicsLayer { this.alpha = alpha.value },
        )
    }
}

/** Reads a colour such as #006a4e, or null when it is not one. */
fun parseHexColor(hex: String): Color? =
    if (HEX_COLOR.matches(hex)) Color(OPAQUE or hex.drop(1).toLong(radix = 16)) else null

private val HEX_COLOR = Regex("#[0-9a-fA-F]{6}")
private const val OPAQUE = 0xFF000000L
private const val FADE_MILLIS = 220
