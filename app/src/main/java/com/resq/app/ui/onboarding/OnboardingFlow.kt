package com.resq.app.ui.onboarding

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private enum class Step { Welcome, BluetoothAccess, NearbyDevices }

@Composable
internal fun OnboardingFlow(activity: Activity, onComplete: () -> Unit, onViewSavedActivity: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(Step.Welcome) }
    // Keep the originating step so Back works from all three offline entry points.
    var unavailable by rememberSaveable { mutableStateOf(false) }
    val openOffline = { unavailable = true }
    val requestAccess = rememberBluetoothRequest(activity, onComplete, openOffline)
    val back = {
        step = when (step) {
            Step.NearbyDevices -> Step.BluetoothAccess
            else -> Step.Welcome
        }
    }
    BackHandler(enabled = unavailable || step != Step.Welcome) {
        if (unavailable) unavailable = false else back()
    }
    if (unavailable) {
        BluetoothUnavailableScreen(
            onBack = { unavailable = false },
            onViewSavedActivity = onViewSavedActivity,
            onReviewAccess = {
                step = Step.BluetoothAccess
                unavailable = false
            },
            onBackToIntroduction = {
                step = Step.Welcome
                unavailable = false
            }
        )
        return
    }
    when (step) {
        Step.Welcome -> WelcomeScreen(
            onGetStarted = { step = Step.BluetoothAccess },
            onExploreOffline = openOffline
        )
        Step.BluetoothAccess -> BluetoothAccessScreen(
            onBack = back,
            onReviewPermission = { step = Step.NearbyDevices },
            onContinueOffline = openOffline
        )
        Step.NearbyDevices -> NearbyDevicesScreen(
            onBack = back,
            onAllow = requestAccess,
            onDeny = openOffline
        )
    }
}
