package com.resq.app

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import com.resq.app.ui.onboarding.OnboardingFlow
import com.resq.app.ui.ResqApp
import com.resq.app.ui.theme.RESQTheme

class LabActivity : ComponentActivity() {
    private val radio by lazy { SosRadio(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RESQTheme {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                var welcome by rememberSaveable { mutableStateOf(true) }
                var previewComplete by rememberSaveable { mutableStateOf<Boolean?>(null) }
                BackHandler(enabled = !welcome) { welcome = true }
                if (welcome) {
                    DisposableEffect(Unit) {
                        val bars = WindowCompat.getInsetsController(window, window.decorView)
                        val previousStatus = bars.isAppearanceLightStatusBars
                        val previousNavigation = bars.isAppearanceLightNavigationBars
                        bars.isAppearanceLightStatusBars = true
                        bars.isAppearanceLightNavigationBars = true
                        onDispose {
                            bars.isAppearanceLightStatusBars = previousStatus
                            bars.isAppearanceLightNavigationBars = previousNavigation
                        }
                    }
                    OnboardingFlow(
                        onComplete = { previewComplete = true },
                        onViewSavedActivity = { previewComplete = false }
                    )
                    previewComplete?.let { complete ->
                        AlertDialog(
                            onDismissRequest = { previewComplete = null },
                            title = {
                                Text(stringResource(if (complete) R.string.nearby_complete else R.string.unavailable_activity))
                            },
                            text = {
                                val message = if (complete) R.string.nearby_complete_detail
                                else R.string.unavailable_activity_preview
                                Text(stringResource(message))
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    previewComplete = null
                                    welcome = false
                                }) { Text(stringResource(R.string.onboarding_lab)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { previewComplete = null }) {
                                    Text(stringResource(R.string.onboarding_return))
                                }
                            }
                        )
                    }
                    return@RESQTheme
                }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding()) {
                        PrimaryTabRow(selectedTabIndex = tab) {
                            listOf("Discovery", "SOS Test", "Simulation").forEachIndexed { index, name ->
                                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(name) })
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            when (tab) {
                                0 -> ResqApp()
                                1 -> SosTestScreen(radio)
                                2 -> SimulationScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
