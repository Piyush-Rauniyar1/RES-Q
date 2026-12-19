package com.resq.app

import android.app.Activity
import android.content.Intent
import androidx.core.net.toUri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import com.resq.app.ble.BleConstants
import kotlinx.coroutines.delay

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun SosTestScreen(radio: SosRadio) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var blocked by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        radio.refresh()
        blocked = it.any { (name, allowed) ->
            !allowed && (context as? Activity)?.shouldShowRequestPermissionRationale(name) != true
        }
    }
    LaunchedEffect(lifecycle, radio) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                while (true) {
                    radio.refresh()
                    delay(500)
                }
            } finally {
                radio.stop("Foreground session ended")
            }
        }
    }
    DisposableEffect(radio) { onDispose { radio.stop("Left SOS test") } }

    val events = radio.log.toList()
    val state = radio.model
    val idle = state.mode == Mode.IDLE
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Text("RESQ — Physical SOS Test", style = MaterialTheme.typography.titleLarge)
        Text("TEST MODE — NO EMERGENCY SERVICES CONTACTED", color = MaterialTheme.colorScheme.error)
        Text(radio.status, style = MaterialTheme.typography.bodyMedium)
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Panel("Legacy BLE • 128-bit service data") {
                Text("BLE supported: ${radio.supported} • Permissions: ${if (radio.granted) "granted" else "required"}")
                if (!radio.granted && radio.supported) {
                    if (android.os.Build.VERSION.SDK_INT < 31) Text("Location access is needed only for scanning.")
                    if (!blocked) Button({ request.launch(radio.permissions) }) { Text("Grant test permissions") }
                    else Text("Permission denied. Allow access in app settings.")
                    TextButton({
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            "package:${context.packageName}".toUri()))
                    }) { Text("App settings") }
                }
                if (radio.supported && (radio.granted || android.os.Build.VERSION.SDK_INT < 31)) {
                    Text("Bluetooth: ${if (radio.enabled) "on" else "off"}")
                    if (!radio.enabled) TextButton({ context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }) {
                        Text("Bluetooth settings")
                    }
                    if (!radio.locationReady) Text("Turn on Location services to scan on this Android version.")
                    Text("Advertiser available: ${radio.canSend} • Scanner available: ${radio.canScan}")
                } else if (!radio.supported) Text("BLE unavailable on this device")
                else Text("Bluetooth, advertiser and scanner checks pending permission")
            }
            Panel("Sender") {
                Button({ radio.start(false) }, enabled = idle && radio.canSend) { Text("Send Test SOS") }
                val bytes = state.payload
                OutlinedButton({ radio.start(false, true) }, enabled = idle && radio.canSend && bytes != null) {
                    Text("Retransmit Same SOS")
                }
                SosFrame.extract(BleConstants.TEST_UUID, bytes)?.let {
                    Text("SOS #${it.messageId} • ${bytes?.size} bytes • hop ${it.hopCount} • CRC valid")
                    Text("Last start: ${radio.startedAt ?: "unconfirmed"}")
                }
                if (state.mode == Mode.ADVERTISING) Text("Advertising • ${radio.remaining}s left")
                Button({ radio.stop() }, enabled = !idle && state.mode != Mode.RECEIVING) { Text("Stop Transmission") }
            }
            Panel("Receiver • automatic forwarding off") {
                Button({ radio.start(true) }, enabled = idle && radio.canScan) { Text("Start Receiving") }
                OutlinedButton({ radio.stop() }, enabled = state.mode == Mode.RECEIVING) { Text("Stop Receiving") }
                state.received?.let {
                    Text("TEST SOS RECEIVED • last local delivery at ${it.time}")
                    Text("SOS #${it.packet.messageId} • ${SosFrame.MAX_BYTES} bytes • hop ${it.packet.hopCount}")
                    Text("CRC valid • ${it.rssi} dBm • relay eligible: ${it.eligible} • forwarded: no")
                } ?: Text("No validated test SOS received")
            }
            Panel("Session totals • ${state.mode}") {
                Text("Originated ${state.originated} • delivered ${state.delivered}")
                Text("Observed duplicates ${state.duplicates} • invalid ${state.invalid}")
                Text("Failures • advertising ${state.txFailures} • scan ${state.rxFailures}")
            }
            Panel("Recent events") {
                TextButton({ radio.log.clear() }) { Text("Clear Log") }
                events.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
