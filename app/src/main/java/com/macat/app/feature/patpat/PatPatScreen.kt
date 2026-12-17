package com.macat.app.feature.patpat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.macat.app.R
import com.macat.app.container
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.MacatTag
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

/** One cat you can pat: Maco the mascot first, then every transparent sticker (filePath) the user caught. */
private data class PatCat(val key: String, val name: String, val stickerPath: String?)

/** PatPat tab: choose a cat with the arrows, it sits in an empty cat bed, and the hand pats its head. */
@Composable
fun PatPatScreen() {
    val context = LocalContext.current
    val stickers by remember { context.container.repo.observeStickers() }.collectAsState(emptyList())
    val cats = remember(stickers) {
        listOf(PatCat("maco", "MauMau", null)) + stickers.mapIndexed { i, s ->
            PatCat("s${s.id}", s.catName?.takeIf { it.isNotBlank() } ?: "Kucing #${stickers.size - i}", s.filePath)
        }
    }
    var index by rememberSaveable { mutableIntStateOf(0) }
    if (index >= cats.size) index = 0
    var direction by remember { mutableIntStateOf(1) }
    val cat = cats[index]
    // Pat counts live in DataStore, so they survive closing the app and clearing it from RAM.
    val settings = context.container.settings
    val pats by remember { settings.patCounts }.collectAsState(emptyMap())
    val hearts = remember { mutableStateListOf<Long>() }
    var heartSeq by remember { mutableStateOf(0L) }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val press = remember { Animatable(0f) } // 0 = hand hovering, 1 = hand on the head

    fun move(step: Int) {
        if (cats.size < 2) return
        direction = step
        index = (index + step).mod(cats.size)
    }

    fun pat() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val patKey = cat.key
        repeat(3) { hearts += heartSeq++ }
        scope.launch { settings.incrementPat(patKey) }
        scope.launch {
            repeat(2) {
                press.animateTo(1f, tween(110, easing = FastOutSlowInEasing))
                press.animateTo(0f, tween(150, easing = FastOutSlowInEasing))
            }
        }
    }

    Column(
        Modifier.fillMaxSize().dotGrid().statusBarsPadding().padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("PatPat", style = MacatType.headlineLg, color = MacatPalette.Ink900)
            Text("Pilih kucing, lalu uyeluyeluyel!", style = MacatType.bodyMd, color = MacatPalette.Ink500)
        }

        Spacer(Modifier.weight(1f))

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChunkyIconButton(R.drawable.ic_chevron_left, "Kucing sebelumnya", { move(-1) })
            BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val w = maxWidth.coerceAtMost(320.dp)
                CatStage(
                    width = w,
                    cat = cat,
                    catKey = index,
                    direction = direction,
                    press = press.value,
                    hearts = hearts,
                    onHeartDone = { hearts.remove(it) },
                    onPat = ::pat,
                )
            }
            ChunkyIconButton(R.drawable.ic_chevron_right, "Kucing berikutnya", { move(1) })
        }

        Spacer(Modifier.height(8.dp))
        Text(cat.name, style = MacatType.labelLg, color = MacatPalette.Ink900)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacatTag("${index + 1} / ${cats.size}", bg = MacatPalette.Cream200, fg = MacatPalette.Ink500)
            MacatTag("Dielus ${pats[cat.key] ?: 0}x", bg = MacatPalette.Pink100, fg = MacatPalette.Pink700, icon = R.drawable.ic_tab_patpat)
        }
        if (cats.size == 1) {
            Spacer(Modifier.height(6.dp))
            Text("Tangkap kucing di Kamera supaya bisa dielus juga", style = MacatType.caption, color = MacatPalette.Ink400)
        }

        Spacer(Modifier.weight(1f))

        ChunkyButton(
            text = "Pat the Cat",
            onClick = ::pat,
            kind = ButtonKind.Brand,
            height = 68.dp,
            textStyle = MacatType.headlineLg.copy(fontSize = 26.sp),
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        )
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * The bed is split in two layers so the cat sits *inside* it: back rim + cushion, then the cat,
 * then the front wall covering the cat's belly. The hand hovers over the cat's head and pats down.
 */
@Composable
private fun CatStage(
    width: Dp,
    cat: PatCat,
    catKey: Int,
    direction: Int,
    press: Float,
    hearts: List<Long>,
    onHeartDone: (Long) -> Unit,
    onPat: () -> Unit,
) {
    // Geometry copied from Figma frame "23 PatPat" > cat-stage (290 x 313 units).
    val u = width / 290f
    val height = u * 313f
    val bedH = u * 181f
    val catW = width * 0.66f
    val catH = u * 162f
    val catBottomInset = u * (313f - 264f) // cat's bottom sits just under the bed's front edge
    val handW = u * 114.014f
    val handH = u * 95.587f
    val handCx = 102.46f // hand centre in stage units
    val handCy = 100.32f

    val hover = rememberInfiniteTransition(label = "hover")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob").value

    Box(
        Modifier.size(width, height).clickable(indication = null, interactionSource = null, onClick = onPat),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Image(painterResource(R.drawable.patpat_bed_back), null, Modifier.size(width, bedH), contentScale = ContentScale.FillBounds)

        AnimatedContent(
            targetState = catKey,
            transitionSpec = {
                (slideInHorizontally(tween(260)) { it * direction / 2 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it * direction / 2 } + fadeOut(tween(160)))
            },
            modifier = Modifier.padding(bottom = catBottomInset),
            label = "cat",
        ) { _ ->
            Box(
                Modifier.size(catW, catH).graphicsLayer {
                    // Squash flat under the hand.
                    scaleY = 1f - 0.24f * press
                    scaleX = 1f + 0.16f * press
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (cat.stickerPath != null) {
                    AsyncImage(
                        model = File(cat.stickerPath),
                        contentDescription = cat.name,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painterResource(R.drawable.maco_happy), "MauMau",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        Image(painterResource(R.drawable.patpat_bed_front), null, Modifier.size(width, bedH), contentScale = ContentScale.FillBounds)

        hearts.forEach { id -> key(id) { FloatingHeart(Modifier.align(Alignment.Center).offset(y = -catH * 0.2f), onDone = { onHeartDone(id) }) } }

        // Hand placed and rotated like Figma (-163°); bobs while waiting, presses onto the head when patting.
        Image(
            painterResource(R.drawable.patpat_hand), null,
            Modifier
                .align(Alignment.TopStart)
                .offset(
                    x = u * (handCx + 16f * press) - handW / 2,
                    y = u * (handCy + 22f * press) - handH / 2 - 6.dp * hover,
                )
                .size(handW, handH)
                .graphicsLayer { rotationZ = -163.07f + 12f * press },
            contentScale = ContentScale.FillBounds,
        )
    }
}

@Composable
private fun FloatingHeart(modifier: Modifier, onDone: () -> Unit) {
    val dx = remember { Random.nextInt(-90, 90).toFloat() }
    val size = remember { Random.nextInt(18, 30).dp }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(Random.nextInt(800, 1200), easing = FastOutSlowInEasing))
        onDone()
    }
    Icon(
        painterResource(R.drawable.ic_tab_patpat), null,
        tint = MacatPalette.Pink400,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationX = dx.dp.toPx() * t.value
                translationY = -120.dp.toPx() * t.value
                alpha = 1f - t.value
                val s = 0.6f + 0.6f * t.value
                scaleX = s; scaleY = s
            },
    )
}
