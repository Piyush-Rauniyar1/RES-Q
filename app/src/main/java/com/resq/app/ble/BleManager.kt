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
                init(context)
                if (!_uiState.value.bluetoothOn) stopAll()
            }
        }
    }

    // Mutable map from MAC address -> BleDevice for deduplication.
    private val deviceMap = mutableMapOf<String, BleDevice>()

    fun init(context: Context) {
        val ctx = context.applicationContext
        val firstVisit = appContext == null
        if (firstVisit) {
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
        val advertiserAvailable = btOn && try {
            BleCapability.isAdvertiserAvailable(ctx)
        } catch (error: SecurityException) {
            addEvent("Bluetooth permission required")
            false
        }
        _uiState.value = _uiState.value.copy(
            bleSupported = supported,
            bluetoothOn = btOn,
            advertiserAvailable = advertiserAvailable
        )
        if (!firstVisit) return
        // Periodically mark stale devices.
        viewModelScope.launch {
            while (true) {
                delay(5_000L)
                updateStaleDevices()
            }
        }
    }

    private fun radio(action: () -> Unit) {
        try {
            action()
        } catch (error: RuntimeException) {
            addEvent("Check Bluetooth and permissions: ${error.javaClass.simpleName}")
        }
    }

    fun startAdvertising() {
        if (_uiState.value.isAdvertising) return
        val current = advertiser ?: return
        radio {
            current.startAdvertising {
                if (current === advertiser) {
                    _uiState.value = _uiState.value.copy(isAdvertising = current.isAdvertising)
                    addEvent(it)
                }
            }
            _uiState.value = _uiState.value.copy(isAdvertising = current.isAdvertising)
        }
    }

    fun stopAdvertising() {
        val current = advertiser ?: return
        advertiser = appContext?.let(::BleAdvertiser)
        radio { current.stopAdvertising(::addEvent) }
        _uiState.value = _uiState.value.copy(isAdvertising = false)
    }

    fun startScanning() {
        if (_uiState.value.isScanning) return
        val current = scanner ?: return
        radio {
            current.startScanning(
                { address, name, rssi -> if (current === scanner) onDeviceFound(address, name, rssi) },
                { event ->
                    if (current === scanner) {
                        _uiState.value = _uiState.value.copy(isScanning = current.isScanning)
                        addEvent(event)
                    }
                }
            )
            _uiState.value = _uiState.value.copy(isScanning = current.isScanning)
        }
    }

    fun stopScanning() {
        val current = scanner ?: return
        scanner = appContext?.let(::BleScanner)
        radio { current.stopScanning(::addEvent) }
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    fun stopAll() {
        stopAdvertising()
        stopScanning()
    }

    private fun onDeviceFound(address: String, name: String?, rssi: Int) {
        if (address !in deviceMap && deviceMap.size >= 100) {
            deviceMap.minByOrNull { it.value.lastSeenMs }?.let { deviceMap.remove(it.key) }
        }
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
        stopAll()
        appContext?.let {
            try { it.unregisterReceiver(btStateReceiver) } catch (_: Exception) {}
        }
    }
}
