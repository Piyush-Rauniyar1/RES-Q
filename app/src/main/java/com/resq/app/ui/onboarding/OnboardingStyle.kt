package com.resq.app.ui.onboarding

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.resq.app.R

// Keep the prototype palette independent of system dynamic colours.
internal object OnboardingStyle {
    val background = Color(0xFFF4F7FB)
    val primary = Color(0xFF164EDC)
    val ink = Color(0xFF102541)
    val muted = Color(0xFF475369)
    val badge = Color(0xFFE6ECF4)
    val sky = Color(0xFFEAF1FF)

    @OptIn(ExperimentalTextApi::class)
    private fun inter(weight: FontWeight) = Font(
        R.font.inter_variable,
        weight = weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
    )

    private val family = FontFamily(
        inter(FontWeight.Normal), inter(FontWeight.SemiBold), inter(FontWeight.Bold)
    )

    private fun style(size: Int, height: Int, weight: FontWeight) = TextStyle(
        fontFamily = family, fontWeight = weight, fontSize = size.sp,
        lineHeight = height.sp, letterSpacing = 0.sp
    )

    val brand = style(22, 30, FontWeight.Bold)
    val tag = style(11, 15, FontWeight.Bold)
    val caption = style(13, 20, FontWeight.SemiBold)
    val heading = style(37, 43, FontWeight.Bold).copy(letterSpacing = (-0.03).em)
    val accessHeading = heading.copy(fontSize = 36.sp)
    val header = style(20, 27, FontWeight.Bold)
    val infoTitle = style(17, 23, FontWeight.Bold)
    val infoDetail = style(14, 19, FontWeight.Normal)
    val body = style(14, 21, FontWeight.Normal)
    val promptTint = Color(0xFFE5EDFF)
    val promptQuestion = style(21, 29, FontWeight.Bold)
    val statusTitle = style(19, 26, FontWeight.Bold)
    val statusBody = style(15, 22, FontWeight.Normal)
    val statusText = Color(0xFFDCE9FF)
    val recordDetail = style(13, 18, FontWeight.Normal)
    val action = style(16, 22, FontWeight.SemiBold)
}
