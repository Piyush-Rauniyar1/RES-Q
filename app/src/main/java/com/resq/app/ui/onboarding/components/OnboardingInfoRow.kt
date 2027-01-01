package com.resq.app.ui.onboarding.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.resq.app.ui.onboarding.OnboardingStyle as Style

@Composable
internal fun OnboardingInfoRow(@DrawableRes icon: Int, @StringRes title: Int, @StringRes detail: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp), color = Color.White, contentColor = Style.ink
    ) {
        Row(
            Modifier.padding(start = 17.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(18.dp))
            Column(Modifier.padding(top = 17.dp, bottom = 23.dp)) {
                Text(stringResource(title), style = Style.infoTitle)
                Spacer(Modifier.height(7.dp))
                Text(stringResource(detail), color = Style.muted, style = Style.infoDetail)
            }
        }
    }
}
