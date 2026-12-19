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
) {
    /**
     * Rough distance estimate in metres using the log-distance path-loss model.
     * txPower = -59 dBm (typical BLE signal at 1 m), n = 2.0 (open space).
     * Accuracy: ±2–5 m indoors. Use as a guide, not GPS precision.
     */
    val distanceMetres: Double
        get() {
            val txPower = -59
            val n = 2.0
            return Math.pow(10.0, (txPower - rssi) / (10.0 * n))
        }

    val distanceLabel: String
        get() {
            val d = distanceMetres
            return when {
                d < 1.0  -> "< 1 m"
                d < 10.0 -> "%.1f m".format(d)
                else     -> "%.0f m".format(d)
            }
        }
}
