/*
 * What it does: Represents a single discovered BLE peer with its MAC address,
 *   optional name, signal strength, and when it was last seen.
 * Why RESQ needs it: The UI needs to show each discovered phone separately;
 *   RSSI gives a rough proximity signal for emergency use.
 * How to test it: Create two BleDevice instances with the same address — only
 *   one should appear in the device list (deduplication by address).
 */
package com.resq.app.ble

data class BleDevice(
    val address: String,
    val name: String?,
    val rssi: Int,
    val lastSeenMs: Long,
    val isStale: Boolean = false
)
