package com.resq.app.ui.onboarding

import android.Manifest.permission
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.core.location.LocationManagerCompat
import com.resq.app.R
import com.resq.app.ble.BleCapability

internal fun bluetoothPermissions(api: Int): Array<String> =
    if (api >= Build.VERSION_CODES.S) {
        arrayOf(permission.BLUETOOTH_SCAN, permission.BLUETOOTH_ADVERTISE, permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(permission.ACCESS_FINE_LOCATION)
    }

internal enum class AccessState { Unsupported, Permission, BluetoothOff, LocationOff, Ready }

internal fun Context.bluetoothAccess(): AccessState {
    if (!BleCapability.isBleSupported(this) ||
        getSystemService(BluetoothManager::class.java)?.adapter == null
    ) return AccessState.Unsupported

    if (bluetoothPermissions(Build.VERSION.SDK_INT).any {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
    ) return AccessState.Permission

    // A grant can be revoked between the permission check and the adapter call.
    try {
        if (!BleCapability.isAdapterEnabled(this)) return AccessState.BluetoothOff
    } catch (_: SecurityException) {
        return AccessState.Permission
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
        getSystemService(LocationManager::class.java)?.let {
            LocationManagerCompat.isLocationEnabled(it)
        } != true
    ) return AccessState.LocationOff
    return AccessState.Ready
}

@Composable
internal fun rememberBluetoothRequest(
    activity: Activity,
    onReady: () -> Unit,
    onUnavailable: () -> Unit
): () -> Unit {
    var pending by rememberSaveable { mutableStateOf(false) }
    var offerSettings by rememberSaveable { mutableStateOf(false) }
    val required = remember { bluetoothPermissions(Build.VERSION.SDK_INT) }

    fun finish() {
        pending = false
        if (activity.bluetoothAccess() == AccessState.Ready) onReady() else onUnavailable()
    }

    val locationSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { finish() }

    fun open(intent: Intent, launch: (Intent) -> Unit) {
        pending = true
        try {
            launch(intent)
        } catch (_: ActivityNotFoundException) {
            pending = false
            onUnavailable()
        } catch (_: SecurityException) {
            pending = false
            onUnavailable()
        }
    }

    fun checkLocation() {
        if (activity.bluetoothAccess() == AccessState.LocationOff) {
            open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) { locationSettings.launch(it) }
        } else {
            finish()
        }
    }

    val enableBluetooth = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { checkLocation() }

    fun checkDevice() {
        if (activity.bluetoothAccess() == AccessState.BluetoothOff) {
            open(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) { enableBluetooth.launch(it) }
        } else {
            checkLocation()
        }
    }

    val appSettings = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { checkDevice() }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        // Android's current grants are authoritative, including after a partial result.
        if (activity.bluetoothAccess() == AccessState.Permission) {
            pending = false
            onUnavailable()
            offerSettings = required.any {
                result[it] == false && !activity.shouldShowRequestPermissionRationale(it)
            }
        } else {
            checkDevice()
        }
    }

    if (offerSettings) {
        AlertDialog(
            onDismissRequest = { offerSettings = false },
            title = { Text(stringResource(R.string.access_header)) },
            text = { Text(stringResource(R.string.access_settings_required)) },
            confirmButton = {
                TextButton(onClick = {
                    offerSettings = false
                    open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", activity.packageName, null))) { appSettings.launch(it) }
                }) { Text(stringResource(R.string.access_open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { offerSettings = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    return {
        if (!pending && !offerSettings) {
            if (activity.bluetoothAccess() == AccessState.Permission) {
                pending = true
                permissions.launch(required)
            } else {
                checkDevice()
            }
        }
    }
}
