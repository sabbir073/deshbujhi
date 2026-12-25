package com.smartlab.deshbujhi.feature.start

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as BitmapCanvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android's own photo picker, followed by the page that crops the photo to a circle. The app
 * sees only the one photo the player picks, so no permission is asked for. Call the result to open it.
 */
@Composable
internal fun rememberPhotoPicker(onPhoto: (ByteArray) -> Unit, onUnusable: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<Bitmap?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val photo = context.readPhoto(uri)
                if (photo == null) onUnusable() else picked = photo
            }
        }
    }
    picked?.let { photo ->
        CropDialog(
            photo = photo,
            onDone = { square ->
                picked = null
                scope.launch { onPhoto(photo.cropped(square)) }
            },
            onDismiss = { picked = null },
        )
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

/** The photo upright and no larger than the crop needs, or null when it cannot be opened. */
private suspend fun Context.readPhoto(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeNew(uri) else decodeOld(uri)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        // The other app took the photo back before it was read.
        null
    }?.takeIf { min(it.width, it.height) >= SMALLEST_SIDE }
}

@RequiresApi(Build.VERSION_CODES.P)
private fun Context.decodeNew(uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
        // A picture on the graphics card could not be drawn into the crop.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height))
    }

/** Before Android 9 the turn of the camera has to be read and undone by hand. */
private fun Context.decodeOld(uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0) return null
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
    val bitmap = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
    val orientation = contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
}

/** How many pixels become one, so the shorter side stays large enough to zoom into. */
private fun sampleSize(width: Int, height: Int): Int {
    var sample = 1
    while (min(width, height) / (sample * 2) >= READ_SIDE) sample *= 2
    return sample
}

/** The square of the photo as the small JPEG the server gets. The place and the camera are not in it. */
private suspend fun Bitmap.cropped(square: Rect): ByteArray = withContext(Dispatchers.Default) {
    val side = min(square.width(), PHOTO_SIDE)
    val small = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    BitmapCanvas(small).apply {
        drawColor(android.graphics.Color.WHITE)
        drawBitmap(this@cropped, square, Rect(0, 0, side, side), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }.toByteArray()
}

@Composable
private fun CropDialog(photo: Bitmap, onDone: (Rect) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // The dialog has a window of its own, which does not know that the page is light.
        val view = LocalView.current
        val dark = DeshTheme.colors.isDark
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let {
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark
            }
        }
        CropPage(photo, onDone, onDismiss)
    }
}

/** The photo under a round window. Two fingers zoom and one moves it; it always fills the window. */
@Composable
private fun CropPage(photo: Bitmap, onDone: (Rect) -> Unit, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    var zoom by remember(photo) { mutableFloatStateOf(1f) }
    // How far the middle of the photo is from the middle of the window, in pixels of the screen.
    var shift by remember(photo) { mutableStateOf(Offset.Zero) }
    var window by remember { mutableFloatStateOf(0f) }

    fun scale() = window / min(photo.width, photo.height) * zoom

    fun limited(offset: Offset): Offset {
        val roomX = max(0f, (photo.width * scale() - window) / 2)
        val roomY = max(0f, (photo.height * scale() - window) / 2)
        return Offset(offset.x.coerceIn(-roomX, roomX), offset.y.coerceIn(-roomY, roomY))
    }

    fun chosen(): Rect {
        val side = (window / scale()).roundToInt().coerceIn(1, min(photo.width, photo.height))
        val left = (photo.width / 2f - shift.x / scale() - side / 2f).roundToInt().coerceIn(0, photo.width - side)
        val top = (photo.height / 2f - shift.y / scale() - side / 2f).roundToInt().coerceIn(0, photo.height - side)
        return Rect(left, top, left + side, top + side)
    }

    Column(Modifier.fillMaxSize().background(colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.start_photo_crop_title), onDismiss, stringResource(R.string.start_back))
        Spacer(Modifier.weight(1f))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, LARGEST_WINDOW)
            window = with(LocalDensity.current) { side.toPx() }
            val image = remember(photo) { photo.asImageBitmap() }
            val shade = colors.canvas.copy(alpha = 0.78f)
            val hint = stringResource(R.string.start_photo_crop_hint)
            Canvas(
                Modifier
                    .size(side)
                    .clipToBounds()
                    .semantics { contentDescription = hint }
                    .pointerInput(photo) {
                        detectTransformGestures { _, pan, change, _ ->
                            val before = zoom
                            zoom = (zoom * change).coerceIn(1f, MAX_ZOOM)
                            shift = limited(shift * (zoom / before) + pan)
                        }
                    },
            ) {
                val drawn = IntSize((photo.width * scale()).roundToInt(), (photo.height * scale()).roundToInt())
                val corner = IntOffset(
                    (center.x + shift.x - drawn.width / 2f).roundToInt(),
                    (center.y + shift.y - drawn.height / 2f).roundToInt(),
                )
                drawImage(image, dstOffset = corner, dstSize = drawn, filterQuality = FilterQuality.Medium)
                // Everything outside the circle is dimmed: only the circle is shown to others.
                val circle = Path().apply { addOval(size.toRect()) }
                clipPath(circle, ClipOp.Difference) { drawRect(shade) }
            }
        }
        Text(
            stringResource(R.string.start_photo_crop_hint),
            style = DeshTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        Spacer(Modifier.weight(1f))
        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.start_photo_seen_by),
                style = DeshTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            DeshButton(stringResource(R.string.start_photo_use), { onDone(chosen()) }, Modifier.fillMaxWidth())
            DeshButton(stringResource(R.string.start_photo_cancel), onDismiss, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
}

private const val PHOTO_SIDE = 512
private const val READ_SIDE = 1024
private const val SMALLEST_SIDE = 64
private const val JPEG_QUALITY = 90
private const val MAX_ZOOM = 5f
private val LARGEST_WINDOW = 420.dp
