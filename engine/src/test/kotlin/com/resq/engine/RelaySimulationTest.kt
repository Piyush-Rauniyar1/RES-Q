package com.resq.engine

import org.junit.Assert.*
import org.junit.Test

class RelaySimulationTest {
    private class Device(config: RelayConfig) {
        val clock = ManualClock()
        val engine = RelayEngine(clock, config)
    }

    private data class Event(val target: Char, val bytes: ByteArray)

    // Each edge names its sender then receiver. Trace includes every reception.
    private fun simulate(edges: String, ids: List<Int> = listOf(1), config: RelayConfig = RelayConfig()): String {
        val routes = edges.split(" ").groupBy({ it.first() }, { it.last() })
        val devices = edges.filter(Char::isLetter).toSet().associateWith { Device(config) }
        val queue = ArrayDeque<Event>()
        fun broadcast(sender: Char, bytes: ByteArray) {
            for (target in routes[sender].orEmpty()) queue.addLast(Event(target, bytes.copyOf()))
        }

        for (id in ids) {
            val packet = Packet(PacketCodec.VERSION, PacketType.SOS, id, 0, SosCategory.TRAPPED, 1, 0)
            val bytes = PacketCodec().encode(packet)
            assertTrue(devices.getValue('A').engine.registerOrigin(bytes))
            broadcast('A', bytes)
        }

        val trace = mutableListOf<String>()
        while (queue.isNotEmpty()) {
            check(trace.size < 100) { "Event limit exceeded: $trace" }
            val (target, bytes) = queue.removeFirst()
            val device = devices.getValue(target)
            device.clock.advance(1)
            val decision = device.engine.receive(bytes)
            val outcome = when (decision) {
                is RelayDecision.Forward -> {
                    broadcast(target, decision.bytes)
                    "forward"
                }
                is RelayDecision.HopLimitReached -> "limit"
                RelayDecision.Duplicate -> "duplicate"
                is RelayDecision.Invalid -> error("Invalid frame: ${decision.reason}")
            }
            val delivery = decision.local?.let { "${it.messageId}@${it.hopCount}" } ?: "-"
            trace.add("$target $outcome $delivery")
        }
        return trace.joinToString(", ")
    }

    @Test fun line() {
        assertEquals("B forward 1@0, C forward 1@1", simulate("AB BC"))
    }

    @Test fun returnToRelay() {
        assertEquals("B forward 1@0, C forward 1@1, B duplicate -", simulate("AB BC CB"))
    }

    @Test fun circle() {
        assertEquals("B forward 1@0, C forward 1@1, A duplicate -", simulate("AB BC CA"))
    }

    @Test fun stopAtD() {
        assertEquals("B forward 1@0, C forward 1@1, D limit 1@2",
            simulate("AB BC CD DE", config = RelayConfig(hopLimit = 2)))
    }

    @Test fun independentMessages() {
        assertEquals("B forward 1@0, B forward 2@0, C forward 1@1, C forward 2@1",
            simulate("AB BC", listOf(1, 2)))
    }

    @Test fun convergingPaths() {
        assertEquals("B forward 1@0, C forward 1@0, D forward 1@1, D duplicate -, E forward 1@2",
            simulate("AB AC BD CD DE"))
    }
}
