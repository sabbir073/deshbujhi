package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.UsageEvent
import com.smartlab.deshbujhi.core.model.UsageQueue
import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.AppEventDto
import com.smartlab.deshbujhi.core.network.dto.EventBatchRequest
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Notes what the player does in the app, such as the screens they open, and sends it to
 * our own server in batches. Nothing goes to any other company, and a note that cannot
 * be sent is simply lost: the game never waits for it.
 */
@Singleton
class UsageTracker @Inject internal constructor(
    private val api: PlayApi,
    private val config: ApiConfig,
) {
    private val queue = UsageQueue()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sending = Mutex()

    fun track(name: String, props: Map<String, String> = emptyMap()) {
        queue.add(UsageEvent(name, System.currentTimeMillis(), props))
        if (queue.size >= SEND_AT) flush()
    }

    /** Sends what waits. Called when the app leaves the screen, and when enough has gathered. */
    fun flush() {
        scope.launch {
            sending.withLock {
                while (true) {
                    val batch = queue.takeBatch()
                    if (batch.isEmpty()) break
                    try {
                        apiCall { api.recordEvents(batch.toRequest()) }
                    } catch (_: AppError) {
                        // Offline, or not signed in yet: the events wait for the next try.
                        queue.putBack(batch)
                        break
                    }
                }
            }
        }
    }

    private fun List<UsageEvent>.toRequest() = EventBatchRequest(
        appVersion = config.appVersionCode,
        events = map { AppEventDto(it.name, Instant.ofEpochMilli(it.atEpochMillis).toString(), it.props.ifEmpty { null }) },
    )

    private companion object {
        const val SEND_AT = 20
    }
}
