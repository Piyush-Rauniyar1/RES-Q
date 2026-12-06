package com.resq.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Why a received packet was rejected (TRD section 11.4). */
enum class RejectReason {
    BAD_LENGTH,
    BAD_VERSION,
    BAD_TYPE,
    LENGTH_TYPE_MISMATCH,
    BAD_CATEGORY,
    BAD_PEOPLE,
    TOO_OLD,
    BAD_COORDS,
    BAD_CRC,
}

sealed interface DecodeResult {
    data class Ok(val packet: Packet) : DecodeResult
    data class Rejected(val reason: RejectReason) : DecodeResult
}

/**
 * Encodes and decodes the 13-byte (21 with location) RESQ packet.
 * decode never throws: it returns Ok or Rejected(reason).
 *
 * @param maxActiveAgeMinutes packets older than this are rejected (initial value 6 h).
 * @param allowDebugTypes true only in debug builds, to accept the echo packet types.
 */
class PacketCodec(
    private val maxActiveAgeMinutes: Int = 360,
    private val allowDebugTypes: Boolean = false,
) {
    companion object {
        const val VERSION = 0x01
        const val LEN_BASE = 13
        const val LEN_WITH_LOCATION = 21
        private const val MAX_LAT_E5 = 9_000_000
        private const val MAX_LON_E5 = 18_000_000
    }

    fun encode(p: Packet): ByteArray {
        val withLocation = p.type == PacketType.SOS_LOC
        val size = if (withLocation) LEN_WITH_LOCATION else LEN_BASE
        val buf = ByteBuffer.allocate(size).order(ByteOrder.BIG_ENDIAN)
        buf.put(p.version.toByte())
        buf.put(p.type.toByte())
        buf.putInt(p.messageId)
        buf.put(p.hopCount.toByte())
        buf.put(p.categoryOrReason.toByte())
        buf.put(p.people.toByte())
        buf.putShort(p.ageMinutes.toShort())
        if (withLocation) {
            buf.putInt(p.latE5 ?: 0)
            buf.putInt(p.lonE5 ?: 0)
        }
        val crc = Crc16.ccittFalse(buf.array(), 0, size - 2)
        buf.putShort(crc.toShort())
        return buf.array()
    }

    fun decode(bytes: ByteArray): DecodeResult {
        val n = bytes.size
        if (n != LEN_BASE && n != LEN_WITH_LOCATION) return reject(RejectReason.BAD_LENGTH)

        val version = bytes[0].toInt() and 0xFF
        if (version != VERSION) return reject(RejectReason.BAD_VERSION)

        val type = bytes[1].toInt() and 0xFF
        val isEcho = type == PacketType.ECHO_REQ || type == PacketType.ECHO_REP
        val known = type == PacketType.SOS || type == PacketType.SOS_LOC ||
            type == PacketType.RESOLVED || (allowDebugTypes && isEcho)
        if (!known) return reject(RejectReason.BAD_TYPE)

        val expectedLength = if (type == PacketType.SOS_LOC) LEN_WITH_LOCATION else LEN_BASE
        if (n != expectedLength) return reject(RejectReason.LENGTH_TYPE_MISMATCH)

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        buf.position(2)
        val messageId = buf.getInt()
        val hopCount = buf.get().toInt() and 0xFF
        val categoryOrReason = buf.get().toInt() and 0xFF
        val people = buf.get().toInt() and 0xFF
        val ageMinutes = buf.getShort().toInt() and 0xFFFF
        var latE5: Int? = null
        var lonE5: Int? = null
        if (type == PacketType.SOS_LOC) {
            latE5 = buf.getInt()
            lonE5 = buf.getInt()
        }
        val storedCrc = buf.getShort().toInt() and 0xFFFF

        when (type) {
            PacketType.SOS, PacketType.SOS_LOC -> {
                if (categoryOrReason !in 1..5) return reject(RejectReason.BAD_CATEGORY)
                if (people !in 1..99) return reject(RejectReason.BAD_PEOPLE)
            }
            PacketType.RESOLVED -> {
                if (categoryOrReason !in 1..2) return reject(RejectReason.BAD_CATEGORY)
                if (people != 0) return reject(RejectReason.BAD_PEOPLE)
            }
            else -> Unit // echo packets: no field checks
        }
        if (ageMinutes > maxActiveAgeMinutes) return reject(RejectReason.TOO_OLD)
        if (latE5 != null && lonE5 != null) {
            if (latE5 !in -MAX_LAT_E5..MAX_LAT_E5 || lonE5 !in -MAX_LON_E5..MAX_LON_E5) {
                return reject(RejectReason.BAD_COORDS)
            }
        }
        if (storedCrc != Crc16.ccittFalse(bytes, 0, n - 2)) return reject(RejectReason.BAD_CRC)

        return DecodeResult.Ok(
            Packet(version, type, messageId, hopCount, categoryOrReason, people, ageMinutes, latE5, lonE5)
        )
    }

    private fun reject(reason: RejectReason): DecodeResult = DecodeResult.Rejected(reason)
}
