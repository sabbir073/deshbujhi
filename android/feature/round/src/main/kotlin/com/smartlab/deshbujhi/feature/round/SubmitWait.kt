package com.smartlab.deshbujhi.feature.round

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Why answers that were handed in have not arrived yet. */
enum class SubmitWait { NO_NETWORK, SLOW }

/**
 * Runs [submit] and tells the player when it takes a while: at once without a network, and after
 * two seconds with one.
 */
internal suspend fun <T> tellingWait(online: Boolean, onWait: (SubmitWait) -> Unit, submit: suspend () -> T): T = coroutineScope {
    if (!online) onWait(SubmitWait.NO_NETWORK)
    val slow = launch {
        delay(SLOW_AFTER_MILLIS)
        if (online) onWait(SubmitWait.SLOW)
    }
    try {
        submit()
    } finally {
        slow.cancel()
    }
}

/** The pause before answers that wait for a network are tried again while the screen is open. */
internal const val RETRY_MILLIS = 5000L
private const val SLOW_AFTER_MILLIS = 2000L
