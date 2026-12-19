package com.resq.engine

/** FIFO by first sighting. Supply a monotonic clock. */
class SeenCache(private val clock: Clock, private val config: RelayConfig = RelayConfig()) {
    private data class Key(val id: Int, val resolved: Boolean)
    private val entries = linkedMapOf<Key, Long>()

    init {
        require(config.seenCacheSize > 0)
        require(config.seenCacheTtlMs > 0)
    }

    /** A resolution must pass even if its SOS was already seen. */
    @Synchronized
    fun recordIfNew(messageId: Int, resolved: Boolean = false): Boolean {
        val now = clock.nowMs()
        val key = Key(messageId, resolved)
        val iterator = entries.values.iterator()
        while (iterator.hasNext()) {
            if (now - iterator.next() < config.seenCacheTtlMs) break
            iterator.remove()
        }
        if (key in entries) return false
        if (entries.size == config.seenCacheSize) entries.remove(entries.keys.first())
        entries[key] = now
        return true
    }
}
