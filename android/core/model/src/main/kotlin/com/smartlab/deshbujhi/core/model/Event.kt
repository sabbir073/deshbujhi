package com.smartlab.deshbujhi.core.model

import java.time.LocalDate

/** One row of an event's leaderboard. */
data class EventLeader(
    val rank: Int,
    val userId: String,
    val displayName: String,
    val avatar: String?,
    val districtBn: String?,
    val districtEn: String?,
    /** The player's best number of right answers. */
    val score: Int,
)

/** The player's own place in an event. */
data class EventStanding(val rank: Int, val score: Int)

/** The special day that runs today. The app knows no day by name: everything about it comes from the server. */
data class Event(
    val key: String,
    /** One of the built-in looks, or "custom" for a day with its own picture. */
    val theme: String,
    /** The picture of the day, as a path on our server. Null for a day without one. */
    val imageUrl: String?,
    /** "calm" for a day of remembrance or "festive". Null from a server that does not know moods yet. */
    val mood: String? = null,
    /** The point of the picture that must stay in view, from 0 to 1 from its left and its top. */
    val focusX: Float = 0.5f,
    val focusY: Float = 0.5f,
    /** A see-through picture that stands at the bottom right of the scene. */
    val frontImageUrl: String? = null,
    /** The colour behind texts over the picture, such as #003a2a. Blank when the main colour decides. */
    val shadeColor: String = "",
    /** The colour of texts over the picture: "light" or "dark". */
    val textOnImage: String = "light",
    /** The main colour of the day, such as #006a4e. Blank when the look decides. */
    val accent: String,
    val titleBn: String,
    val titleEn: String,
    val introBn: String,
    val introEn: String,
    val greetingBn: String,
    val greetingEn: String,
    /** False when the team wants the event shown as a card only, on a home screen in its usual colours. */
    val themedHome: Boolean,
    /** The national day, the last day of the event. */
    val date: LocalDate,
    val endsAtEpochMillis: Long,
    val questionCount: Int,
    val timeLimitSeconds: Int,
    /** The score that earns the limited badge. */
    val badgeScore: Int,
    /** Players who have finished the quiz at least once. */
    val players: Int,
    val badge: Badge,
    val leaders: List<EventLeader>,
    /** Null until the player finishes a try. */
    val me: EventStanding?,
)

/** A marked try of the event quiz. */
data class EventResult(
    val correctCount: Int,
    val total: Int,
    /** The player's best score in the event, this try included. */
    val best: Int,
    val rank: Int,
    /** The limited badge when this try has just earned it. */
    val newBadge: Badge?,
    /** In the order asked. */
    val questions: List<ReviewQuestion>,
)
