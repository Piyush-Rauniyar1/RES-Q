package com.resq.engine

import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PacketCodecTest {
    private val codec = PacketCodec()

    // Golden packets computed independently (CRC-16/CCITT-FALSE), message ID 0x7A3F19C2.
    private val sosHex = "01017A3F19C20001020000894D"
    private val locHex = "01027A3F19C20001020000002A3BB800853A40BCA9"
    private val resolvedHex = "01037A3F19C2010200002FDDA7"

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private val sos = Packet(1, PacketType.SOS, 0x7A3F19C2, 0, SosCategory.TRAPPED, 2, 0)
    private val sosLoc = Packet(1, PacketType.SOS_LOC, 0x7A3F19C2, 0, SosCategory.TRAPPED, 2, 0, 2_767_800, 8_731_200)
    private val resolved = Packet(1, PacketType.RESOLVED, 0x7A3F19C2, 1, ResolveReason.FOUND, 0, 47)

    private fun rejected(bytes: ByteArray, c: PacketCodec = codec): RejectReason? =
        (c.decode(bytes) as? DecodeResult.Rejected)?.reason

    // ---- encode and decode: golden vectors ----

    @Test
    fun encodesSosToGoldenBytes() {
        val bytes = codec.encode(sos)
        assertEquals(13, bytes.size)
        assertArrayEquals(hex(sosHex), bytes)
    }

    @Test
    fun encodesSosWithLocationToGoldenBytes() {
        val bytes = codec.encode(sosLoc)
        assertEquals(21, bytes.size)
        assertArrayEquals(hex(locHex), bytes)
    }

    @Test
    fun encodesResolvedToGoldenBytes() {
        assertArrayEquals(hex(resolvedHex), codec.encode(resolved))
    }

    @Test
    fun decodesGoldenBytes() {
        assertEquals(DecodeResult.Ok(sos), codec.decode(hex(sosHex)))
        assertEquals(DecodeResult.Ok(sosLoc), codec.decode(hex(locHex)))
        assertEquals(DecodeResult.Ok(resolved), codec.decode(hex(resolvedHex)))
    }

    @Test
    fun roundTripKeepsExtremeValues() {
        val p = Packet(1, PacketType.SOS, -1, 255, SosCategory.OTHER, 99, 360)
        assertEquals(DecodeResult.Ok(p), codec.decode(codec.encode(p)))
        val q = Packet(1, PacketType.SOS_LOC, Int.MIN_VALUE, 0, SosCategory.INJURED, 1, 0, -9_000_000, -18_000_000)
        assertEquals(DecodeResult.Ok(q), codec.decode(codec.encode(q)))
    }

    // ---- validation rules, in order (TRD 11.4) ----

    @Test
    fun rejectsBadLength() {
        assertEquals(RejectReason.BAD_LENGTH, rejected(ByteArray(0)))
        assertEquals(RejectReason.BAD_LENGTH, rejected(hex(sosHex).copyOf(12)))
        assertEquals(RejectReason.BAD_LENGTH, rejected(hex(sosHex).copyOf(14)))
    }

    @Test
    fun rejectsBadVersion() {
        val b = hex(sosHex); b[0] = 2
        assertEquals(RejectReason.BAD_VERSION, rejected(b))
    }

    @Test
    fun rejectsUnknownType() {
        val b = hex(sosHex); b[1] = 0x04
        assertEquals(RejectReason.BAD_TYPE, rejected(b))
    }

    @Test
    fun echoTypesAreRejectedUnlessDebugTypesAreAllowed() {
        val echo = codec.encode(Packet(1, PacketType.ECHO_REQ, 5, 0, 0, 0, 0))
        assertEquals(RejectReason.BAD_TYPE, rejected(echo))
        val debugCodec = PacketCodec(allowDebugTypes = true)
        assertTrue(debugCodec.decode(echo) is DecodeResult.Ok)
    }

    @Test
    fun rejectsLengthThatDoesNotMatchType() {
        val locTypeShort = hex(sosHex); locTypeShort[1] = 0x02          // SOS_LOC type but 13 bytes
        assertEquals(RejectReason.LENGTH_TYPE_MISMATCH, rejected(locTypeShort))
        val sosTypeLong = hex(locHex); sosTypeLong[1] = 0x01            // SOS type but 21 bytes
        assertEquals(RejectReason.LENGTH_TYPE_MISMATCH, rejected(sosTypeLong))
    }

    @Test
    fun rejectsBadCategoryAndPeople() {
        val badCat = codec.encode(sos.copy(categoryOrReason = 0))
        assertEquals(RejectReason.BAD_CATEGORY, rejected(badCat))
        assertEquals(RejectReason.BAD_CATEGORY, rejected(codec.encode(sos.copy(categoryOrReason = 6))))
        assertEquals(RejectReason.BAD_PEOPLE, rejected(codec.encode(sos.copy(people = 0))))
        assertEquals(RejectReason.BAD_PEOPLE, rejected(codec.encode(sos.copy(people = 100))))
        assertEquals(RejectReason.BAD_CATEGORY, rejected(codec.encode(resolved.copy(categoryOrReason = 3))))
        assertEquals(RejectReason.BAD_PEOPLE, rejected(codec.encode(resolved.copy(people = 1))))
    }

    @Test
    fun rejectsPacketsOlderThanTheMaximumActiveAge() {
        assertTrue(codec.decode(codec.encode(sos.copy(ageMinutes = 360))) is DecodeResult.Ok)
        assertEquals(RejectReason.TOO_OLD, rejected(codec.encode(sos.copy(ageMinutes = 361))))
    }

    @Test
    fun rejectsCoordinatesOutOfRange() {
        assertEquals(RejectReason.BAD_COORDS, rejected(codec.encode(sosLoc.copy(latE5 = 9_000_001))))
        assertEquals(RejectReason.BAD_COORDS, rejected(codec.encode(sosLoc.copy(lonE5 = -18_000_001))))
    }

    @Test
    fun rejectsBadCrc() {
        val b = hex(sosHex); b[12] = (b[12].toInt() xor 0x01).toByte()
        assertEquals(RejectReason.BAD_CRC, rejected(b))
    }

    @Test
    fun everySingleBitFlipIsRejected() {
        // CRC-16 detects all single-bit errors, so no flipped packet may be accepted.
        for (hexString in listOf(sosHex, locHex, resolvedHex)) {
            val original = hex(hexString)
            for (i in original.indices) for (bit in 0..7) {
                val flipped = original.copyOf()
                flipped[i] = (flipped[i].toInt() xor (1 shl bit)).toByte()
                assertTrue("flip byte $i bit $bit was accepted", codec.decode(flipped) !is DecodeResult.Ok)
            }
        }
    }

    // ---- property checks ----

    @Test
    fun randomValidPacketsRoundTrip() {
        val rnd = Random(1234)
        repeat(5_000) {
            val withLoc = rnd.nextBoolean()
            val isResolved = !withLoc && rnd.nextBoolean()
            val p = when {
                isResolved -> Packet(1, PacketType.RESOLVED, rnd.nextInt(), rnd.nextInt(0, 256),
                    rnd.nextInt(1, 3), 0, rnd.nextInt(0, 361))
                withLoc -> Packet(1, PacketType.SOS_LOC, rnd.nextInt(), rnd.nextInt(0, 256),
                    rnd.nextInt(1, 6), rnd.nextInt(1, 100), rnd.nextInt(0, 361),
                    rnd.nextInt(-9_000_000, 9_000_001), rnd.nextInt(-18_000_000, 18_000_001))
                else -> Packet(1, PacketType.SOS, rnd.nextInt(), rnd.nextInt(0, 256),
                    rnd.nextInt(1, 6), rnd.nextInt(1, 100), rnd.nextInt(0, 361))
            }
            assertEquals(DecodeResult.Ok(p), codec.decode(codec.encode(p)))
        }
    }

    @Test
    fun decodeNeverThrowsOnRandomBytes() {
        // Fuzz: 100,000 random inputs of length 0 to 40. Decode must not throw, and any
        // accepted input must re-encode to exactly the same bytes.
        val rnd = Random(42)
        val debugCodec = PacketCodec(allowDebugTypes = true)
        repeat(100_000) {
            val bytes = rnd.nextBytes(rnd.nextInt(0, 41))
            for (c in listOf(codec, debugCodec)) {
                val result = c.decode(bytes)
                if (result is DecodeResult.Ok) assertArrayEquals(bytes, c.encode(result.packet))
            }
        }
    }

    @Test
    fun decodeNeverThrowsOnMutatedValidPackets() {
        val rnd = Random(7)
        val seeds = listOf(hex(sosHex), hex(locHex), hex(resolvedHex))
        repeat(50_000) {
            val b = seeds[rnd.nextInt(seeds.size)].copyOf()
            repeat(rnd.nextInt(1, 4)) { b[rnd.nextInt(b.size)] = rnd.nextInt(256).toByte() }
            codec.decode(b)
        }
    }
}
