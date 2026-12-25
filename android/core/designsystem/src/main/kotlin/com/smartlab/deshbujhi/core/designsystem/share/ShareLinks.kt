package com.smartlab.deshbujhi.core.designsystem.share

import android.graphics.Bitmap
import androidx.compose.runtime.staticCompositionLocalOf

/** Something a player can show to others through a link. */
sealed interface Shareable {
    /** The server makes the link and writes what the page and the pictures say. [ref] names which one. */
    data class Made(val kind: Kind, val ref: String = "") : Shareable

    /** An invitation, whose link already carries its code. */
    data class Invitation(val link: String) : Shareable

    /** The names are the ones the server knows, in small letters. */
    enum class Kind { ROUND, DAILY, EVENT, LEVEL, BADGE, OFFICE, DUEL, PROFILE, STREAK, MAP }
}

/** Makes links and fetches the pictures that belong to them. The app provides it; previews have none. */
interface ShareLinks {
    /** The link that shows [what], or null when it cannot be had now. */
    suspend fun linkTo(what: Shareable, english: Boolean): String?

    /** The square picture of a link, or null when it cannot be had now. */
    suspend fun cardOf(link: String): Bitmap?

    /** The address of the website, for when there is no link of its own. */
    val home: String
}

val LocalShareLinks = staticCompositionLocalOf<ShareLinks> {
    object : ShareLinks {
        override suspend fun linkTo(what: Shareable, english: Boolean): String? = null

        override suspend fun cardOf(link: String): Bitmap? = null

        override val home = ""
    }
}

/** The words of a share with the link on a line of its own, where every chat finds it. */
fun shareMessage(text: String, link: String): String = "$text\n$link"
