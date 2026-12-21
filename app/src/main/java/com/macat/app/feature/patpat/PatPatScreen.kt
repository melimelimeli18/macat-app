package com.macat.app.feature.patpat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.macat.app.data.db.displayName
import com.macat.app.R
import com.macat.app.container
import com.macat.app.data.CatFood
import com.macat.app.data.NotEnoughFishException
import com.macat.app.data.PatPatStore
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.DashedCircle
import com.macat.app.ui.components.LimeHeader
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.MacatToast
import com.macat.app.ui.components.SpeechBubble
import com.macat.app.ui.components.StickerCutout
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.ceil
import kotlin.random.Random

/** A filled PatPat slot. */
private data class PatCat(val key: String, val name: String, val stickerPath: String?)

@Suppress("UNUSED_PARAMETER")
private fun stickerName(s: StickerWithPhoto, all: List<StickerWithPhoto>): String = s.displayName

/**
 * 24–28b PatPat: MauMau lives in slot 1, the user's chosen cats in the other slots.
 * Cats get hungry (food bought with fish from new photos) and love being patted on the head.
 */
@Composable
fun PatPatScreen(onOpenCamera: () -> Unit = {}) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val stickers by remember { c.repo.observeStickers() }.collectAsState(emptyList())
    val data by remember { c.patPat.data }.collectAsState(null)
    val pats by remember { c.settings.patCounts }.collectAsState(emptyMap())
    LaunchedEffect(Unit) { c.patPat.ensureMauMau() }

    // "Now", refreshed every minute so hunger counts down while the screen is open.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); now = System.currentTimeMillis() } }
    LaunchedEffect(data) { now = System.currentTimeMillis() }

    val d = data ?: return Box(Modifier.fillMaxSize().dotGrid())
    val slotCount = PatPatStore.slotCount(stickers.size)
    val byKey = remember(stickers) { stickers.associateBy { "s${it.id}" } }
    // Slot 0 is MauMau; slot i ≥ 1 is d.slots[i - 1], empty when unset or the sticker was deleted.
    val slots: List<PatCat?> = List(slotCount) { i ->
        if (i == 0) PatCat(PatPatStore.MAUMAU, "MauMau", null)
        else d.slots.getOrNull(i - 1)?.let { k -> byKey[k]?.let { PatCat(k, stickerName(it, stickers), it.filePath) } }
    }
    var index by rememberSaveable { mutableIntStateOf(0) }
    if (index >= slots.size) index = slots.size - 1
    var direction by remember { mutableIntStateOf(1) }
    val cat = slots[index]

    var showFood by remember { mutableStateOf(false) }
    var showPick by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    val hearts = remember { mutableStateListOf<Long>() }
    var heartSeq by remember { mutableLongStateOf(0L) }
    val haptic = LocalHapticFeedback.current
    val press = remember { Animatable(0f) } // 0 = hand hovering, 1 = hand on the head

    fun move(step: Int) {
        val next = index + step
        if (next !in slots.indices) return
        direction = step
        index = next
    }

    fun pat(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        repeat(3) { hearts += heartSeq++ }
        scope.launch { c.settings.incrementPat(key) }
        scope.launch {
            repeat(2) {
                press.animateTo(1f, tween(110, easing = FastOutSlowInEasing))
                press.animateTo(0f, tween(150, easing = FastOutSlowInEasing))
            }
        }
    }

    val fullUntil = cat?.let { d.fullUntil[it.key] } ?: 0L
    val hungry = cat != null && fullUntil <= now

    Box(Modifier.fillMaxSize().dotGrid()) {
        LimeHeader(574.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 120.dp)) {
            // Title + fish balance (Figma y 52 / 62 under a 40 dp status bar).
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("PatPat", style = MacatType.headlineLg, color = MacatPalette.White)
                    Text("Kasih makan, lalu elus kepalanya!", style = MacatType.bodyMd, color = MacatPalette.White)
                }
                FishBalance(d.fish, Modifier.padding(top = 10.dp), white = true)
            }
            // Cat picker: arrows + stage (290 × 313), y 112.
            Box(Modifier.fillMaxWidth().padding(top = 3.dp).height(313.dp)) {
                ChunkyIconButton(
                    R.drawable.ic_chevron_left, "Slot sebelumnya", { move(-1) },
                    Modifier.offset(x = 8.dp, y = 132.5.dp), enabled = index > 0,
                )
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally(tween(260)) { it * direction / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it * direction / 3 } + fadeOut(tween(160)))
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                    label = "slot",
                ) { i ->
                    val shown = slots.getOrNull(i)
                    CatStage(
                        cat = shown,
                        press = if (i == index) press.value else 0f,
                        hearts = if (i == index) hearts else emptyList(),
                        onHeartDone = { hearts.remove(it) },
                        onPat = { shown?.let { pat(it.key) } },
                        onEmpty = { showPick = true },
                    )
                }
                ChunkyIconButton(
                    R.drawable.ic_chevron_right, "Slot berikutnya", { move(1) },
                    Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 132.5.dp), enabled = index < slots.lastIndex,
                )
                androidx.compose.animation.AnimatedVisibility(
                    hungry, enter = fadeIn() + scaleIn(initialScale = 0.7f), exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = 10.dp),
                ) { SpeechBubble("Meong... aku lapar 🥺", tailLeft = true) }
            }

            Spacer(Modifier.height(21.dp))
            InfoCard(
                cat = cat, slotIndex = index, slotCount = slotCount, totalCats = stickers.size,
                pats = cat?.let { pats[it.key] } ?: 0, fullUntil = fullUntil, now = now,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(18.dp))
            if (cat != null) {
                ChunkyButton("Beri Makan", { showFood = true }, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), trailingIcon = R.drawable.ic_fish_solid)
                if (index > 0) TextAction("Ganti kucing", { showPick = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
            } else {
                ChunkyButton("Pilih Kucing", { showPick = true }, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), trailingIcon = R.drawable.ic_cat_add)
            }
        }

        AnimatedVisibility(
            toast != null, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.statusBarsPadding().padding(top = 78.dp, start = 24.dp, end = 24.dp),
        ) { MacatToast(toast ?: "", onDismiss = { toast = null }) }
    }

    if (showFood && cat != null) {
        FoodSheet(cat.name, d.fish, onDismiss = { showFood = false }) { food ->
            c.patPat.feed(cat.key, food) // throws NotEnoughFishException → the sheet stays open and says so
            showFood = false
            toast = "😋 ${cat.name} kenyang +${food.days} hari!"
        }
    }
    if (showPick) {
        val taken = d.slots.filterIndexed { i, k -> k != null && i != index - 1 }.toSet()
        PickSheet(
            candidates = stickers.filter { "s${it.id}" !in taken },
            all = stickers,
            current = cat?.key,
            onDismiss = { showPick = false },
            onOpenCamera = { showPick = false; onOpenCamera() },
        ) { s ->
            // Slot 1 (MauMau) never changes: picking from it fills the first empty slot instead.
            val target = if (index > 0) index - 1 else slots.indexOfFirst { it == null }.takeIf { it > 0 }?.minus(1) ?: 0
            c.patPat.setSlot(target, "s${s.id}")
            showPick = false
            index = target + 1
            toast = "🎊 ${stickerName(s, stickers)} masuk PatPat! 🐾"
        }
    }
}

