package com.smartlab.deshbujhi.feature.round

/**
 * Whether the sun glides between two seconds. In a long round one second moves it by less than a
 * pixel or two, so it steps and the phone rests while the player reads.
 */
internal fun sunGlides(limitSeconds: Int): Boolean = limitSeconds in 1..GLIDE_LIMIT_SECONDS

/** Whether the clock gives its small pulse at this second: every ten seconds of the last minute. */
internal fun clockPulses(clock: QuizClock): Boolean =
    clock.alarm && clock.secondsLeft > 0 && clock.secondsLeft % PULSE_EVERY_SECONDS == 0L

/** The number a counting score shows at [progress] of its way to [score]. */
internal fun countedScore(score: Int, progress: Float): Int =
    if (progress >= 1f) score else (score * progress.coerceAtLeast(0f)).toInt()

private const val GLIDE_LIMIT_SECONDS = 300
private const val PULSE_EVERY_SECONDS = 10L
