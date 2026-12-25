package com.smartlab.deshbujhi.core.model

import java.time.Instant

/** The kinds that share a channel of the phone and a filter of the inbox. */
enum class NoticeGroup { FRIENDS, DUELS, CLASSES, NEWS }

/** What happened between players. [key] is the name the server uses. */
enum class NoticeKind(val key: String, val group: NoticeGroup) {
    FRIEND_REQUEST("friend_request", NoticeGroup.FRIENDS),
    FRIEND_ACCEPTED("friend_accepted", NoticeGroup.FRIENDS),
    DUEL_INVITE("duel_invite", NoticeGroup.DUELS),
    DUEL_ACCEPTED("duel_accepted", NoticeGroup.DUELS),
    DUEL_DECLINED("duel_declined", NoticeGroup.DUELS),
    DUEL_TURN("duel_turn", NoticeGroup.DUELS),
    DUEL_RESULT("duel_result", NoticeGroup.DUELS),
    CLASS_JOINED("class_joined", NoticeGroup.CLASSES),
    CLASS_WORK("class_work", NoticeGroup.CLASSES),
    CLASS_NOTE("class_note", NoticeGroup.CLASSES),
    CLASS_DUE("class_due", NoticeGroup.CLASSES),
    CLASS_REMOVED("class_removed", NoticeGroup.CLASSES),

    /** A kind a newer server knows and this version does not: it is only read. */
    OTHER("", NoticeGroup.NEWS),
    ;

    /** The place a notice of this kind opens for [ref], or null when the reference is not one of ours. */
    fun target(ref: String?): AppLink? = when (this) {
        FRIEND_REQUEST, FRIEND_ACCEPTED -> AppLink.playerId(ref)?.let(AppLink::Player)
        DUEL_INVITE, DUEL_ACCEPTED, DUEL_DECLINED, DUEL_TURN, DUEL_RESULT -> AppLink.duelCode(ref)?.let { AppLink.Duel(it) }
        CLASS_JOINED, CLASS_WORK, CLASS_NOTE, CLASS_DUE -> AppLink.classId(ref)?.let(AppLink::Classroom)
        CLASS_REMOVED, OTHER -> null
    }

    companion object {
        fun of(key: String?): NoticeKind = entries.firstOrNull { it != OTHER && it.key == key } ?: OTHER
    }
}

data class NoticeActor(val userId: String, val displayName: String, val avatar: String?, val frame: String?)

/** One line behind the bell: something another player or a teacher did. */
data class Notice(
    val id: String,
    val kind: NoticeKind,
    val titleBn: String,
    val titleEn: String,
    val bodyBn: String,
    val bodyEn: String,
    val actor: NoticeActor?,
    /** The player, the duel or the class it is about. */
    val ref: String?,
    /** True while the request or the invitation still waits for the player's answer. */
    val actionable: Boolean,
    val createdAt: Instant,
    val read: Boolean,
) {
    val target: AppLink? get() = kind.target(ref)

    fun title(english: Boolean): String = if (english && titleEn.isNotBlank()) titleEn else titleBn

    fun body(english: Boolean): String = if (english && bodyEn.isNotBlank()) bodyEn else bodyBn
}

data class NoticeList(val items: List<Notice>, val unread: Int)

/**
 * A push the app draws by itself. Only the ids in it matter, and only after they were checked:
 * what a request or a duel is worth is asked from the server when the player answers.
 */
data class PushMessage(
    val kind: NoticeKind,
    val titleBn: String,
    val titleEn: String,
    val bodyBn: String,
    val bodyEn: String,
    /** The player, the duel or the class; null for a kind that names none. */
    val ref: String?,
    /** What a tap opens; null for the home screen. */
    val opens: AppLink?,
    /** The same thing told twice takes the place of the first one. */
    val tag: String,
) {
    fun title(english: Boolean): String = if (english && titleEn.isNotBlank()) titleEn else titleBn

    fun body(english: Boolean): String = if (english && bodyEn.isNotBlank()) bodyEn else bodyBn

    companion object {
        /** Reads the data of a push. Null when it has nothing to say, or names something that is not an id of ours. */
        fun of(data: Map<String, String>): PushMessage? {
            val key = data["kind"].orEmpty()
            val titleBn = data["title_bn"].orEmpty().ifBlank { data["title_en"].orEmpty() }
            if (key.isBlank() || titleBn.isBlank()) return null
            val kind = NoticeKind.of(key)
            val ref = data["ref"]?.takeIf { it.isNotBlank() }
            val target = kind.target(ref)
            // A known kind without the thing it is about could only offer buttons that do nothing.
            if (target == null && kind != NoticeKind.OTHER && kind != NoticeKind.CLASS_REMOVED) return null
            return PushMessage(
                kind = kind,
                titleBn = titleBn,
                titleEn = data["title_en"].orEmpty(),
                bodyBn = data["body_bn"].orEmpty(),
                bodyEn = data["body_en"].orEmpty(),
                ref = ref.takeIf { target != null },
                // A request opens the list where it can be answered next to the others.
                opens = if (kind == NoticeKind.FRIEND_REQUEST) AppLink.Friends else target ?: AppLink.ofPush(data[AppLink.PUSH_OPENS]),
                tag = tag(kind, ref.takeIf { target != null } ?: data["notification_id"].orEmpty()),
            )
        }

        fun tag(kind: NoticeKind, ref: String): String = "${kind.key}:$ref"
    }
}
