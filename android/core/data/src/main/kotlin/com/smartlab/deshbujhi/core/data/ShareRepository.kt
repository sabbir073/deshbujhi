package com.smartlab.deshbujhi.core.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.network.PictureDownloader
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.CreateShareRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Links that show others what the player did, and the pictures that go along with them. */
@Singleton
class ShareRepository @Inject internal constructor(
    private val api: PlayApi,
    private val downloader: PictureDownloader,
) {
    /** The link to something of the player, or null when the server cannot be reached or has nothing to show. */
    suspend fun link(kind: String, ref: String, english: Boolean): String? =
        try {
            HOME + apiCall { api.createShare(CreateShareRequest(kind, ref, if (english) "en" else "bn")) }.path
        } catch (_: AppError) {
            null
        }

    /** The square picture of a link. Always asked for again: the player may have a new name or photo. */
    suspend fun card(link: String): Bitmap? {
        val bytes = downloader.download(link.removePrefix(HOME) + "/square.jpg") ?: return null
        return withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
    }

    companion object {
        const val HOME = "https://${AppLink.HOST}"
    }
}
