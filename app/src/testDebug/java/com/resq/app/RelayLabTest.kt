package com.resq.app

import org.junit.Assert.*
import org.junit.Test

class RelayLabTest {
    private fun verify(scenario: Scenario, hops: List<Int>, deliveries: Int, forwards: Int, duplicates: Int) {
        repeat(2) {
            val lab = RelayLab(scenario)
            assertEquals(hops, hops.map { lab.step()!!.hop })
            assertTrue(lab.done)
            assertNull(lab.step())
            assertEquals("PASS", lab.result)
            assertEquals(deliveries, lab.phones.values.sumOf { it.deliveries })
            assertEquals(forwards, lab.phones.values.sumOf { it.forwards })
            assertEquals(duplicates, lab.phones.values.sumOf { it.duplicates })
        }
    }

    @Test fun line() = verify(Scenario.LINE, listOf(0, 1), 2, 1, 0)
    @Test fun backtrack() = verify(Scenario.RETURN, listOf(0, 1, 2), 2, 2, 1)
    @Test fun circle() = verify(Scenario.CIRCLE, listOf(0, 1, 2), 2, 2, 1)
    @Test fun boundary() = verify(Scenario.LIMIT, listOf(0, 1, 2), 3, 2, 0)
    @Test fun twoIds() = verify(Scenario.TWO, listOf(0, 0, 1, 1), 4, 2, 0)
    @Test fun diamond() = verify(Scenario.PATHS, listOf(0, 0, 1, 1), 3, 2, 1)

    @Test fun manualStepAndResetByReplacement() {
        val lab = RelayLab(Scenario.LINE)
        assertEquals("AB", lab.step()?.link)
        assertEquals(1, lab.count)
        assertFalse(lab.done)
        assertEquals(0L, lab.phones.getValue('C').clock.now)
        val fresh = RelayLab(lab.scenario)
        assertEquals(0, fresh.count)
        assertEquals("", fresh.actual)
        assertEquals(3, fresh.phones.values.map { it.engine }.distinct().size)
        assertTrue(fresh.phones.values.all { it.clock.now == 0L && it.deliveries == 0 })
        assertEquals("Forwarded", fresh.step()?.outcome)
    }

    @Test fun everySelectableLimitTerminates() {
        for (scenario in Scenario.entries) for (limit in 0..5) {
            val lab = RelayLab(scenario, limit)
            repeat(5) { lab.step() }
            assertEquals("PASS", lab.result)
        }
    }
}
