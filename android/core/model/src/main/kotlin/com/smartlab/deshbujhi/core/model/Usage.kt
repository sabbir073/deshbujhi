package com.smartlab.deshbujhi.core.model

/** One thing the player did, such as opening a screen. It carries no free text and nothing personal. */
data class UsageEvent(
    val name: String,
    val atEpochMillis: Long,
    /** A few short facts, such as the name of the screen. */
    val props: Map<String, String> = emptyMap(),
)

/**
 * The events that wait to be sent. It holds a limited number: when the phone stays
 * offline for long, the oldest events give way to the new ones.
 */
class UsageQueue(private val capacity: Int = CAPACITY) {
    private val waiting = ArrayDeque<UsageEvent>()

    val size: Int get() = synchronized(waiting) { waiting.size }

    fun add(event: UsageEvent) = synchronized(waiting) {
        if (waiting.size == capacity) waiting.removeFirst()
        waiting.addLast(event)
    }

    /** Takes the oldest events out, as many as one request may carry. */
    fun takeBatch(): List<UsageEvent> = synchronized(waiting) {
        List(minOf(BATCH, waiting.size)) { waiting.removeFirst() }
    }

    /** Puts a batch that could not be sent back in front, as far as there is room. */
    fun putBack(batch: List<UsageEvent>) = synchronized(waiting) {
        batch.takeLast(capacity - waiting.size).asReversed().forEach(waiting::addFirst)
    }

    companion object {
        /** The server takes this many events in one request. */
        const val BATCH = 50
        const val CAPACITY = 200
    }
}
