package com.macat.app.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.macat.app.R
import com.macat.app.container
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.Maco
import com.macat.app.ui.components.MacoMood
import com.macat.app.ui.components.PageDots
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

/** 01 Splash — honey, dot grid, paw trail, MauMau pops in. */
@Composable
fun SplashScreen(onDone: (onboarded: Boolean) -> Unit) {
    val context = LocalContext.current
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, MacatMotion.bouncy())
        val settings = context.container.settings.settings.first()
        delay(700)
        onDone(settings.onboarded)
    }
    Box(Modifier.fillMaxSize().dotGrid(MacatPalette.Honey400, MacatPalette.Honey300)) {
        // Paw trail (positions from the Figma frame, 402-wide)
        listOf(Triple(40, 140, 36), Triple(80, 190, 32), Triple(300, 700, 34), Triple(340, 750, 37), Triple(60, 760, 38)).forEach { (x, y, s) ->
            Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Ink900.copy(alpha = 0.08f),
                modifier = Modifier.offset(x.dp, y.dp).size(s.dp))
        }
        Column(
            Modifier.align(Alignment.Center).graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = ((pop.value - 0.6f) / 0.4f).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Maco(MacoMood.Peek, width = 230.dp)
            Spacer(Modifier.height(20.dp))
            Text("MaCat", style = MacatType.display.copy(fontSize = 46.sp, lineHeight = 46.sp), color = MacatPalette.Ink900)
            Spacer(Modifier.height(20.dp))
            Text("Potret kucing. Jadi stiker. Bagikan!", style = MacatType.bodyLg, color = MacatPalette.Ink900)
        }
    }
}

private data class OnboardPage(@DrawableRes val ill: Int, val title: String, val body: String)

private val pages = listOf(
    OnboardPage(R.drawable.ill_onboard_1, "Potret kucing di mana aja", "Kucing rumah, kucing jalanan, kucing tetangga. Jepret aja, MaCat yang urus sisanya."),
    OnboardPage(R.drawable.ill_onboard_2, "Kucingnya otomatis jadi stiker", "Diproses langsung di HP kamu, cepat dan privat. Nggak ada foto yang diunggah."),
    OnboardPage(R.drawable.ill_onboard_3, "Kolase bulanan, siap pamer", "Susun 6 kucing favorit bulan ini, lalu bagikan ke Instagram atau WhatsApp."),
)

/** 02–04 Onboarding (3 pages, parallax: illustration 1×, text 0.6×). */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    fun finish() = scope.launch { context.container.settings.setOnboarded(); onFinish() }

    Box(Modifier.fillMaxSize().dotGrid()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            HorizontalPager(pager, Modifier.weight(1f)) { page ->
                val p = pages[page]
                val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    Spacer(Modifier.height(16.dp))
                    Image(
                        painterResource(p.ill), null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(370f / 440f),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.height(64.dp))
                    Column(Modifier.graphicsLayer { translationX = offset * size.width * 0.4f; alpha = 1f - offset.absoluteValue }) {
                        Text(p.title, style = MacatType.headlineLg, color = MacatPalette.Ink900)
                        Spacer(Modifier.height(12.dp))
                        Text(p.body, style = MacatType.bodyMd.copy(lineHeight = 24.sp), color = MacatPalette.Ink500)
                    }
                }
            }
            val last = pager.currentPage == pages.lastIndex
            ChunkyButton(
                text = if (last) "Mulai Memotret" else "Lanjut",
                onClick = { if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                kind = if (last) ButtonKind.Primary else ButtonKind.Strong,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
            )
        }
        // Dots sit under the illustration and stay put while pages swipe.
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding()) {
            val illustrationH = (maxWidth - 32.dp) * (440f / 370f)
            PageDots(pages.size, pager.currentPage, Modifier.padding(start = 16.dp, top = 16.dp + illustrationH + 28.dp))
            if (pager.currentPage < pages.lastIndex) {
                TextAction("Lewati", { finish() }, Modifier.align(Alignment.TopEnd).padding(top = 22.dp, end = 20.dp))
            }
        }
    }
}

/** 05 Izin Kamera */
@Composable
fun CameraPermissionScreen(onGranted: () -> Unit, onLater: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted() else onLater()
    }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) onGranted()
    }
    Box(Modifier.fillMaxSize().dotGrid()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.6f))
            Box {
                Maco(MacoMood.Curious, width = 220.dp)
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = 24.dp).size(52.dp)
                        .background(MacatPalette.Ink900, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_tab_camera), null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            }
            Spacer(Modifier.height(40.dp))
            Text("Boleh pinjam kameranya?", style = MacatType.headlineLg, color = MacatPalette.Ink900, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                "MaCat butuh kamera buat memotret kucing. Fotonya disimpan di Galeri kamu (album \"MaCat\").",
                style = MacatType.bodyMd.copy(lineHeight = 24.sp), color = MacatPalette.Ink500, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(32.dp))
            ChunkyCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Benefit(R.drawable.ic_paw, MacatPalette.Orange100, MacatPalette.Orange400, "Diproses di HP, tanpa internet")
                    Benefit(R.drawable.ic_heart_paw, MacatPalette.Pink100, MacatPalette.Pink400, "Foto tidak diunggah ke server mana pun")
                    Benefit(R.drawable.ic_image, MacatPalette.Sky100, MacatPalette.Sky500, "Impor foto lama tanpa izin galeri penuh")
                }
            }
            Spacer(Modifier.weight(1f))
            ChunkyButton("Izinkan Kamera", { launcher.launch(Manifest.permission.CAMERA) }, Modifier.fillMaxWidth())
            TextAction("Nanti saja", onLater, Modifier.padding(bottom = 12.dp))
        }
    }
}

@Composable
private fun Benefit(@DrawableRes icon: Int, bg: Color, fg: Color, text: String) {
    Row(
        Modifier.fillMaxWidth().background(MacatPalette.White, RoundedCornerShape(12.dp)).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(bg, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MacatType.bodyMd, color = MacatPalette.Ink900)
    }
}
