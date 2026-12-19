package com.resq.engine

import org.junit.Assert.*
import org.junit.Test

class SeenCacheTest {
    private val clock = ManualClock()
    private val config = RelayConfig(seenCacheSize = 2, seenCacheTtlMs = 10)
    private val cache = SeenCache(clock, config)

    @Test fun independentIds() {
        assertTrue(cache.recordIfNew(Int.MIN_VALUE))
        assertTrue(cache.recordIfNew(Int.MAX_VALUE))
        assertFalse(cache.recordIfNew(Int.MIN_VALUE))
    }

    @Test fun duplicateDoesNotExtendExpiry() {
        assertTrue(cache.recordIfNew(1))
        clock.advance(9)
        assertFalse(cache.recordIfNew(1))
        clock.advance(1)
        assertTrue(cache.recordIfNew(1))
    }

    @Test fun capacityEvictsFirstInsertionDespiteDuplicate() {
        cache.recordIfNew(1)
        cache.recordIfNew(2)
        assertFalse(cache.recordIfNew(1))
        assertTrue(cache.recordIfNew(3))
        assertFalse(cache.recordIfNew(2))
        assertTrue(cache.recordIfNew(1))
    }

    @Test fun invalidBounds() {
        for (value in listOf(0, -1)) {
            assertThrows(IllegalArgumentException::class.java) {
                SeenCache(clock, config.copy(seenCacheSize = value))
            }
            assertThrows(IllegalArgumentException::class.java) {
                SeenCache(clock, config.copy(seenCacheTtlMs = value.toLong()))
            }
        }
    }
}
