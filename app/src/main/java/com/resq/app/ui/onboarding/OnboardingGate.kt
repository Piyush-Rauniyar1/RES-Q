package com.resq.app.ui.onboarding

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.resq.app.R

@Composable
internal fun OnboardingGate(activity: Activity, content: @Composable () -> Unit) {
    val prefs = remember(activity) {
        activity.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
    }
    // Remember completion only. Never use a stored flag as proof of a permission.
    var showApp by rememberSaveable {
        mutableStateOf(prefs.getBoolean("completed", false) && activity.bluetoothAccess() == AccessState.Ready)
    }
    var showSavedActivity by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(activity) {
        if (showApp && activity.bluetoothAccess() != AccessState.Ready) showApp = false
        onPauseOrDispose {}
    }
    BackHandler(enabled = showApp) { showApp = false }
    if (showApp) {
        content()
        return
    }

    DisposableEffect(activity) {
        val window = activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val status = bars.isAppearanceLightStatusBars
        val navigation = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = true
        bars.isAppearanceLightNavigationBars = true
        onDispose {
            bars.isAppearanceLightStatusBars = status
            bars.isAppearanceLightNavigationBars = navigation
        }
    }
    OnboardingFlow(
        activity = activity,
        onComplete = {
            prefs.edit().putBoolean("completed", true).apply()
            showApp = true
        },
        onViewSavedActivity = { showSavedActivity = true }
    )
    if (showSavedActivity) {
        AlertDialog(
            onDismissRequest = { showSavedActivity = false },
            title = { Text(stringResource(R.string.unavailable_activity)) },
            text = { Text(stringResource(R.string.unavailable_activity_preview)) },
            confirmButton = {
                TextButton(onClick = { showSavedActivity = false }) {
                    Text(stringResource(R.string.onboarding_return))
                }
            }
        )
    }
}