/** Fish balance chip: white with green foot on the lime header, honey-100 inside sheets. */
@Composable
private fun FishBalance(fish: Int, modifier: Modifier = Modifier, white: Boolean) {
    val content = @Composable {
        Row(Modifier.padding(start = 12.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_fish), null, Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text(fish.toString(), style = MacatType.labelLg, color = MacatPalette.Ink900)
        }
    }
    if (white) {
        ChunkySurface(modifier, color = MacatPalette.White, foot = MacatPalette.Green300, shape = CircleShape, depth = 3.dp, glow = MacatPalette.GreenGlow, glowElevation = 5.dp) { content() }
    } else {
        Box(modifier.background(MacatPalette.Honey100, CircleShape)) { content() }
    }
}

/**
 * Stage geometry from Figma "cat-stage" (290 × 313): bed back at y 132, the cat, bed front,
 * hand centred at (102.5, 100.3) rotated -163°. An empty slot shows a dashed "+" circle above the bed.
 */
@Composable
private fun CatStage(
    cat: PatCat?,
    press: Float,
    hearts: List<Long>,
    onHeartDone: (Long) -> Unit,
    onPat: () -> Unit,
    onEmpty: () -> Unit,
) {
    val hover = rememberInfiniteTransition(label = "hover")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob").value
    Box(
        Modifier.size(290.dp, 313.dp).clickable(indication = null, interactionSource = null, onClick = if (cat != null) onPat else onEmpty),
    ) {
        Image(painterResource(R.drawable.patpat_bed_back), null, Modifier.offset(y = 132.dp).size(290.dp, 181.dp), contentScale = ContentScale.FillBounds)
        if (cat != null) {
            val squash = Modifier.graphicsLayer {
                scaleY = 1f - 0.24f * press
                scaleX = 1f + 0.16f * press
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            if (cat.stickerPath != null) {
                AsyncImage(
                    File(cat.stickerPath), cat.name,
                    Modifier.offset(x = 50.dp, y = 102.dp).size(190.dp, 162.dp).then(squash),
                    contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter,
                )
            } else {
                Image(
                    painterResource(R.drawable.maumau_happy), "MauMau",
                    Modifier.offset(x = 50.dp, y = 78.dp).size(190.dp, 149.dp).then(squash),
                    contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter,
                )
            }
        }
        Image(painterResource(R.drawable.patpat_bed_front), null, Modifier.offset(y = 132.dp).size(290.dp, 181.dp), contentScale = ContentScale.FillBounds)

        if (cat == null) {
            DashedCircle(Modifier.offset(x = 95.dp, y = 63.dp).size(100.dp), color = MacatPalette.Green400, fill = Color(0xFFEFF8E9)) {
                Icon(painterResource(R.drawable.ic_plus), "Pilih kucing", tint = MacatPalette.Ink900, modifier = Modifier.size(32.dp))
            }
        } else {
            hearts.forEach { id -> key(id) { FloatingHeart(Modifier.offset(x = 133.dp, y = 110.dp), onDone = { onHeartDone(id) }) } }
            // Hand (114 × 95.6) bobbing over the head; presses down when patting.
            Image(
                painterResource(R.drawable.patpat_hand), null,
                Modifier
                    .offset(x = (102.46f + 16f * press).dp - 57.dp, y = (100.32f + 22f * press).dp - 47.8.dp - 6.dp * hover)
                    .size(114.dp, 95.6.dp)
                    .graphicsLayer { rotationZ = -163.07f + 12f * press },
                contentScale = ContentScale.FillBounds,
            )
        }
    }
}

@Composable
private fun InfoCard(
    cat: PatCat?, slotIndex: Int, slotCount: Int, totalCats: Int, pats: Int, fullUntil: Long, now: Long, modifier: Modifier,
) {
    ChunkyCard(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    cat?.name ?: "Slot kosong", style = MacatType.titleLg.copy(fontSize = 20.sp), color = MacatPalette.Ink900,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Tag("Slot ${slotIndex + 1} / $slotCount", MacatPalette.Cream200, MacatPalette.Ink500)
                if (cat != null) {
                    Spacer(Modifier.width(8.dp))
                    Tag("Dielus ${pats}x", MacatPalette.Pink100, MacatPalette.Pink700, icon = R.drawable.ic_tab_patpat)
                }
            }
            if (cat == null) {
                Spacer(Modifier.height(16.dp))
                Text("Pilih satu kucing dari My Cats untuk dirawat dan dielus di sini.", style = MacatType.bodyMd, color = MacatPalette.Ink500)
                Spacer(Modifier.height(10.dp))
                val next = PatPatStore.nextSlotAt(totalCats)
                Row(
                    Modifier.background(MacatPalette.Honey100, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_lock), null, tint = MacatPalette.Ink900, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Slot ke-${slotCount + 1} terbuka di $next kucing · $totalCats/$next", style = MacatType.labelSm, color = MacatPalette.Ink900)
                }
                return@Column
            }
            Spacer(Modifier.height(24.dp))
            // Hunger
            val left = fullUntil - now
            val hungry = left <= 0
            StatRow(
                iconRes = R.drawable.ic_fish, iconTint = null,
                label = if (hungry) "Lapar!" else "Kenyang", labelColor = if (hungry) MacatPalette.Cherry else MacatPalette.Ink900,
                right = if (hungry) "Habis ${ago(-left)} lalu" else "${duration(left)} lagi",
                rightColor = if (hungry) MacatPalette.Cherry else MacatPalette.Green400,
                fraction = if (hungry) 0f else left / (PatPatStore.BAR_DAYS * PatPatStore.DAY_MS.toFloat()),
                fill = if (hungry) MacatPalette.Cherry else MacatPalette.Green400,
                minFill = 22.dp,
            )
            Spacer(Modifier.height(8.dp))
            val (lv, from, to) = PatPatStore.loveLevel(pats)
            StatRow(
                iconRes = R.drawable.ic_tab_patpat, iconTint = MacatPalette.Pink400,
                label = "Sayang · Lv $lv", labelColor = MacatPalette.Ink900,
                right = "Elus ${to - pats}x lagi", rightColor = MacatPalette.Pink700,
                fraction = (pats - from) / (to - from).toFloat(),
                fill = MacatPalette.Pink400, minFill = 14.dp,
            )
        }
    }
}

