package com.smartlab.deshbujhi.core.model

/** A shared link or a tapped push that opens a place inside the app. */
sealed interface AppLink {
    /** A duel. [accept] is set when the player already said yes, with the button of its notification. */
    data class Duel(val code: String, val accept: Boolean = false) : AppLink

    /** The friends and the requests that wait, from a push. */
    data object Friends : AppLink

    /** The list under the bell, from several notifications at once. */
    data object Inbox : AppLink

    /** The profile of a player, from a push. */
    data class Player(val userId: String) : AppLink

    /** A class the player teaches or studies in, from a push. */
    data class Classroom(val classId: String) : AppLink

    /** An invitation to join a class. */
    data class JoinClass(val code: String) : AppLink

    /** A player's friend code. */
    data class Friend(val code: String) : AppLink

    /** Today's challenge, from a push. */
    data object Daily : AppLink

    /** The national event, from a push. */
    data object Event : AppLink

    /**
     * A round the player left, from its own notice. [launchId] is the visit that opened it: with it
     * the round screen goes on while the time runs and shows the result after that.
     */
    data class Round(val level: Int, val round: Int, val launchId: String) : AppLink {
        /** The name [ofPush] reads. */
        fun asPush() = "round/$level/$round/$launchId"
    }

    companion object {
        /**
         * The address our links live at: the website, which opens the app or points to Play.
         * The manifest names the same host, and so must every link the app hands out.
         */
        const val HOST = "deshbujhi.mailyap.com"

        /** The name under which a push carries the screen a tap opens. The server uses the same. */
        const val PUSH_OPENS = "opens"

        /** Set by the "accept" button of our own duel notification, never by the server. */
        const val PUSH_ACCEPT = "accept_duel"

        /**
         * The place a tapped push opens. Null for the home screen, which the app shows anyway,
         * and for every name this version does not know.
         */
        fun ofPush(opens: String?): AppLink? = when (opens) {
            "daily" -> Daily
            "event" -> Event
            "friends" -> Friends
            "inbox" -> Inbox
            null -> null
            else -> when (opens.substringBefore('/')) {
                "player" -> playerId(opens.substringAfter('/'))?.let(::Player)
                "duel" -> duelCode(opens.substringAfter('/'))?.let { Duel(it) }
                "class" -> classId(opens.substringAfter('/'))?.let(::Classroom)
                else -> RoundPush.matchEntire(opens)?.destructured?.let { (level, round, launchId) ->
                    Round(level.toInt(), round.toInt(), launchId)
                }
            }
        }

        /** The name [ofPush] reads, for the places a notification opens. Null for the home screen. */
        fun asPush(link: AppLink?): String? = when (link) {
            Friends -> "friends"
            Inbox -> "inbox"
            is Player -> "player/${link.userId}"
            is Duel -> "duel/${link.code}"
            is Classroom -> "class/${link.classId}"
            Daily -> "daily"
            Event -> "event"
            is Round -> link.asPush()
            is JoinClass, is Friend, null -> null
        }

        /** [text] when it is an id of a player and nothing else. */
        fun playerId(text: String?): String? = text?.takeIf(Uuid::matches)

        fun classId(text: String?): String? = text?.takeIf(Uuid::matches)

        fun duelCode(text: String?): String? = text?.takeIf(DuelCode::matches)

        private val Uuid = Regex("^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$")

        private val RoundPush = Regex("^round/(\\d{1,4})/(\\d{1,4})/([0-9a-f-]{36})$")

        private val DuelCode = Regex("^[A-Z0-9]{6}$")

        /**
         * Reads a link such as https://deshbujhi.mailyap.com/d/K7P4Q2.
         * Null for every address that is not one of ours, so a stray link opens the app and nothing more.
         */
        fun parse(url: String): AppLink? {
            val rest = url.trim().substringAfter("://", "").substringBefore('?').substringBefore('#')
            val parts = rest.split('/').filter { it.isNotEmpty() }
            if (parts.size != 3 || !parts[0].equals(HOST, ignoreCase = true)) return null
            val code = parts[2]
            return when (parts[1]) {
                "d" -> code.uppercase().takeIf { DuelCode.matches(it) }?.let { Duel(it) }
                "c" -> ClassCode.parse(code)?.let(::JoinClass)
                "f" -> FriendCode.parse(code)?.let(::Friend)
                else -> null
            }
        }
    }
}
