package com.smartlab.deshbujhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageQueueTest {
    private fun event(number: Int) = UsageEvent("screen_view", number.toLong())

    private fun UsageQueue.drain(): List<Long> = generateSequence { takeBatch().takeIf { it.isNotEmpty() } }.flatten().map { it.atEpochMillis }.toList()

    @Test
    fun `a batch carries the oldest events and no more than the server takes`() {
        val queue = UsageQueue()
        repeat(60) { queue.add(event(it)) }

        val batch = queue.takeBatch()

        assertEquals(UsageQueue.BATCH, batch.size)
        assertEquals(0L, batch.first().atEpochMillis)
        assertEquals(10, queue.size)
    }

    @Test
    fun `a full queue lets its oldest events go`() {
        val queue = UsageQueue(capacity = 3)
        repeat(5) { queue.add(event(it)) }

        assertEquals(listOf(2L, 3L, 4L), queue.drain())
    }

    @Test
    fun `a batch that was not sent goes back in its place`() {
        val queue = UsageQueue()
        repeat(3) { queue.add(event(it)) }
        val batch = queue.takeBatch()
        queue.add(event(3))

        queue.putBack(batch)

        assertEquals(listOf(0L, 1L, 2L, 3L), queue.drain())
    }

    @Test
    fun `putting back keeps the newest when the queue has filled up meanwhile`() {
        val queue = UsageQueue(capacity = 3)
        repeat(3) { queue.add(event(it)) }
        val batch = queue.takeBatch()
        queue.add(event(3))
        queue.add(event(4))

        queue.putBack(batch)

        assertEquals(listOf(2L, 3L, 4L), queue.drain())
    }
}