@Composable
private fun Tag(text: String, bg: Color, fg: Color, icon: Int? = null) {
    Row(Modifier.background(bg, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        icon?.let { Icon(painterResource(it), null, tint = MacatPalette.Pink700, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
        Text(text, style = MacatType.labelMd.copy(fontSize = 13.sp, letterSpacing = 0.39.sp), color = fg, maxLines = 1)
    }
}

@Composable
private fun StatRow(
    iconRes: Int, iconTint: Color?, label: String, labelColor: Color, right: String, rightColor: Color,
    fraction: Float, fill: Color, minFill: Dp,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconTint == null) Image(painterResource(iconRes), null, Modifier.size(16.dp))
            else Icon(painterResource(iconRes), null, tint = iconTint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MacatType.labelMd, color = labelColor, modifier = Modifier.weight(1f))
            Text(right, style = MacatType.labelSm, color = rightColor)
        }
        val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(500), label = "bar")
        Box(Modifier.fillMaxWidth().height(14.dp).background(MacatPalette.Cream200, CircleShape)) {
            Box(
                Modifier.widthIn(min = minFill).fillMaxWidth(f).height(14.dp).background(fill, CircleShape),
            ) {
                Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 3.dp).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.45f), CircleShape))
            }
        }
    }
}

private fun duration(ms: Long): String {
    val hours = ms / (60 * 60 * 1000.0)
    return if (hours > 23) "${ceil(hours / 24).toInt()} hari" else "${ceil(hours).toInt().coerceAtLeast(1)} jam"
}

