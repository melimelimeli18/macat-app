package com.macat.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Primitive palette (DESIGN_SYSTEM.md §4.1). */
object MacatPalette {
    val Honey50 = Color(0xFFFFF8E6); val Honey100 = Color(0xFFFFEFC2); val Honey200 = Color(0xFFFFE08A)
    val Honey300 = Color(0xFFFFD054); val Honey400 = Color(0xFFFDBF2D); val Honey500 = Color(0xFFF5A800)
    val Honey600 = Color(0xFFD98C00); val Honey700 = Color(0xFFA86800)

    val Pink50 = Color(0xFFFFF0F4); val Pink100 = Color(0xFFFFD9E4); val Pink200 = Color(0xFFFFB8CB)
    val Pink300 = Color(0xFFFF8FA8); val Pink400 = Color(0xFFF7678A); val Pink500 = Color(0xFFE5476E)
    val Pink700 = Color(0xFFA82850)

    val Orange100 = Color(0xFFFFE6C7); val Orange300 = Color(0xFFFFB35C); val Orange400 = Color(0xFFF7951E)
    val Orange500 = Color(0xFFE57A00); val Orange700 = Color(0xFFA35300)

    val Green100 = Color(0xFFD7F7DF); val Green300 = Color(0xFF6EDC8C); val Green400 = Color(0xFF2FC75A)
    val Green500 = Color(0xFF1FA847); val Green700 = Color(0xFF13702F)

    val Sky100 = Color(0xFFDCEBFF); val Sky300 = Color(0xFF8EBCF7); val Sky400 = Color(0xFF6AA8F5)
    val Sky500 = Color(0xFF3F87E6); val Sky700 = Color(0xFF1F57A8)

    val Whisker = Color(0xFFFFE24A); val StarYellow = Color(0xFFFFEB4D); val Blush = Color(0xFFF08A9B)
    val Cherry = Color(0xFFF04452); val Cherry600 = Color(0xFFC92A38); val Grape = Color(0xFFA98BF5)

    val Cream50 = Color(0xFFFFFCF7); val Cream100 = Color(0xFFFFF6EA); val Cream200 = Color(0xFFFBEBD6)
    val Cream300 = Color(0xFFF2DDC2)
    val Ink300 = Color(0xFFC7BAB2); val Ink400 = Color(0xFF9C8F88); val Ink500 = Color(0xFF6F625C)
    val Ink700 = Color(0xFF3D3134); val Ink900 = Color(0xFF231A1F)
    val White = Color(0xFFFFFFFF)
    val ShadowInk = Color(0x59000000) // black @ 35%
    val SoftShadow = Color(0x1A7A4A10) // #7A4A10 @ 10%

    // Lime theme (Figma "03 Screens"): lime header with a green dot grid over a mint page.
    val Lime = Color(0xFF66BA04)
    val LimeDot = Color(0xFF68CE6B)
    val Mint = Color(0xFFD5FFE1)
    val Green200 = Color(0xFFB6EFC4)
    /** Soft drop shadow under cards on the mint page (#12702E @ ~20%). */
    val GreenGlow = Color(0x3312702E)
    /** Bottom nav shadow (#124D24 @ 26%). */
    val NavGlow = Color(0x42124D24)
    val Pink100b = Color(0xFFFFD9E4)
    val Sky50 = Color(0xFFDCEBFF)
}

/** Semantic tokens (DESIGN_SYSTEM.md §4.2). */
@Immutable
data class MacatColors(
    val bgApp: Color, val bgPattern: Color, val bgHeader: Color,
    val surfaceCard: Color, val surfaceRaised: Color, val surfaceSunken: Color,
    val borderSoft: Color,
    val textPrimary: Color, val textSecondary: Color, val textTertiary: Color,
    val actionPrimary: Color, val actionPrimaryShadow: Color,
    val actionStrong: Color, val actionStrongShadow: Color,
    val actionBrand: Color, val actionBrandShadow: Color,
    val danger: Color, val dangerShadow: Color,
    val accentFun: Color, val accentEnergy: Color,
)

val LightMacatColors = with(MacatPalette) {
    MacatColors(
        bgApp = Cream100, bgPattern = Cream200, bgHeader = Honey400,
        surfaceCard = Cream50, surfaceRaised = White, surfaceSunken = Cream200,
        borderSoft = Cream300,
        textPrimary = Ink900, textSecondary = Ink500, textTertiary = Ink400,
        actionPrimary = Green400, actionPrimaryShadow = Green500,
        actionStrong = Ink900, actionStrongShadow = ShadowInk,
        actionBrand = Honey400, actionBrandShadow = Honey500,
        danger = Cherry, dangerShadow = Cherry600,
        accentFun = Pink300, accentEnergy = Orange400,
    )
}
