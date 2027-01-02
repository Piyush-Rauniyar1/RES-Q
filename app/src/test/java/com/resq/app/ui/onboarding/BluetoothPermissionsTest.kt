package com.resq.app.ui.onboarding

import android.Manifest.permission
import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothPermissionsTest {
    @Test
    fun legacyScanningRequestsOnlyRuntimeLocation() {
        for (api in 26..30) {
            assertEquals(setOf(permission.ACCESS_FINE_LOCATION), bluetoothPermissions(api).toSet())
        }
    }

    @Test
    fun nearbyDevicesCoversScanningAdvertisingAndConnectionWithoutLocation() {
        val expected = setOf(
            permission.BLUETOOTH_SCAN, permission.BLUETOOTH_ADVERTISE, permission.BLUETOOTH_CONNECT
        )
        for (api in 31..37) {
            assertEquals(expected, bluetoothPermissions(api).toSet())
        }
    }
}
