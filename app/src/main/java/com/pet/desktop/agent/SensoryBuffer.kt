package com.pet.desktop.agent

import com.pet.desktop.sensor.SensorEvent
import java.util.concurrent.ConcurrentLinkedDeque

class SensoryBuffer(private val maxSize: Int = 20, private val maxAgeMs: Long = 30_000) {

    data class Entry(
        val timestamp: Long = System.currentTimeMillis(),
        val event: SensorEvent,
        val description: String
    )

    private val buffer = ConcurrentLinkedDeque<Entry>()

    fun push(event: SensorEvent, description: String) {
        buffer.addLast(Entry(event = event, description = description))
        trim()
    }

    fun recent(count: Int = 5): List<Entry> {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        return buffer.filter { it.timestamp > cutoff }.takeLast(count)
    }

    fun recentDescriptions(count: Int = 5): List<String> =
        recent(count).map { it.description }

    fun hasEventSince(type: Class<out SensorEvent>, sinceMs: Long): Boolean {
        val cutoff = System.currentTimeMillis() - sinceMs
        return buffer.any { it.timestamp > cutoff && type.isInstance(it.event) }
    }

    fun clear() = buffer.clear()

    private fun trim() {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        while (buffer.size > maxSize || (buffer.peekFirst()?.timestamp ?: Long.MAX_VALUE) < cutoff) {
            buffer.pollFirst() ?: break
        }
    }
}
