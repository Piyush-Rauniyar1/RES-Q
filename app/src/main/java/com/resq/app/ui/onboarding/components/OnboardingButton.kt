package com.resq.app.ui.onboarding.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.resq.app.ui.onboarding.OnboardingStyle

@Composable
internal fun OnboardingButton(
    @StringRes label: Int,
    primary: Boolean,
    onClick: () -> Unit,
    containerColor: Color = if (primary) OnboardingStyle.primary else Color.White
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = if (primary) Color.White else OnboardingStyle.primary
        )
    ) {
        Text(stringResource(label), style = OnboardingStyle.action, textAlign = TextAlign.Center)
    }
}
