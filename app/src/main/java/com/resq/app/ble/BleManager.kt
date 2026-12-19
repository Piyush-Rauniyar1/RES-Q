/*
 * What it does: Coordinates BleAdvertiser and BleScanner, manages the device
 *   list (deduplication, stale marking), and exposes a single StateFlow of
 *   BleUiState that the Compose screen observes.
 * Why RESQ needs it: A single coordinator prevents the advertiser and scanner
 *   from getting out of sync and gives the UI one place to subscribe to.
 * How to test it: Call startAll(), wait 30 seconds, then call updateStaleDevices()
 *   and confirm devices not seen recently appear as isStale=true.
 */
package com.resq.app.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel that owns BleAdvertiser and BleScanner.
 * Survives configuration changes (screen rotations).
 */
class BleManager : ViewModel() {

    private val _uiState = MutableStateFlow(BleUiState())
    val uiState: StateFlow<BleUiState> = _uiState.asStateFlow()

    private var advertiser: BleAdvertiser? = null
    private var scanner: BleScanner? = null
    private var appContext: Context? = null

    // Listens for Bluetooth on/off changes and updates the UI immediately.
    private val btStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                val btOn = BleCapability.isAdapterEnabled(context)
                _uiState.value = _uiState.value.copy(bluetoothOn = btOn)
                // If BT turned off, reflect that advertising/scanning stopped.
                if (!btOn) {
                    _uiState.value = _uiState.value.copy(
                        isAdvertising = false,
                        isScanning = false
                    )
                }
            }
        }
    }

    // Mutable map from MAC address -> BleDevice for deduplication.
    private val deviceMap = mutableMapOf<String, BleDevice>()

    fun init(context: Context) {
        val ctx = context.applicationContext
        if (advertiser == null) {
            appContext = ctx
            advertiser = BleAdvertiser(ctx)
            scanner = BleScanner(ctx)
            // Register broadcast receiver to track Bluetooth on/off.
            ctx.registerReceiver(
                btStateReceiver,
                IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
            )
        }
        val supported = BleCapability.isBleSupported(ctx)
        val btOn = BleCapability.isAdapterEnabled(ctx)
        val advertiserAvailable = BleCapability.isAdvertiserAvailable(ctx)
        _uiState.value = _uiState.value.copy(
            bleSupported = supported,
            bluetoothOn = btOn,
            advertiserAvailable = advertiserAvailable
        )
        // Periodically mark stale devices.
        viewModelScope.launch {
            while (true) {
                delay(5_000L)
                updateStaleDevices()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startAdvertising() {
        advertiser?.startAdvertising { event -> addEvent(event) }
        _uiState.value = _uiState.value.copy(isAdvertising = advertiser?.isAdvertising == true)
    }

    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        advertiser?.stopAdvertising { event -> addEvent(event) }
        _uiState.value = _uiState.value.copy(isAdvertising = false)
    }

    @SuppressLint("MissingPermission")
    fun startScanning() {
        scanner?.startScanning(
            onDeviceFound = { address, name, rssi ->
                onDeviceFound(address, name, rssi)
            },
            onEvent = { event -> addEvent(event) }
        )
        _uiState.value = _uiState.value.copy(isScanning = scanner?.isScanning == true)
    }

    @SuppressLint("MissingPermission")
    fun stopScanning() {
        scanner?.stopScanning { event -> addEvent(event) }
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    private fun onDeviceFound(address: String, name: String?, rssi: Int) {
        val now = System.currentTimeMillis()
        deviceMap[address] = BleDevice(
            address = address,
            name = name,
            rssi = rssi,
            lastSeenMs = now,
            isStale = false
        )
        _uiState.value = _uiState.value.copy(
            devices = deviceMap.values.toList().sortedByDescending { it.rssi }
        )
    }

    private fun updateStaleDevices() {
        val now = System.currentTimeMillis()
        var changed = false
        for ((address, device) in deviceMap) {
            val shouldBeStale = (now - device.lastSeenMs) > BleConstants.STALE_TIMEOUT_MS
            if (device.isStale != shouldBeStale) {
                deviceMap[address] = device.copy(isStale = shouldBeStale)
                changed = true
            }
        }
        if (changed) {
            _uiState.value = _uiState.value.copy(
                devices = deviceMap.values.toList().sortedByDescending { it.rssi }
            )
        }
    }

    private fun addEvent(message: String) {
        val timestamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        val entry = "[$timestamp] $message"
        val current = _uiState.value.eventLog
        // Keep at most 50 log entries.
        val updated = (listOf(entry) + current).take(50)
        _uiState.value = _uiState.value.copy(eventLog = updated)
    }

    override fun onCleared() {
        super.onCleared()
        advertiser?.stopAdvertising {}
        scanner?.stopScanning {}
        appContext?.let {
            try { it.unregisterReceiver(btStateReceiver) } catch (_: Exception) {}
        }
    }
}
