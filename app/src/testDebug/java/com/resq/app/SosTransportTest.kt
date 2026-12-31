package com.resq.app

import com.resq.app.ble.BleConstants
import com.resq.engine.*
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class SosTransportTest {
    private var id = 0
    private val model = SosTransport(ManualClock()) { ++id }
    private val uuid = BleConstants.TEST_UUID
    private val frame = SosFrame.create(42)

    @Test fun budgetAndExtraction() {
        assertEquals(31, 18 + frame.size)
        assertEquals(42, SosFrame.extract(uuid, frame)?.messageId)
        assertNull(SosFrame.extract(null, null))
        assertNull(SosFrame.extract(uuid, null))
        assertNull(SosFrame.extract(UUID(0, 0), frame))
    }

    @Test fun malformedCannotBlockDelivery() {
        val token = model.begin(true)!!
        val bad = listOf(byteArrayOf(), frame.copyOf(12), frame.copyOf(14),
            frame.clone().apply { this[0] = 99 },
            frame.clone().apply { this[lastIndex] = (last().toInt() xor 1).toByte() })
        bad.forEach { model.accept(token, uuid, it, -60, "now") }
        assertEquals(bad.size, model.invalid)
        assertNull(model.received)
        model.accept(token, uuid, frame, -60, "now")
        assertEquals(1, model.delivered)
    }

    @Test fun retransmissionAndOrigin() {
        val first = model.begin(false)!!
        val original = model.payload
        model.stop(first)
        model.stop(model.begin(false, true)!!)
        assertArrayEquals(original, model.payload)
        assertEquals(1, model.originated)
        model.stop(model.begin(false)!!)
        assertFalse(original.contentEquals(model.payload))
        model.accept(model.begin(true)!!, uuid, original, -50, "now")
        assertEquals(1, model.duplicates)
        assertNull(model.received)
    }

    @Test fun eligibleWithoutTransmission() {
        val token = model.begin(true)!!
        listOf(frame, frame, SosFrame.create(43)).forEach { model.accept(token, uuid, it, -70, "now") }
        assertEquals(2, model.delivered)
        assertEquals(1, model.duplicates)
        assertTrue(model.received!!.eligible)
        assertNull(model.payload)
        assertEquals(Mode.RECEIVING, model.mode)
    }

    @Test fun failedStartsAndBluetoothShutdown() {
        val tx = model.begin(false)!!
        assertNull(model.begin(true))
        model.stop(tx, failed = true)
        model.stop(tx, failed = true)
        val scan = model.begin(true)!!
        model.stop(scan, failed = true)
        assertEquals(1, model.txFailures)
        assertEquals(1, model.rxFailures)
        val active = model.begin(false)!!
        model.started(tx)
        assertEquals(Mode.STARTING, model.mode)
        model.started(active)
        assertEquals(Mode.ADVERTISING, model.mode)
        model.stop(active)
        model.started(active)
        assertNull(model.accept(scan, uuid, frame, -80, "now"))
        assertEquals(Mode.IDLE, model.mode)
    }

    @Test fun onlyLocalDeliveriesReachStorage() {
        val token = model.begin(true)!!
        val saved = mutableListOf<ByteArray>()
        fun offer(data: ByteArray, service: UUID = uuid) {
            model.accept(token, service, data, -60, "now") { saved.add(it) }
        }
        offer(frame, UUID(0, 0))
        offer(byteArrayOf())
        offer(frame.clone().apply { this[lastIndex] = (last().toInt() xor 1).toByte() })
        assertTrue(saved.isEmpty())
        offer(frame)
        offer(frame)
        val limit = PacketCodec().encode(
            Packet(PacketCodec.VERSION, PacketType.SOS, 43, RelayConfig().hopLimit, SosCategory.OTHER, 1, 0)
        )
        offer(limit)
        model.stop(token)
        offer(SosFrame.create(44))
        assertEquals(2, saved.size)
        assertArrayEquals(frame, saved.first())
        assertNotSame(frame, saved.first())
        assertArrayEquals(limit, saved.last())
        assertFalse(model.received!!.eligible)
    }
}
