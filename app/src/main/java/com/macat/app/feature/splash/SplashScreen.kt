package com.macat.app.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.macat.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Road colour under the illustration (Figma "Splash" frame background); the system splash uses the same grey. */
private val SplashRoad = Color(0xFF7E7B7E)

/** How long the start screen stays up, so the art can be enjoyed. */
private const val SPLASH_MS = 4000
private const val FADE_MS = 450

/** Start screen: the first thing after tapping the app icon. MauMau on a sunny sidewalk, then into the app. */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val fade = remember { Animatable(0f) }
    // Slow zoom towards MauMau over the whole splash, so the art feels alive rather than frozen.
    val zoom = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        launch { zoom.animateTo(1.05f, tween(SPLASH_MS, easing = LinearEasing)) }
        fade.animateTo(1f, tween(FADE_MS))
        delay((SPLASH_MS - FADE_MS).toLong())
        onDone()
    }
    Box(Modifier.fillMaxSize().background(SplashRoad)) {
        // 402 x 713 illustration (wordmark included), pinned to the top and filling the width like in Figma.
        Image(
            painterResource(R.drawable.ill_splash), "MaCat",
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).graphicsLayer {
                alpha = fade.value
                scaleX = zoom.value; scaleY = zoom.value
                transformOrigin = TransformOrigin(0.5f, 0.7f)
            },
        )
    }
}
