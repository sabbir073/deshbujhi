package com.smartlab.deshbujhi.core.notifications

/** What a round tells the clock that is shown outside the app. */
interface OutsideClock {
    /** A round started, or an answer in it changed. */
    fun running(round: RunningRound)

    /** The round was handed in. When the time ended it, the last notice still tells so. */
    fun finished(timeUp: Boolean)
}
