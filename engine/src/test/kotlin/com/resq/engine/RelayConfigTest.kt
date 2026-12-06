package com.resq.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RelayConfigTest {
    @Test
    fun defaultsMatchTrdValues() {
        val c = RelayConfig()
        assertEquals(5, c.hopLimit)
        assertEquals(5_000L, c.relayWindowMs)
        assertEquals(120_000L, c.refreshPeriodMs)
        assertEquals(360, c.maxActiveAgeMinutes)
        assertEquals(20, c.activeSetCap)
    }

    @Test
    fun activeSetFitsInOneRotationWithinTheRefreshPeriod() {
        // TRD 13.3: with a 5 s window and a 120 s refresh period, 24 messages fit; the cap is 20.
        val c = RelayConfig()
        assertEquals(24, c.maxLiveForRefresh())
        assertTrue(c.activeSetCap <= c.maxLiveForRefresh())
    }

    @Test
    fun resolvedRecordIsKeptAtLeastAsLongAsTheMaximumActiveAge() {
        val c = RelayConfig()
        assertTrue(c.resolvedRecordRetentionMinutes >= c.maxActiveAgeMinutes)
    }
}
