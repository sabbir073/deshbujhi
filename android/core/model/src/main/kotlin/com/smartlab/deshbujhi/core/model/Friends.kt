package com.smartlab.deshbujhi.core.model

/** How the player stands to another player. */
enum class Relation {
    NONE,

    /** The player asked and waits for the answer. */
    REQUESTED,

    /** The other player asked and waits for the answer. */
    INCOMING,
    FRIENDS,
    SELF,

    /** The player has blocked the other. */
    BLOCKED,
}

/** A player as the friends list and the search show them. */
data class Friend(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatar: String?,
    val frame: String?,
    val districtBn: String?,
    val districtEn: String?,
    val level: Int,
    val streakCurrent: Int,
    /** XP earned since Sunday, Dhaka time. */
    val weekXp: Int,
    val playedToday: Boolean,
    val relation: Relation,
)

data class FriendList(
    /** The player's own friend code, seven letters and digits. */
    val code: String,
    val maxFriends: Int,
    /** Requests that wait for the player's answer, the newest first. */
    val requests: List<Friend>,
    /** The busiest friend of this week first. */
    val friends: List<Friend>,
    /** Requests of the player that wait for the other one's answer. */
    val sent: List<Friend> = emptyList(),
)

enum class PlayerReportReason { NAME, PHOTO, CHEATING, HARASSMENT, OTHER }

/** The friend code and the link that carries it, as they are shown, shared and scanned. */
object FriendCode {
    private const val LINK = "https://${AppLink.HOST}/f/"
    private val Shape = Regex("^(?:DB)?([A-Z2-9]{7})$")

    /** "AYSH7Q2" becomes "DB-AYSH-7Q2", which is easier to read aloud. */
    fun display(code: String): String =
        if (code.length == 7) "DB-${code.take(4)}-${code.drop(4)}" else code

    fun link(code: String): String = LINK + code

    /** The code inside a scanned link or a typed code, or null when the text holds none. */
    fun parse(text: String): String? {
        val last = text.trim().substringBefore('?').trimEnd('/').substringAfterLast('/')
        val plain = last.uppercase().replace("-", "").replace(" ", "")
        return Shape.find(plain)?.groupValues?.get(1)
    }
}
