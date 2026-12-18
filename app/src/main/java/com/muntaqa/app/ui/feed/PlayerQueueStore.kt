package com.muntaqa.app.ui.feed

import java.util.UUID

/**
 * Carries the exact visible order from a library or favorites list into the
 * direct player without putting potentially thousands of IDs into a route.
 * Only a handful of recent queues are kept, and the token is validated against
 * the start video. If the process was killed, the player rebuilds its queue
 * from the repository instead.
 */
object PlayerQueueStore {
    private data class Entry(val ids: List<Long>, val startId: Long)

    private val entries = object : LinkedHashMap<String, Entry>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean = size > 6
    }

    @Synchronized
    fun put(ids: List<Long>, startId: Long): String {
        val token = UUID.randomUUID().toString()
        entries[token] = Entry(ids, startId)
        return token
    }

    @Synchronized
    fun get(token: String?, startId: Long): List<Long>? {
        val entry = entries[token] ?: return null
        return if (entry.startId == startId) entry.ids else null
    }
}
