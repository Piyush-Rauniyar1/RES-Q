package com.resq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.resq.app.ui.onboarding.OnboardingGate
import com.resq.app.ui.ResqApp
import com.resq.app.ui.theme.RESQTheme

class LabActivity : ComponentActivity() {
    private val radio by lazy { SosRadio(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RESQTheme {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                OnboardingGate(this@LabActivity) {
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
}
