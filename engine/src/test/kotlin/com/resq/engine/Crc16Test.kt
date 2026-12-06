package com.resq.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class Crc16Test {
    @Test
    fun standardCheckValue() {
        // Published check value for CRC-16/CCITT-FALSE over the ASCII string "123456789".
        val crc = Crc16.ccittFalse("123456789".toByteArray(Charsets.US_ASCII))
        assertEquals(0x29B1, crc)
    }

    @Test
    fun emptyInputGivesInitialValue() {
        assertEquals(0xFFFF, Crc16.ccittFalse(ByteArray(0)))
    }

    @Test
    fun offsetAndLengthSelectASubRange() {
        val data = "xx123456789yy".toByteArray(Charsets.US_ASCII)
        assertEquals(0x29B1, Crc16.ccittFalse(data, 2, 9))
    }
}
