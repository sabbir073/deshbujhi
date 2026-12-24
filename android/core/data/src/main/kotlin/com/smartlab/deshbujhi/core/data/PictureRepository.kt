package com.smartlab.deshbujhi.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.smartlab.deshbujhi.core.network.PictureDownloader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The pictures of special days and of the opening screen. A picture never changes under
 * its address, so it is fetched once and then read from the phone, also without internet.
 */
@Singleton
class PictureRepository @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val downloader: PictureDownloader,
) {
    private val memory = LruCache<String, Bitmap>(MEMORY_PICTURES)
    private val lock = Mutex()
    private val folder get() = File(context.filesDir, "pictures")

    /** The picture when it is already in memory, for a first frame without a flash. */
    fun inMemory(path: String): Bitmap? = memory.get(path)

    /** The picture as far as this phone has it. Never waits for the internet. */
    suspend fun onPhone(path: String): Bitmap? = withContext(Dispatchers.IO) {
        inMemory(path) ?: decode(fileOf(path))?.also { memory.put(path, it) }
    }

    /** The picture from the phone, or else from the server. Null when neither has it. */
    suspend fun load(path: String): Bitmap? = onPhone(path) ?: lock.withLock {
        onPhone(path) ?: withContext(Dispatchers.IO) {
            val bytes = downloader.download(path) ?: return@withContext null
            save(fileOf(path), bytes)
            onPhone(path)
        }
    }

    private fun fileOf(path: String) = File(folder, path.filter(Char::isLetterOrDigit))

    /** Written under another name first, so a cut connection never leaves half a picture behind. */
    private fun save(file: File, bytes: ByteArray) {
        try {
            folder.mkdirs()
            folder.listFiles()?.sortedByDescending(File::lastModified)?.drop(KEPT_FILES)?.forEach(File::delete)
            val part = File(folder, file.name + ".part")
            part.writeBytes(bytes)
            part.renameTo(file)
        } catch (_: IOException) {
            // A full phone goes without the picture.
        }
    }

    private fun decode(file: File): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) {
            file.delete()
            return null
        }
        var sample = 1
        while (longest / (sample * 2) >= LONGEST_SIDE) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private companion object {
        const val MEMORY_PICTURES = 4
        const val KEPT_FILES = 12
        const val LONGEST_SIDE = 1600
    }
}
