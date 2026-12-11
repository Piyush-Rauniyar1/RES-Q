/*
 * What it does: Top-level composable that acts as the navigation root for RESQ.
 *   Currently it shows only BleTestScreen; more screens can be added later.
 * Why RESQ needs it: MainActivity delegates all UI to this function, so the
 *   activity stays thin and testable.
 * How to test it: Run the app — if the "RESQ BLE Test" screen appears on
 *   launch, ResqApp is wired correctly.
 */
package com.resq.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.resq.app.ble.BleManager

@Composable
fun ResqApp() {
    val bleManager: BleManager = viewModel()
    BleTestScreen(bleManager = bleManager)
}
