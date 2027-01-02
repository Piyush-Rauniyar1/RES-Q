package com.resq.app.ui.onboarding

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.resq.app.R
import com.resq.app.ui.onboarding.components.OnboardingButton
import com.resq.app.ui.onboarding.components.OnboardingTopBar
import com.resq.app.ui.onboarding.OnboardingStyle as Style

@Composable
fun NearbyDevicesScreen(
    onBack: () -> Unit,
    onAllow: () -> Unit,
    onDeny: () -> Unit,
    modifier: Modifier = Modifier
) {
    val top = (45.dp - WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding())
        .coerceAtLeast(4.dp)
    Surface(modifier.fillMaxSize(), color = Style.background, contentColor = Style.ink) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(top = top, bottom = 24.dp)
            ) {
                Box(Modifier.padding(horizontal = 14.dp)) {
                    OnboardingTopBar(R.string.nearby_header, onBack, R.drawable.ic_nearby_back)
                }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(60.dp))
                    Box(
                        Modifier.widthIn(min = 168.dp).heightIn(min = 26.dp)
                            .background(Style.promptTint, RoundedCornerShape(13.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.nearby_disclosure), color = Style.primary, style = Style.tag)
                    }
                    Spacer(Modifier.height(40.dp))
                    AccessPrompt(onAllow, onDeny)
                    Spacer(Modifier.height(36.dp))
                    Text(
                        stringResource(if (Build.VERSION.SDK_INT >= 31) R.string.nearby_explanation else R.string.legacy_explanation),
                        Modifier.padding(horizontal = 4.dp), color = Style.muted, style = Style.body
                    )
                }
            }
        }
    }
}

@Composable
private fun AccessPrompt(onAllow: () -> Unit, onDeny: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp))
            .padding(top = 30.dp, bottom = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(painterResource(R.drawable.ic_nearby_bluetooth), null, Modifier.size(46.dp))
        Spacer(Modifier.height(25.dp))
        Text(
            stringResource(if (Build.VERSION.SDK_INT >= 31) R.string.nearby_question else R.string.legacy_question),
            Modifier.padding(horizontal = 20.dp).semantics { heading() },
            style = Style.promptQuestion, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(37.dp))
        OnboardingButton(R.string.nearby_allow, primary = true, onClick = onAllow)
        Spacer(Modifier.height(12.dp))
        OnboardingButton(
            R.string.nearby_deny, primary = false, onClick = onDeny,
            containerColor = Style.promptTint
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 320, heightDp = 640, fontScale = 1.3f)
@Composable
private fun NearbyDevicesPreview() {
    NearbyDevicesScreen({}, {}, {})
}