private fun ago(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        minutes < 60 -> "${minutes.coerceAtLeast(1)} menit"
        minutes < 24 * 60 -> "${minutes / 60} jam"
        else -> "${minutes / (24 * 60)} hari"
    }
}

/** 27 Toko makanan: pick a food, pay with fish. The sheet only closes after the purchase is saved. */
@Composable
private fun FoodSheet(catName: String, fish: Int, onDismiss: () -> Unit, onBuy: suspend (CatFood) -> Unit) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(CatFood.entries.lastOrNull { it.price <= fish && it != CatFood.Tuna } ?: CatFood.entries.firstOrNull { it.price <= fish }) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    MacatSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kasih makan $catName", style = MacatType.titleLg, color = MacatPalette.Ink900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Ikan kamu bisa ditukar makanan.", style = MacatType.caption, color = MacatPalette.Ink500)
            }
            FishBalance(fish, white = false)
        }
        Spacer(Modifier.height(14.dp))
        CatFood.entries.forEach { food ->
            val missing = food.price - fish
            FoodOption(food, selected == food, enabled = missing <= 0, missing = missing) { selected = food; error = null }
            Spacer(Modifier.height(14.dp))
        }
        Column(
            Modifier.fillMaxWidth().background(MacatPalette.Sky100, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Cara dapat ikan", style = MacatType.labelMd, color = MacatPalette.Ink900)
            Text(
                "1. Foto kucing dari kamera  (+${PatPatStore.CAMERA_FISH} ikan)\n2. Impor dari galeri  (+${PatPatStore.IMPORT_FISH} ikan)\n\nMaks. ${PatPatStore.DAILY_REWARDS} foto per hari yang dapat ikan.",
                style = MacatType.caption, color = MacatPalette.Ink500,
            )
        }
        error?.let { Text(it, style = MacatType.caption, color = MacatPalette.Cherry, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(14.dp))
        val food = selected
        ChunkyButton(
            when {
                food == null -> "Ikan belum cukup"
                busy -> "Memberi makan…"
                else -> "Beri ${food.label} · ${food.price} ikan"
            },
            {
                if (food == null || busy) return@ChunkyButton
                busy = true
                scope.launch {
                    try {
                        onBuy(food)
                    } catch (e: NotEnoughFishException) {
                        error = "Ikannya kurang ${e.missing} lagi. Foto kucing dulu, yuk!"
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = "Gagal menyimpan. Coba lagi ya."
                    } finally {
                        busy = false
                    }
                }
            },
            Modifier.fillMaxWidth(), trailingIcon = R.drawable.ic_fish_solid, enabled = food != null && !busy,
        )
    }
}

