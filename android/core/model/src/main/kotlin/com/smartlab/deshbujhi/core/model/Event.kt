package com.smartlab.deshbujhi.core.model

import java.time.LocalDate

/** The colours, the mascot and the pictures of a national-day event. The server names one by its key. */
enum class EventTheme(val key: String) {
    VICTORY_DAY("victory_day"),
    EKUSHE("ekushe"),
    INDEPENDENCE_DAY("independence_day"),
    BOISHAKH("boishakh"),
    ;

    companion object {
        /** A theme this version does not know is shown as Victory Day, the flag's own colours. */
        fun of(key: String): EventTheme = entries.firstOrNull { it.key == key } ?: VICTORY_DAY
    }
}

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

/** The national-day event that runs today. */
data class Event(
    val key: String,
    val theme: EventTheme,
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
