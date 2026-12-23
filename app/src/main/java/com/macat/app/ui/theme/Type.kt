package com.macat.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.macat.app.R

/**
 * Fredoka (display & headings) and Nunito (body), bundled as one static file per weight.
 * Not variable fonts: those need the device to apply the wght axis at runtime, and without it
 * the text drops to the files' default weight (Nunito 200, Fredoka 300).
 */
val Fredoka = FontFamily(
    Font(R.font.fredoka_medium, FontWeight(500)),
    Font(R.font.fredoka_semibold, FontWeight(600)),
    Font(R.font.fredoka_bold, FontWeight(700)),
)
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight(400)),
    Font(R.font.nunito_semibold, FontWeight(600)),
    Font(R.font.nunito_bold, FontWeight(700)),
    Font(R.font.nunito_extrabold, FontWeight(800)),
)

/** Type scale (DESIGN_SYSTEM.md §5.2). */
object MacatType {
    val display = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.5).sp)
    val headlineLg = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.25).sp)
    val headlineMd = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp)
    val titleLg = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp)
    val titleMd = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 22.sp)
    val bodyLg = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyMd = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp)
    val labelLg = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = 0.2.sp)
    val labelMd = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.2.sp)
    val labelSm = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp)
    val caption = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp)
    val numberXl = TextStyle(fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, fontFeatureSettings = "tnum")
}

val MacatTypography = Typography(
    displayLarge = MacatType.display,
    headlineLarge = MacatType.headlineLg,
    headlineMedium = MacatType.headlineMd,
    titleLarge = MacatType.titleLg,
    titleMedium = MacatType.titleMd,
    bodyLarge = MacatType.bodyLg,
    bodyMedium = MacatType.bodyMd,
    labelLarge = MacatType.labelLg,
    labelMedium = MacatType.labelMd,
    labelSmall = MacatType.labelSm,
)