@Composable
private fun FoodOption(food: CatFood, selected: Boolean, enabled: Boolean, missing: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.55f)
            .background(if (selected) MacatPalette.Green100 else MacatPalette.Cream50, RoundedCornerShape(20.dp))
            .border(if (selected) 3.dp else 2.dp, if (selected) MacatPalette.Green400 else MacatPalette.Cream300, RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, indication = null, interactionSource = null, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).background(MacatPalette.Honey100, CircleShape), contentAlignment = Alignment.Center) {
            Text(food.emoji, fontSize = 28.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(food.label, style = MacatType.labelLg, color = MacatPalette.Ink900)
            Text(
                "Kenyang +${food.days} hari" + if (!enabled) " · kurang $missing ikan" else "",
                style = MacatType.caption, color = MacatPalette.Ink500,
            )
        }
        Row(
            Modifier.background(MacatPalette.White, CircleShape).border(1.5.dp, MacatPalette.Cream300, CircleShape)
                .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.ic_fish), null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(food.price.toString(), style = MacatType.labelMd, color = MacatPalette.Ink900)
        }
    }
}

/** 28 Pilih kucing untuk di PatPat: grid of the user's cats; the sheet closes once the slot is saved. */
@Composable
private fun PickSheet(
    candidates: List<StickerWithPhoto>,
    all: List<StickerWithPhoto>,
    current: String?,
    onDismiss: () -> Unit,
    onOpenCamera: () -> Unit,
    onPick: suspend (StickerWithPhoto) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(candidates.firstOrNull { "s${it.id}" == current }) }
    var busy by remember { mutableStateOf(false) }
    MacatSheet(onDismiss = onDismiss) {
        Text("Pilih kucing untuk di PatPat", style = MacatType.titleLg, color = MacatPalette.Ink900)
        Spacer(Modifier.height(4.dp))
        Text("Kucing di PatPat bisa lapar dan perlu dikasih makan. Bisa diganti kapan saja.", style = MacatType.caption, color = MacatPalette.Ink500)
        Spacer(Modifier.height(14.dp))
        if (candidates.isEmpty()) {
            Text("Belum ada kucing yang bisa dipilih. Potret kucing dulu, nanti muncul di sini.", style = MacatType.bodyMd, color = MacatPalette.Ink500)
            Spacer(Modifier.height(16.dp))
            ChunkyButton("Potret Kucing", onOpenCamera, Modifier.fillMaxWidth(), trailingIcon = R.drawable.ic_nav_camera)
            return@MacatSheet
        }
        LazyVerticalGrid(
            GridCells.Fixed(3), Modifier.fillMaxWidth().heightIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(candidates, key = { it.id }) { s ->
                val on = selected?.id == s.id
                Box(
                    Modifier.height(128.dp)
                        .background(if (on) MacatPalette.Green100 else MacatPalette.Cream50, RoundedCornerShape(20.dp))
                        .border(if (on) 3.dp else 2.dp, if (on) MacatPalette.Green400 else MacatPalette.Cream300, RoundedCornerShape(20.dp))
                        .clickable(indication = null, interactionSource = null) { selected = s },
                ) {
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        StickerCutout(s.filePath, Modifier.size(84.dp), contentDescription = stickerName(s, all))
                        Spacer(Modifier.height(4.dp))
                        Text(stickerName(s, all), style = MacatType.labelMd, color = MacatPalette.Ink900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (on) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).background(MacatPalette.Green500, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(painterResource(R.drawable.ic_check), null, tint = MacatPalette.White, modifier = Modifier.size(14.dp)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val s = selected
        ChunkyButton(
            if (s == null) "Pilih satu kucing" else "Masukkan ${stickerName(s, all)} ke PatPat",
            {
                if (s == null || busy) return@ChunkyButton
                busy = true
                scope.launch { try { onPick(s) } finally { busy = false } }
            },
            Modifier.fillMaxWidth(), trailingIcon = R.drawable.ic_tab_patpat, enabled = s != null && !busy,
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
