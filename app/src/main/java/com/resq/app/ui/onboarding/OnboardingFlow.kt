package com.resq.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
internal fun OnboardingFlow(onReviewPermission: () -> Unit, onContinueOffline: () -> Unit) {
    var showAccess by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showAccess) { showAccess = false }
    if (showAccess) {
        BluetoothAccessScreen(
            onBack = { showAccess = false },
            onReviewPermission = onReviewPermission,
            onContinueOffline = onContinueOffline
        )
    } else {
        WelcomeScreen(onGetStarted = { showAccess = true }, onExploreOffline = onContinueOffline)
    }
}
