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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.resq.app.R
import com.resq.app.ui.onboarding.components.OnboardingButton
import com.resq.app.ui.onboarding.OnboardingStyle as Style

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onExploreOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density)
    val topGap = (51.dp - with(density) { topInset.toDp() }).coerceIn(8.dp, 27.dp)
    Surface(modifier.fillMaxSize(), color = Style.background, contentColor = Style.ink) {
        BoxWithConstraints(
            modifier = Modifier.safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Keep actions near the bottom on tall phones and scroll when text needs more room.
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(horizontal = 20.dp).padding(top = topGap, bottom = 21.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Branding()
                    Spacer(Modifier.height(31.dp))
                    RelayIllustration()
                    Spacer(Modifier.height(27.dp))
                    Text(
                        stringResource(R.string.onboarding_title),
                        Modifier.padding(start = 3.dp).semantics { heading() },
                        style = Style.heading
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        stringResource(R.string.onboarding_description),
                        Modifier.padding(horizontal = 4.dp), color = Style.muted, style = Style.body
                    )
                    Spacer(Modifier.height(33.dp))
                    Text(
                        stringResource(R.string.onboarding_disclaimer),
                        Modifier.padding(horizontal = 4.dp), color = Style.muted, style = Style.body
                    )
                }
                Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OnboardingButton(R.string.onboarding_start, primary = true, onClick = onGetStarted)
                    OnboardingButton(R.string.onboarding_offline, primary = false, onClick = onExploreOffline)
                }
            }
        }
    }
}

@Composable
private fun Branding() {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.ic_resq_pulse), null,
                Modifier.size(34.dp).background(Style.primary, RoundedCornerShape(11.dp)).padding(4.dp)
            )
            Text(stringResource(R.string.app_name), Modifier.padding(start = 9.dp), style = Style.brand)
        }
        Box(
            Modifier.padding(top = 4.dp).widthIn(min = 117.dp).heightIn(min = 26.dp)
                .background(Style.badge, RoundedCornerShape(13.dp)).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.onboarding_prototype), color = Style.muted, style = Style.tag)
        }
    }
}

@Composable
private fun RelayIllustration() {
    val description = stringResource(R.string.onboarding_illustration)
    BoxWithConstraints(
        Modifier.padding(horizontal = 4.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).background(Style.sky)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        val labels = listOf(R.string.onboarding_sos, R.string.onboarding_relay, R.string.onboarding_receiver)
        val artWidth = maxWidth
        val overlay = artWidth >= 300.dp * LocalDensity.current.fontScale
        Column {
            Box {
                Image(
                    painterResource(R.drawable.onboarding_relay_illustration), null,
                    Modifier.fillMaxWidth().aspectRatio(342f / 268f)
                )
                if (overlay) {
                    Row(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .padding(horizontal = artWidth * 0.12f, vertical = artWidth * 0.07f)
                    ) {
                        labels.forEach { label ->
                            Text(
                                stringResource(label), Modifier.weight(1f), color = Color.White,
                                textAlign = TextAlign.Center, style = Style.caption
                            )
                        }
                    }
                }
            }
            // Keep enlarged captions clear of the phones and dotted route.
            if (!overlay) {
                FlowRow(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                ) {
                    labels.forEach { Text(stringResource(it), style = Style.caption) }
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 320, heightDp = 640, fontScale = 1.5f)
@Composable
private fun WelcomePreview() {
    WelcomeScreen(onGetStarted = {}, onExploreOffline = {})
}
