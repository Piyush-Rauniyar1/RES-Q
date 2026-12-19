package com.resq.engine

class RelayEngine(clock: Clock, private val config: RelayConfig = RelayConfig()) {
    private val codec = PacketCodec(config.maxActiveAgeMinutes)
    private val seen = SeenCache(clock, config)

    init {
        require(config.hopLimit in 0..UByte.MAX_VALUE.toInt())
        require(config.maxActiveAgeMinutes >= 0)
    }

    /** Call before initial transmission. Only a fresh valid origin returns true. */
    fun registerOrigin(bytes: ByteArray): Boolean {
        val packet = (codec.decode(bytes) as? DecodeResult.Ok)?.packet ?: return false
        return packet.hopCount == 0 && remember(packet)
    }

    fun receive(bytes: ByteArray): RelayDecision {
        val packet = when (val decoded = codec.decode(bytes)) {
            is DecodeResult.Rejected -> return RelayDecision.Invalid(decoded.reason)
            is DecodeResult.Ok -> decoded.packet
        }
        if (!remember(packet)) return RelayDecision.Duplicate
        if (packet.hopCount >= config.hopLimit) return RelayDecision.HopLimitReached(packet)

        val outgoing = packet.copy(hopCount = packet.hopCount + 1)
        return RelayDecision.Forward(packet, codec.encode(outgoing))
    }

    private fun remember(packet: Packet) =
        seen.recordIfNew(packet.messageId, resolved = packet.type == PacketType.RESOLVED)
}
