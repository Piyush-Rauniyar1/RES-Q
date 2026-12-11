/*
 * What it does: Defines the fixed 128-bit UUID that identifies RESQ BLE peers,
 *   plus the stale-device timeout.
 * Why RESQ needs it: Every scan filter and advertise payload must reference the
 *   same UUID so only RESQ devices see each other.
 * How to test it: Search for TEST_UUID in BleAdvertiser and BleScanner — both
 *   must reference this file, never hardcode a UUID string.
 */
package com.resq.app.ble

import java.util.UUID

object BleConstants {
    /** Fixed RESQ test service UUID. All peers advertise and scan for this. */
    val TEST_UUID: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")

    /** Devices not seen for this many milliseconds are marked stale. */
    const val STALE_TIMEOUT_MS: Long = 30_000L
}
