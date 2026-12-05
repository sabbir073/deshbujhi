package com.smartlab.deshbujhi.core.model

/** A shared link that opens a place inside the app. */
sealed interface AppLink {
    /** An invitation to a duel. */
    data class Duel(val code: String) : AppLink

    /** An invitation to join a class. */
    data class JoinClass(val code: String) : AppLink

    /** A player's friend code. */
    data class Friend(val code: String) : AppLink

    companion object {
        /** The address our links live at. The manifest names the same host. */
        const val HOST = "deshbujhi.app"

        private val DuelCode = Regex("^[A-Z0-9]{6}$")

        /**
         * Reads a link such as https://deshbujhi.app/d/K7P4Q2.
         * Null for every address that is not one of ours, so a stray link opens the app and nothing more.
         */
        fun parse(url: String): AppLink? {
            val rest = url.trim().substringAfter("://", "").substringBefore('?').substringBefore('#')
            val parts = rest.split('/').filter { it.isNotEmpty() }
            if (parts.size != 3 || !parts[0].equals(HOST, ignoreCase = true)) return null
            val code = parts[2]
            return when (parts[1]) {
                "d" -> code.uppercase().takeIf { DuelCode.matches(it) }?.let(::Duel)
                "c" -> ClassCode.parse(code)?.let(::JoinClass)
                "f" -> FriendCode.parse(code)?.let(::Friend)
                else -> null
            }
        }
    }
}
