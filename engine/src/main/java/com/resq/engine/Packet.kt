package com.resq.engine

/** Message types carried in byte 1 of the packet (TRD section 11.1). */
object PacketType {
    const val SOS = 0x01
    const val SOS_LOC = 0x02
    const val RESOLVED = 0x03
    const val ECHO_REQ = 0x7E // debug builds only
    const val ECHO_REP = 0x7F // debug builds only
}

/** Reason carried in byte 7 of a RESOLVED packet. */
object ResolveReason {
    const val CANCELLED = 1
    const val FOUND = 2
}

/** SOS categories carried in byte 7 of an SOS packet. */
object SosCategory {
    const val TRAPPED = 1
    const val INJURED = 2
    const val NEED_WATER = 3
    const val NEED_FOOD = 4
    const val OTHER = 5
}

/**
 * A decoded RESQ packet (TRD section 11.2).
 * latE5 and lonE5 are degrees multiplied by 100,000 (about 1 m per unit) and are
 * only present when type is SOS_LOC.
 */
data class Packet(
    val version: Int,
    val type: Int,
    val messageId: Int,
    val hopCount: Int,
    val categoryOrReason: Int,
    val people: Int,
    val ageMinutes: Int,
    val latE5: Int? = null,
    val lonE5: Int? = null,
)
