package com.resq.app

import android.Manifest.permission
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.*
import android.util.Log
import androidx.compose.runtime.*
import androidx.core.location.LocationManagerCompat
import com.resq.app.ble.BleCapability
import com.resq.app.ble.BleConstants
import com.resq.engine.Clock
import com.resq.app.storage.MessageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private fun timestamp() = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))

// Process lifetime, like the database. Never retain an activity or radio session.
private object ReceiptWriter {
    private data class Receipt(val context: Context, val frame: ByteArray, val timeMs: Long)
    private val queue = Channel<Receipt>(capacity = 64)

    init {
        CoroutineScope(Dispatchers.IO).launch {
            var repository: MessageRepository? = null
            try {
                for (receipt in queue) {
                    try {
                        val store = repository ?: MessageRepository(receipt.context).also { repository = it }
                        store.insert(receipt.frame, receipt.timeMs)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Log.e("RESQ_STORAGE", "Receipt write failed: ${error.javaClass.simpleName}")
                    }
                }
            } finally {
                repository?.close()
            }
        }
    }

    fun enqueue(context: Context, frame: ByteArray, timeMs: Long) {
        if (queue.trySend(Receipt(context.applicationContext, frame, timeMs)).isFailure) {
            Log.w("RESQ_STORAGE", "Queue full, receipt was not saved")
        }
    }
}

@SuppressLint("MissingPermission") // Recheck permissions before each start and handle revocation.
class SosRadio(private val context: Context, private val durationMs: Int = 15_000) {
    init { require(durationMs in 1..180_000) }

    private val uuid = ParcelUuid(BleConstants.TEST_UUID)
    private val clock = object : Clock {
        override fun nowMs() = SystemClock.elapsedRealtime()
    }
    val model = SosTransport(clock)
    private val adapter get() = context.getSystemService(BluetoothManager::class.java)?.adapter
    private var cancel: (() -> Unit)? = null
    private var deadline = 0L
    var remaining by mutableIntStateOf(0)
        private set
    var startedAt by mutableStateOf<String?>(null)
        private set
    var status by mutableStateOf("Idle")
        private set
    val log = mutableStateListOf<String>()
    val supported = BleCapability.isBleSupported(context)
    val permissions = if (Build.VERSION.SDK_INT >= 31) {
        arrayOf(permission.BLUETOOTH_CONNECT, permission.BLUETOOTH_SCAN, permission.BLUETOOTH_ADVERTISE)
    } else arrayOf(permission.ACCESS_FINE_LOCATION)
    var granted by mutableStateOf(false)
        private set
    var enabled by mutableStateOf(false)
        private set
    var canSend by mutableStateOf(false)
        private set
    var canScan by mutableStateOf(false)
        private set
    var locationReady by mutableStateOf(true)
        private set

    private fun event(type: String, message: String) {
        status = message
        Log.d("RESQ_$type", message)
        log.add(0, "${timestamp()} • $type • $message")
        if (log.size > 50) log.removeAt(log.lastIndex)
    }

    fun refresh() {
        granted = permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
        try {
            val bt = if (supported && (granted || Build.VERSION.SDK_INT < 31)) adapter else null
            enabled = bt?.isEnabled == true
            locationReady = Build.VERSION.SDK_INT >= 31 ||
                context.getSystemService(LocationManager::class.java)?.let {
                    LocationManagerCompat.isLocationEnabled(it)
                } == true
            canSend = enabled && bt?.bluetoothLeAdvertiser != null
            canScan = enabled && granted && locationReady && bt?.bluetoothLeScanner != null
            when (model.mode) {
                Mode.IDLE -> Unit
                Mode.RECEIVING -> if (!canScan) stop("Scan unavailable or Bluetooth disabled")
                else -> {
                    remaining = ((deadline - clock.nowMs() + 999) / 1000).toInt().coerceAtLeast(0)
                    if (!canSend) stop("Bluetooth or advertiser unavailable")
                    else if (remaining == 0) stop("Advertising window ended", model.mode == Mode.STARTING)
                }
            }
        } catch (error: SecurityException) {
            enabled = false
            canSend = false
            canScan = false
            if (model.mode != Mode.IDLE) stop("Bluetooth permission revoked", true)
            else if (status != "Bluetooth permission denied") event("BLE", "Bluetooth permission denied")
        }
    }

    fun stop(reason: String = "Stopped", failed: Boolean = false) {
        if (model.mode == Mode.IDLE) return
        model.stop(model.session, failed)
        remaining = 0
        val cleanup = cancel
        cancel = null
        try {
            cleanup?.invoke()
            event("BLE", reason)
        } catch (error: RuntimeException) {
            event("BLE", "$reason • cleanup failed: ${error.javaClass.simpleName}")
        }
    }

    fun start(receive: Boolean, repeatLast: Boolean = false) {
        refresh()
        if (model.mode != Mode.IDLE) return
        if (if (receive) !canScan else !canSend) return event("BLE", "Check permissions and radio")
        val token = model.begin(receive, repeatLast) ?: return event("BLE", "No available message")
        try {
            if (receive) scan(token) else advertise(token)
        } catch (error: RuntimeException) {
            stop("Start failed: ${error.javaClass.simpleName} • check permissions and Bluetooth", true)
        }
    }

    private fun advertise(token: Long) {
        startedAt = null
        val advertiser = adapter?.bluetoothLeAdvertiser ?: return stop("No advertiser", true)
        val bytes = requireNotNull(model.payload)
        val data = AdvertiseData.Builder().addServiceData(uuid, bytes)
            .setIncludeDeviceName(false).setIncludeTxPowerLevel(false).build()
        val settings = AdvertiseSettings.Builder().setConnectable(false)
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTimeout(durationMs).build()
        val callback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                if (token != model.session) return
                model.started(token)
                startedAt = timestamp()
                deadline = clock.nowMs() + durationMs
                event("TX", "Advertising started • delivery unknown")
            }

            override fun onStartFailure(errorCode: Int) {
                if (token != model.session) return
                val reason = when (errorCode) {
                    ADVERTISE_FAILED_ALREADY_STARTED -> "Already started"
                    ADVERTISE_FAILED_DATA_TOO_LARGE -> "31-byte service data rejected"
                    ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "Unsupported advertiser"
                    ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Advertiser slots full"
                    ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal radio error"
                    else -> "Code $errorCode"
                }
                stop("Advertising failed • $reason", true)
            }
        }
        cancel = { advertiser.stopAdvertising(callback) }
        remaining = (durationMs + 999) / 1000
        deadline = clock.nowMs() + durationMs
        event("TX", "Requesting SOS ${SosFrame.extract(uuid.uuid, bytes)?.messageId}")
        advertiser.startAdvertising(settings, data, callback)
    }

    private fun scan(token: Long) {
        val scanner = adapter?.bluetoothLeScanner ?: return stop("No scanner", true)
        val filter = ScanFilter.Builder().setServiceData(uuid, byteArrayOf()).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (token != model.session) return
                val bytes = result.scanRecord?.getServiceData(uuid) ?: return
                val receivedAtMs = System.currentTimeMillis()
                model.accept(token, uuid.uuid, bytes, result.rssi, timestamp()) { frame ->
                    ReceiptWriter.enqueue(context, frame, receivedAtMs)
                }?.let { event("RX", it) }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
            }

            override fun onScanFailed(errorCode: Int) {
                if (token == model.session) stop("Scan failed ($errorCode) • check Bluetooth and retry later", true)
            }
        }
        cancel = { scanner.stopScan(callback) }
        event("RX", "Scan requested • listening for service data")
        scanner.startScan(listOf(filter), settings, callback)
    }
}
