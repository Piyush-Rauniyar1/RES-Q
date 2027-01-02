package com.resq.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.resq.app.ui.ResqApp
import com.resq.app.ui.onboarding.OnboardingGate
import com.resq.app.ui.theme.RESQTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RESQTheme {
                OnboardingGate(this@MainActivity) { ResqApp() }
            }
        }
    }
}
