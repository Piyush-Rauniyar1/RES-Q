package com.resq.engine

/** One advertisement heard by the scanner. */
class Received(
    val bytes: ByteArray,
    val rssi: Int,
    val sourceId: String,
    val timeMs: Long,
)

fun interface PacketListener {
    fun onPacket(received: Received)
}

/**
 * The radio as the engine sees it. The Android app implements this with the BLE APIs;
 * tests implement it with a fake. A callback is used instead of a stream so the engine
 * needs no coroutines library.
 */
interface Transport {
    fun advertise(packet: ByteArray)
    fun stopAdvertising()
    fun setListener(listener: PacketListener?)
}
