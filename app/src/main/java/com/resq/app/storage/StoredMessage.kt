package com.resq.app.storage

import com.resq.engine.DecodeResult
import com.resq.engine.PacketCodec
import com.resq.engine.PacketType
import com.resq.engine.RelayConfig

data class StoredMessage(
    val messageId: Int,
    val messageType: Int,
    val hopCount: Int,
    val receivedAtMs: Long,
) {
    val isResolution: Boolean get() = messageType == PacketType.RESOLVED

    internal companion object {
        private val codec = PacketCodec(RelayConfig().maxActiveAgeMinutes)

        fun decode(frame: ByteArray, receivedAtMs: Long): StoredMessage? {
            if (receivedAtMs < 0) return null
            val packet = (codec.decode(frame) as? DecodeResult.Ok)?.packet ?: return null
            return StoredMessage(packet.messageId, packet.type, packet.hopCount, receivedAtMs)
        }
    }
}
