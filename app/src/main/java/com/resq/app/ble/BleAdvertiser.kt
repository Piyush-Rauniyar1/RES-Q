/*
 * What it does: Starts and stops BLE advertising with the RESQ test UUID.
 *   Keeps the payload under 31 bytes by omitting the device name from the main
 *   payload (a 128-bit UUID already takes 18 bytes).
 * Why RESQ needs it: Advertising is how a phone announces itself to nearby
 *   RESQ peers without needing a network connection.
 * How to test it: Start advertising on Phone A, run BleScanner on Phone B, and
 *   confirm Phone A's MAC appears in Phone B's device list within a few seconds.
 */
package com.resq.app.ble

import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.os.ParcelUuid
import android.util.Log

class BleAdvertiser(private val context: Context) {

    private val tag = "BleAdvertiser"
    private var advertiseCallback: AdvertiseCallback? = null

    fun startAdvertising(onEvent: (String) -> Unit) {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val advertiser = manager?.adapter?.bluetoothLeAdvertiser
        if (advertiser == null) {
            onEvent("Advertiser not available on this device")
            return
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(false)
            .build()

        // Keep payload under 31 bytes: UUID only (18 bytes), no device name.
        val data = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(BleConstants.TEST_UUID))
            .setIncludeDeviceName(false)
            .build()

        advertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                if (advertiseCallback !== this) return
                onEvent("Advertising started")
            }

            override fun onStartFailure(errorCode: Int) {
                if (advertiseCallback !== this) return
                advertiseCallback = null
                val reason = when (errorCode) {
                    ADVERTISE_FAILED_ALREADY_STARTED -> "Already started"
                    ADVERTISE_FAILED_DATA_TOO_LARGE -> "Data too large (>31 bytes)"
                    ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "Feature unsupported on this hardware"
                    ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal error"
                    ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Too many concurrent advertisers"
                    else -> "Unknown error $errorCode"
                }
                Log.e(tag, "Advertising failed: $reason")
                onEvent("Advertising failed: $reason")
            }
        }

        try {
            advertiser.startAdvertising(settings, data, advertiseCallback!!)
        } catch (error: SecurityException) {
            advertiseCallback = null
            onEvent("Advertising permission denied")
        }
    }

    fun stopAdvertising(onEvent: (String) -> Unit) {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val advertiser = manager?.adapter?.bluetoothLeAdvertiser
        val cb = advertiseCallback
        if (advertiser != null && cb != null) {
            advertiseCallback = null
            try {
                advertiser.stopAdvertising(cb)
                onEvent("Advertising stopped")
            } catch (error: SecurityException) {
                onEvent("Permission revoked • unable to confirm advertiser stop")
            }
        }
    }

    val isAdvertising: Boolean get() = advertiseCallback != null
}
