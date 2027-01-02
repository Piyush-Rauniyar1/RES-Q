package com.resq.app.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.resq.app.R
import com.resq.app.ui.onboarding.OnboardingStyle

@Composable
internal fun OnboardingTopBar(
    @StringRes title: Int,
    onBack: () -> Unit,
    @DrawableRes backIcon: Int = R.drawable.ic_resq_back
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White) {
                Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(backIcon), stringResource(R.string.access_back),
                        tint = Color.Unspecified)
                }
            }
        }
        Spacer(Modifier.width(13.dp))
        Text(stringResource(title), style = OnboardingStyle.header)
    }
}
