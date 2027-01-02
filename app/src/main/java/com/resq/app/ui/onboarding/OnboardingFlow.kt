package com.resq.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private enum class Step { Welcome, BluetoothAccess, NearbyDevices }

@Composable
internal fun OnboardingFlow(onComplete: () -> Unit, onContinueOffline: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(Step.Welcome) }
    val back = {
        step = when (step) {
            Step.NearbyDevices -> Step.BluetoothAccess
            else -> Step.Welcome
        }
    }
    BackHandler(enabled = step != Step.Welcome, onBack = back)
    when (step) {
        Step.Welcome -> WelcomeScreen(
            onGetStarted = { step = Step.BluetoothAccess },
            onExploreOffline = onContinueOffline
        )
        Step.BluetoothAccess -> BluetoothAccessScreen(
            onBack = back,
            onReviewPermission = { step = Step.NearbyDevices },
            onContinueOffline = onContinueOffline
        )
        Step.NearbyDevices -> NearbyDevicesScreen(
            onBack = back,
            onAllow = onComplete,
            onDeny = onContinueOffline
        )
    }
}
