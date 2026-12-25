package com.smartlab.deshbujhi.core.model

/** Every failure the data layer hands to the screens. */
sealed class AppError(message: String? = null, cause: Throwable? = null) : Exception(message, cause) {

    /** No connection, or the server could not be reached in time. */
    class Offline(cause: Throwable) : AppError(cause = cause)

    /** The server refused the request. [code] is stable and maps to a translated message. */
    class Server(val status: Int, val code: String) : AppError("$status $code")

    class Unexpected(cause: Throwable) : AppError(cause = cause)
}

object ErrorCodes {
    const val LEVEL_COMING_SOON = "level_coming_soon"
    const val LEVEL_NOT_READY = "level_not_ready"
    const val NO_ACTIVE_ATTEMPT = "no_active_attempt"
    const val ATTEMPT_IN_PROGRESS = "attempt_in_progress"
    const val ATTEMPT_SUBMITTED = "attempt_submitted"
    const val DEADLINE_PASSED = "deadline_passed"
    const val PHOTO_BLOCKED = "photo_blocked"
    const val TOO_MANY_PHOTOS = "too_many_photos"
    const val USERNAME_TAKEN = "username_taken"
    const val NO_MISTAKES = "no_mistakes"
    const val NOT_ENOUGH_COINS = "not_enough_coins"
    const val SHIELD_LIMIT = "shield_limit"
    const val DAILY_NOT_READY = "daily_not_ready"
    const val DAILY_DONE = "daily_done"
    const val DAILY_NOT_STARTED = "daily_not_started"
    const val NO_EVENT = "no_event"
    const val EVENT_NOT_STARTED = "event_not_started"
    const val PLAYER_NOT_FOUND = "player_not_found"
    const val CANNOT_ADD_SELF = "cannot_add_self"
    const val FRIEND_LIMIT = "friend_limit"
    const val DUEL_NOT_FOUND = "duel_not_found"
    const val DUEL_NOT_READY = "duel_not_ready"
    const val DUEL_OVER = "duel_over"
    const val DUEL_NOT_ACCEPTED = "duel_not_accepted"
    const val DUEL_NOT_YOURS_TO_ACCEPT = "duel_not_yours_to_accept"
    const val DUEL_ALREADY_ACCEPTED = "duel_already_accepted"
    const val ANNOUNCEMENT_NOT_FOUND = "announcement_not_found"
    const val DUEL_PART_DONE = "duel_part_done"
    const val CLASS_NOT_FOUND = "class_not_found"
    const val CLASS_CLOSED = "class_closed"
    const val CLASS_FULL = "class_full"
    const val CLASS_OWN = "class_own"
    const val ALREADY_IN_CLASS = "already_in_class"
    const val CLASS_LIMIT = "class_limit"
    const val INVALID_CLASS = "invalid_class"
    const val NOT_IN_CLASS = "not_in_class"
    const val NOT_CLASS_TEACHER = "not_class_teacher"
}
