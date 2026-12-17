package com.macat.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

object MacatRadius {
    val xs = 8.dp; val sm = 12.dp; val md = 16.dp; val lg = 20.dp
    val xl = 28.dp; val xxl = 36.dp
}

object MacatSpacing {
    val s1 = 4.dp; val s2 = 8.dp; val s3 = 12.dp; val s4 = 16.dp
    val s5 = 20.dp; val s6 = 24.dp; val s8 = 32.dp; val s10 = 40.dp
}

object MacatMotion {
    const val Instant = 80; const val Fast = 150; const val Base = 250
    const val Slow = 400; const val Playful = 600

    val EaseStandard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EaseEnter = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EaseExit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val EaseOvershoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    fun <T> bouncy() = spring<T>(dampingRatio = 0.5f, stiffness = 400f)
    fun <T> playful() = spring<T>(dampingRatio = 0.65f, stiffness = 300f)
    fun <T> snappy() = spring<T>(dampingRatio = 0.8f, stiffness = 700f)
    fun <T> gentle() = spring<T>(dampingRatio = 1f, stiffness = 200f)
}

val LocalMacatColors = staticCompositionLocalOf { LightMacatColors }
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun MacatTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(
        LocalMacatColors provides LightMacatColors,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = MacatPalette.Green400, onPrimary = MacatPalette.White,
                secondary = MacatPalette.Honey400, onSecondary = MacatPalette.Ink900,
                tertiary = MacatPalette.Pink300,
                background = MacatPalette.Cream100, onBackground = MacatPalette.Ink900,
                surface = MacatPalette.Cream50, onSurface = MacatPalette.Ink900,
                error = MacatPalette.Cherry,
            ),
            typography = MacatTypography,
            content = content,
        )
    }
}

object MacatTheme {
    val colors: MacatColors @Composable get() = LocalMacatColors.current
    val reduceMotion: Boolean @Composable get() = LocalReduceMotion.current
}
