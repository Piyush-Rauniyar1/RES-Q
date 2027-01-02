package com.resq.app.ui.onboarding

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.resq.app.R
import com.resq.app.ui.onboarding.components.OnboardingButton
import com.resq.app.ui.onboarding.components.OnboardingInfoRow
import com.resq.app.ui.onboarding.components.OnboardingTopBar
import com.resq.app.ui.onboarding.OnboardingStyle as Style

@Composable
fun BluetoothAccessScreen(
    onBack: () -> Unit,
    onReviewPermission: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val top = (45.dp - insets.calculateTopPadding()).coerceAtLeast(4.dp)
    val bottom = (45.dp - insets.calculateBottomPadding()).coerceAtLeast(12.dp)
    Surface(modifier.fillMaxSize(), color = Style.background, contentColor = Style.ink) {
        BoxWithConstraints(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(top = top, bottom = bottom),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Box(Modifier.padding(horizontal = 14.dp)) {
                        OnboardingTopBar(R.string.access_header, onBack)
                    }
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(41.dp))
                        Text(
                            stringResource(R.string.access_title),
                            Modifier.semantics { heading() },
                            style = Style.accessHeading
                        )
                        Spacer(Modifier.height(27.dp))
                        Text(
                            stringResource(if (Build.VERSION.SDK_INT >= 31) R.string.access_description else R.string.access_legacy),
                            Modifier.padding(horizontal = 4.dp), color = Style.muted, style = Style.body
                        )
                        Spacer(Modifier.height(40.dp))
                        OnboardingInfoRow(R.drawable.ic_resq_signal, R.string.access_receive,
                            R.string.access_receive_detail)
                        Spacer(Modifier.height(12.dp))
                        OnboardingInfoRow(R.drawable.ic_resq_bluetooth, R.string.access_relay,
                            R.string.access_relay_detail)
                        Spacer(Modifier.height(41.dp))
                        Text(
                            stringResource(R.string.access_settings),
                            Modifier.padding(horizontal = 4.dp), color = Style.muted, style = Style.body
                        )
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 24.dp)) {
                    OnboardingButton(R.string.access_review, primary = true, onClick = onReviewPermission)
                    Spacer(Modifier.height(12.dp))
                    OnboardingButton(R.string.access_skip, primary = false, onClick = onContinueOffline)
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 320, heightDp = 640, fontScale = 1.3f)
@Composable
private fun BluetoothAccessPreview() {
    BluetoothAccessScreen({}, {}, {})
}
