/*
 * What it does: Checks whether this device supports BLE, has an enabled
 *   Bluetooth adapter, and can advertise and scan.
 * Why RESQ needs it: Not all Android devices support BLE advertising; crashing
 *   on unsupported hardware is unacceptable in an emergency app.
 * How to test it: Run on a device with BT off — isAdapterEnabled() should
 *   return false without throwing.
 */
package com.resq.app.ble

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager

object BleCapability {

    fun isBleSupported(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    fun isAdapterEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter?.isEnabled == true
    }

    fun isAdvertiserAvailable(context: Context): Boolean {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter?.bluetoothLeAdvertiser != null
    }

    fun isScannerAvailable(context: Context): Boolean {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter?.bluetoothLeScanner != null
    }
}
