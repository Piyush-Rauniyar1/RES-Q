/*
 * What it does: Holds all UI-visible state for the BLE screen: device list,
 *   event log, and status flags.
 * Why RESQ needs it: Compose screens rebuild from a single immutable snapshot;
 *   keeping state here prevents scattered mutableStateOf calls.
 * How to test it: Pass a BleUiState with isScanning=true to BleTestScreen in
 *   a Preview and confirm the UI reflects that state.
 */
package com.resq.app.ble

data class BleUiState(
    val isAdvertising: Boolean = false,
    val isScanning: Boolean = false,
    val bleSupported: Boolean = false,       // false until init() runs
    val bluetoothOn: Boolean = false,        // false until init() runs — avoids false positives
    val advertiserAvailable: Boolean = false,
    val devices: List<BleDevice> = emptyList(),
    val eventLog: List<String> = emptyList(),
    val errorMessage: String? = null
)
