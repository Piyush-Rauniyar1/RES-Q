package com.resq.app.ui.onboarding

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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.resq.app.R
import com.resq.app.ui.onboarding.OnboardingStyle as Style
import com.resq.app.ui.onboarding.components.OnboardingButton
import com.resq.app.ui.onboarding.components.OnboardingTopBar

@Composable
fun BluetoothUnavailableScreen(
    onBack: () -> Unit,
    onViewSavedActivity: () -> Unit,
    onReviewAccess: () -> Unit,
    onBackToIntroduction: () -> Unit,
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
                        OnboardingTopBar(R.string.unavailable_header, onBack, R.drawable.ic_unavailable_back)
                    }
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(57.dp))
                        SosUnavailableCard()
                        Spacer(Modifier.height(32.dp))
                        SavedActivityRow(onViewSavedActivity)
                        Spacer(Modifier.height(61.dp))
                        Text(
                            stringResource(R.string.unavailable_notice),
                            Modifier.padding(horizontal = 4.dp), color = Style.muted, style = Style.body
                        )
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 24.dp)) {
                    OnboardingButton(R.string.unavailable_review, primary = true, onClick = onReviewAccess)
                    Spacer(Modifier.height(12.dp))
                    OnboardingButton(R.string.unavailable_intro, primary = false, onClick = onBackToIntroduction)
                }
            }
        }
    }
}

@Composable
private fun SosUnavailableCard() {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = Style.ink) {
        Column(Modifier.padding(top = 18.dp, bottom = 33.dp)) {
            Row(Modifier.padding(start = 18.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_unavailable_bt), null, Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    stringResource(R.string.unavailable_title), Modifier.semantics { heading() },
                    color = Color.White, style = Style.statusTitle
                )
            }
            Spacer(Modifier.height(13.dp))
            Text(
                stringResource(R.string.unavailable_message), Modifier.padding(horizontal = 19.dp),
                color = Style.statusText, style = Style.statusBody
            )
        }
    }
}

@Composable
private fun SavedActivityRow(onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp), color = Color.White, contentColor = Style.ink
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 15.dp, top = 16.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).background(Style.promptTint, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(painterResource(R.drawable.ic_unavailable_history), null, Modifier.size(22.dp))
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.unavailable_activity), style = Style.action)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.unavailable_records), color = Style.muted, style = Style.recordDetail)
            }
            Image(painterResource(R.drawable.ic_unavailable_arrow), null, Modifier.size(20.dp))
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 320, heightDp = 640, fontScale = 1.3f)
@Composable
private fun BluetoothUnavailablePreview() {
    BluetoothUnavailableScreen({}, {}, {}, {})
}
