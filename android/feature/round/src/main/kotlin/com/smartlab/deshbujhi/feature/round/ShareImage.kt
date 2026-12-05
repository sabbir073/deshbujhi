package com.smartlab.deshbujhi.feature.round

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SHARE_FOLDER = "share"
private const val SHARE_FILE = "desh-bujhi-card.png"
private const val PNG = "image/png"
private const val FULL_QUALITY = 100

/** Where a friend can get the app. */
internal fun Context.appLink(): String = "https://play.google.com/store/apps/details?id=$packageName"

/** Writes the picture where other apps may read it for as long as the share lasts. */
private suspend fun Context.cachePicture(picture: Bitmap): Uri = withContext(Dispatchers.IO) {
    val folder = File(cacheDir, SHARE_FOLDER).apply { mkdirs() }
    val file = File(folder, SHARE_FILE)
    file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, FULL_QUALITY, it) }
    FileProvider.getUriForFile(this@cachePicture, "$packageName.share", file)
}

/** Opens the share sheet with the picture and a line of text. False when it could not be opened. */
internal suspend fun Context.sharePicture(picture: Bitmap, text: String): Boolean {
    val uri = try {
        cachePicture(picture)
    } catch (_: IOException) {
        return false
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = PNG
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        // The clip lets the share sheet show the picture and read it.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return open(Intent.createChooser(send, null))
}

/** Opens the share sheet with text alone. */
internal fun Context.shareLine(text: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return open(Intent.createChooser(send, null))
}

private fun Context.open(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

/**
 * Saves the picture to the phone's pictures. Before Android 10 this needs a storage
 * permission the app does not ask for, so there the caller falls back to the share sheet.
 */
internal val canSaveToGallery: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

internal suspend fun Context.savePicture(picture: Bitmap): Boolean = withContext(Dispatchers.IO) {
    if (!canSaveToGallery) return@withContext false
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "desh-bujhi-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, PNG)
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Desh Bujhi")
    }
    val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
    try {
        val stream = contentResolver.openOutputStream(uri) ?: throw IOException("no stream for the picture")
        stream.use { picture.compress(Bitmap.CompressFormat.PNG, FULL_QUALITY, it) }
        true
    } catch (_: IOException) {
        contentResolver.delete(uri, null, null)
        false
    }
}

internal fun Context.copyLink(link: String) {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(link, link))
}
