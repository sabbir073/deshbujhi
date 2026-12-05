package com.smartlab.deshbujhi.core.model

import java.time.Instant

/** What a message is about; it picks the icon and the filter it shows under. */
enum class AnnouncementKind { NEWS, EVENT, LEVELS, MAINTENANCE }

/** What the button under a message does. */
enum class AnnouncementAction { PLAY, EVENT, REMINDER }

/** A message from the team: news, an event, new levels or planned downtime. */
data class Announcement(
    val id: String,
    val kind: AnnouncementKind,
    val titleBn: String,
    val titleEn: String?,
    val summaryBn: String,
    val summaryEn: String?,
    val bodyBn: String,
    val bodyEn: String?,
    /** Null for a message that is only read. */
    val action: AnnouncementAction?,
    /** True when the message may open by itself on the home screen, once. */
    val popup: Boolean,
    val publishedAt: Instant,
    val read: Boolean,
) {
    // A message without an English text is shown in Bangla to everyone.
    fun title(english: Boolean): String = titleEn.takeIf { english } ?: titleBn

    fun summary(english: Boolean): String = summaryEn.takeIf { english } ?: summaryBn

    fun body(english: Boolean): String = bodyEn.takeIf { english } ?: bodyBn
}

data class Inbox(val items: List<Announcement>, val unread: Int)
