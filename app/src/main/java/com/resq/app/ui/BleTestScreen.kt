/*
 * What it does: The main Compose screen for the BLE Discovery PoC. Shows
 *   capability status, start/stop buttons for advertising and scanning,
 *   a live device list with RSSI and stale indicators, and an event log.
 * Why RESQ needs it: The developer needs visible proof that BLE discovery
 *   is working during a viva demo.
 * How to test it: Grant permissions, press "Start Advertising" on Phone A and
 *   "Start Scanning" on Phone B; Phone A's address should appear on Phone B.
 */
package com.resq.app.ui

import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.saveable.rememberSaveable
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resq.app.ble.BleDevice
import com.resq.app.ble.BleManager

@Composable
fun BleTestScreen(bleManager: BleManager) {
    val context = LocalContext.current
    val uiState by bleManager.uiState.collectAsStateWithLifecycle()

    // Determine which permissions are needed for this API level.
    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    var permissionsGranted by remember {
        mutableStateOf(requiredPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        })
    }
    var blocked by rememberSaveable { mutableStateOf(false) }
    var showSettingsPrompt by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionsGranted = results.isNotEmpty() && results.values.all { it }
        blocked = results.any { (key, granted) ->
            !granted && (context as? android.app.Activity)?.shouldShowRequestPermissionRationale(key) != true
        }
        bleManager.init(context)
        if (!permissionsGranted) {
            showSettingsPrompt = true
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, bleManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsGranted = requiredPermissions.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                bleManager.init(context)
            }
            if (event == Lifecycle.Event.ON_PAUSE) bleManager.stopAll()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            bleManager.stopAll()
        }
    }

    if (showSettingsPrompt) {
        AlertDialog(
            onDismissRequest = { showSettingsPrompt = false },
            title = { Text("Permissions Required") },
            text = { Text("BLE permissions were denied. Please enable them in Settings to use RESQ discovery.") },
            confirmButton = {
                TextButton(onClick = {
                    showSettingsPrompt = false
                    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    intent.data = android.net.Uri.fromParts("package", context.packageName, null)
                    context.startActivity(intent)
                }) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsPrompt = false }) { Text("Cancel") }
            }
        )
    }

    // Prompt to enable Bluetooth if off.
    val btEnableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* result handled by capability re-check */ }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Column {
                Text(
                    text = "RESQ BLE Test",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Capability status card.
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Device Capabilities", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        StatusRow("BLE Supported", uiState.bleSupported)
                        StatusRow("Bluetooth On", uiState.bluetoothOn)
                        StatusRow("Advertiser", uiState.advertiserAvailable)
                        StatusRow("Permissions", permissionsGranted)
                    }
                }

                // Permission request button.
                if (!permissionsGranted) {
                    Button(
                        onClick = { if (blocked) showSettingsPrompt = true else permissionLauncher.launch(requiredPermissions) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) { Text("Grant BLE Permissions") }
                }

                // Enable Bluetooth button.
                if (permissionsGranted && uiState.bleSupported && !uiState.bluetoothOn) {
                    Button(
                        onClick = {
                            @Suppress("DEPRECATION")
                            btEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) { Text("Enable Bluetooth") }
                }

                // Advertising controls.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { bleManager.startAdvertising() },
                        enabled = permissionsGranted && uiState.bluetoothOn && !uiState.isAdvertising,
                        modifier = Modifier.weight(1f)
                    ) { Text("Start Adv") }
                    Button(
                        onClick = { bleManager.stopAdvertising() },
                        enabled = uiState.isAdvertising,
                        modifier = Modifier.weight(1f)
                    ) { Text("Stop Adv") }
                }

                // Scanning controls.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { bleManager.startScanning() },
                        enabled = permissionsGranted && uiState.bluetoothOn && !uiState.isScanning,
                        modifier = Modifier.weight(1f)
                    ) { Text("Start Scan") }
                    Button(
                        onClick = { bleManager.stopScanning() },
                        enabled = uiState.isScanning,
                        modifier = Modifier.weight(1f)
                    ) { Text("Stop Scan") }
                }

                // Device list.
                Text(
                    text = "Discovered Devices (${uiState.devices.size})",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )

                if (uiState.devices.isEmpty()) {
                    Text(
                        text = if (uiState.isScanning) "Scanning… waiting for RESQ peers" else "Not scanning",
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
        items(uiState.devices, key = { it.address }) { device ->
            DeviceRow(device)
        }
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Event Log",
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(uiState.eventLog) { entry ->
            Text(
                text = entry,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text(
            text = if (ok) "✓" else "✗",
            color = if (ok) Color(0xFF2E7D32) else Color(0xFFC62828),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(24.dp)
        )
        Text(text = label)
    }
}

@Composable
private fun DeviceRow(device: BleDevice) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (device.isStale)
                Color(0xFFEEEEEE)
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name ?: device.address,
                    fontWeight = FontWeight.Medium,
                    color = if (device.isStale) Color.Gray else Color.Unspecified
                )
                if (device.name != null) {
                    Text(
                        text = device.address,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
                if (device.isStale) {
                    Text(text = "lost", fontSize = 11.sp, color = Color(0xFFE65100))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${device.rssi} dBm",
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        device.rssi >= -60 -> Color(0xFF2E7D32)
                        device.rssi >= -80 -> Color(0xFFF57F17)
                        else               -> Color(0xFFC62828)
                    }
                )
                Text(
                    text = "Uncalibrated estimate ~${device.distanceLabel}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}
