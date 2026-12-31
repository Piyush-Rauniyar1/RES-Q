package com.resq.app

import com.resq.app.ble.BleConstants
import com.resq.engine.*
import java.util.UUID
import kotlin.random.Random

object SosFrame {
    const val MAX_BYTES = 31 - 2 - 16
    private val codec = PacketCodec(RelayConfig().maxActiveAgeMinutes)

    fun create(id: Int) = codec.encode(
        Packet(PacketCodec.VERSION, PacketType.SOS, id, 0, SosCategory.OTHER, 1, 0)
    ).also { require(it.size == MAX_BYTES) }

    fun extract(uuid: UUID?, bytes: ByteArray?): Packet? {
        if (uuid != BleConstants.TEST_UUID || bytes == null || bytes.size != MAX_BYTES) return null
        return (codec.decode(bytes) as? DecodeResult.Ok)?.packet?.takeIf { it.type == PacketType.SOS }
    }
}

enum class Mode { IDLE, STARTING, ADVERTISING, RECEIVING }

data class Reception(val packet: Packet, val rssi: Int, val time: String, val eligible: Boolean)

/** Main-thread session owner. Only the radio adapter can start a transmission. */
class SosTransport(clock: Clock, private val nextId: () -> Int = { Random.nextInt() }) {
    private val engine = RelayEngine(clock)
    private var last: ByteArray? = null
    val payload get() = last?.copyOf()
    var mode = Mode.IDLE
        private set
    var session = 0L
        private set
    var originated = 0
        private set
    var delivered = 0
        private set
    var duplicates = 0
        private set
    var invalid = 0
        private set
    var txFailures = 0
        private set
    var rxFailures = 0
        private set
    var received: Reception? = null
        private set

    fun begin(receive: Boolean, repeatLast: Boolean = false): Long? {
        if (mode != Mode.IDLE) return null
        if (!receive) {
            if (repeatLast) {
                // Refresh origin protection if the entry expired between attempts.
                engine.registerOrigin(last ?: return null)
            } else {
                val fresh = generateSequence { SosFrame.create(nextId()) }.take(16)
                    .firstOrNull { !it.contentEquals(last) && engine.registerOrigin(it) } ?: return null
                last = fresh
                originated++
            }
        }
        mode = if (receive) Mode.RECEIVING else Mode.STARTING
        return ++session
    }

    fun started(token: Long) {
        if (token == session && mode == Mode.STARTING) mode = Mode.ADVERTISING
    }

    fun stop(token: Long, failed: Boolean = false) {
        if (session != token || mode == Mode.IDLE) return
        if (failed) {
            if (mode == Mode.RECEIVING) rxFailures++ else txFailures++
        }
        mode = Mode.IDLE
        session++
    }

    fun accept(
        token: Long,
        uuid: UUID?,
        bytes: ByteArray?,
        rssi: Int,
        time: String,
        onDelivered: (ByteArray) -> Unit = {},
    ): String? {
        if (session != token || mode != Mode.RECEIVING) return null
        if (uuid != BleConstants.TEST_UUID) return null
        if (bytes == null || SosFrame.extract(uuid, bytes) == null) {
            invalid++
            return "Invalid compact SOS or CRC"
        }
        val decision = engine.receive(bytes)
        when (decision) {
            RelayDecision.Duplicate -> {
                duplicates++
                return "Duplicate suppressed"
            }
            is RelayDecision.Invalid -> {
                invalid++
                return "Rejected ${decision.reason}"
            }
            else -> {
                val packet = requireNotNull(decision.local)
                received = Reception(packet, rssi, time, decision is RelayDecision.Forward)
                delivered++
                onDelivered(bytes.copyOf())
                return "Delivered SOS ${packet.messageId} • CRC valid"
            }
        }
    }
}
