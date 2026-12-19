/*
 * What it does: Scans for BLE devices that advertise the RESQ test UUID,
 *   delivering results via a callback. The UUID filter means only RESQ phones
 *   are reported, not every BLE device nearby.
 * Why RESQ needs it: Scanning is how a phone finds other RESQ peers without
 *   relying on a central server or GPS.
 * How to test it: Advertise on Phone A and scan on Phone B; Phone A's address
 *   should appear in onDeviceFound within a few seconds.
 */
package com.resq.app.ble

import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log

class BleScanner(private val context: Context) {

    private val tag = "BleScanner"
    private var scanCallback: ScanCallback? = null

    fun startScanning(
        onDeviceFound: (address: String, name: String?, rssi: Int) -> Unit,
        onEvent: (String) -> Unit
    ) {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val scanner = manager?.adapter?.bluetoothLeScanner
        if (scanner == null) {
            onEvent("Scanner not available")
            return
        }

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BleConstants.TEST_UUID))
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (scanCallback !== this) return
                try {
                    val device = result.device
                    onDeviceFound(device.address, device.name, result.rssi)
                } catch (error: SecurityException) {
                    onEvent("Device access permission revoked")
                    stopScanning(onEvent)
                }
            }

            override fun onBatchScanResults(results: List<ScanResult>) {
                results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
            }

            override fun onScanFailed(errorCode: Int) {
                if (scanCallback !== this) return
                scanCallback = null
                val reason = when (errorCode) {
                    SCAN_FAILED_ALREADY_STARTED -> "Already started"
                    SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "App registration failed"
                    SCAN_FAILED_FEATURE_UNSUPPORTED -> "Feature unsupported"
                    SCAN_FAILED_INTERNAL_ERROR -> "Internal error"
                    else -> "Unknown error $errorCode"
                }
                Log.e(tag, "Scan failed: $reason")
                onEvent("Scan failed: $reason")
            }
        }

        try {
            scanner.startScan(listOf(filter), settings, scanCallback!!)
            onEvent("Scanning started (UUID filter active)")
        } catch (error: SecurityException) {
            scanCallback = null
            onEvent("Scan permission denied")
        }
    }

    fun stopScanning(onEvent: (String) -> Unit) {
        val cb = scanCallback ?: return
        scanCallback = null
        try {
            val manager = context.getSystemService(BluetoothManager::class.java)
            manager?.adapter?.bluetoothLeScanner?.stopScan(cb)
            onEvent("Scanning stopped")
        } catch (error: SecurityException) {
            onEvent("Permission revoked • unable to confirm scan stop")
        }
    }

    val isScanning: Boolean get() = scanCallback != null
}
