package com.resq.engine

import org.junit.Assert.*
import org.junit.Test

class RelayEngineTest {
    private val codec = PacketCodec()
    private val engine = RelayEngine(ManualClock(), RelayConfig(hopLimit = 2, maxActiveAgeMinutes = 8))
    private val sos = Packet(PacketCodec.VERSION, PacketType.SOS, -1, 0, SosCategory.INJURED, 3, 8)
    private val located = sos.copy(type = PacketType.SOS_LOC, latE5 = -123, lonE5 = 456)
    private val resolved = sos.copy(type = PacketType.RESOLVED, categoryOrReason = ResolveReason.FOUND, people = 0)

    private fun receive(packet: Packet) = engine.receive(codec.encode(packet))

    @Test fun lastForwardPreservesFieldsAndRegeneratesCrc() {
        val input = located.copy(hopCount = 1)
        val result = receive(input) as RelayDecision.Forward
        assertEquals(input, result.local)
        assertEquals(DecodeResult.Ok(input.copy(hopCount = 2)), codec.decode(result.bytes))
        assertSame(RelayDecision.Duplicate, receive(sos))
    }

    @Test fun limitAndBeyondDeliverOnce() {
        for (hop in listOf(2, 3, 255)) {
            val packet = sos.copy(messageId = hop, hopCount = hop)
            assertEquals(RelayDecision.HopLimitReached(packet), receive(packet))
            assertNull(receive(packet).local)
        }
    }

    @Test fun invalidFramesCannotReserveId() {
        val bad = codec.encode(sos)
        bad[bad.lastIndex] = (bad.last().toInt() xor 1).toByte()
        assertFalse(engine.registerOrigin(bad))
        assertEquals(RelayDecision.Invalid(RejectReason.BAD_CRC), engine.receive(bad))
        assertEquals(RelayDecision.Invalid(RejectReason.TOO_OLD), receive(sos.copy(ageMinutes = 9)))
        assertEquals(RelayDecision.Invalid(RejectReason.BAD_LENGTH), engine.receive(byteArrayOf()))
        assertTrue(receive(sos) is RelayDecision.Forward)
    }

    @Test fun originRejectsReturnsButAllowsResolution() {
        assertFalse(engine.registerOrigin(codec.encode(sos.copy(hopCount = 1))))
        assertTrue(engine.registerOrigin(codec.encode(sos)))
        assertSame(RelayDecision.Duplicate, receive(sos.copy(hopCount = 1)))
        val result = receive(resolved) as RelayDecision.Forward
        assertEquals(DecodeResult.Ok(resolved.copy(hopCount = 1)), codec.decode(result.bytes))
        assertSame(RelayDecision.Duplicate, receive(resolved))
    }

    @Test fun zeroLimitAndByteBounds() {
        val local = RelayEngine(ManualClock(), RelayConfig(hopLimit = 0))
        assertEquals(RelayDecision.HopLimitReached(sos), local.receive(codec.encode(sos)))
        assertThrows(IllegalArgumentException::class.java) {
            RelayEngine(ManualClock(), RelayConfig(hopLimit = 256))
        }
    }
}
