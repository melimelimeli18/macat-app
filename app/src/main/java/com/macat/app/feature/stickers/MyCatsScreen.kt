package com.macat.app.feature.stickers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.macat.app.data.db.displayName
import com.macat.app.R
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.ui.components.BgPaw
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.CandyProgress
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.ContactShadow
import com.macat.app.ui.components.DashedCircle
import com.macat.app.ui.components.FavoriteDot
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.LimeHeader
import com.macat.app.ui.components.MacatBadge
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauInBed
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.NameTag
import com.macat.app.ui.components.Plank
import com.macat.app.ui.components.SisalPost
import com.macat.app.ui.components.StickerCutout
import com.macat.app.ui.components.clickableNoRipple
import com.macat.app.ui.components.pullUp
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatTheme
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.delay

/** 11 My Cats · Beranda — the cats you photographed, sitting on a cat tree. */
@Composable
fun MyCatsScreen(onOpenSticker: (Long) -> Unit, onOpenCamera: () -> Unit, onOpenLevels: () -> Unit, vm: MyCatsViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { vm.import(it) }
    fun pick() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    var filterOpen by remember { mutableStateOf(false) }
    var filterAnchorY by remember { mutableStateOf(0f) }
    var rootY by remember { mutableStateOf(0f) }

    Box(Modifier.fillMaxSize().dotGrid().onGloballyPositioned { rootY = it.positionInRoot().y }) {
        if (state.loading) return@Box
        if (state.total == 0) {
            EmptyCats(onOpenCamera, ::pick)
        } else {
            BgPaw(44.dp, -20f, Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 460.dp))
            BgPaw(36.dp, 18f, Modifier.offset(x = 6.dp, y = 565.dp))
            BgPaw(30.dp, -14f, Modifier.offset(x = 183.dp, y = 596.dp))
            BgPaw(34.dp, 12f, Modifier.align(Alignment.TopEnd).offset(x = (-26).dp, y = 693.dp))
            val rows = state.cats.chunked(3)
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
                item(key = "header") { Header(state, ::pick, onOpenLevels) }
                item(key = "title") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Potret Kucing", style = MacatType.titleLg, color = MacatPalette.Ink900, modifier = Modifier.weight(1f))
                        FilterPill(
                            label = "${filterLabel(state)} · ${state.cats.size}",
                            open = filterOpen,
                            onClick = { filterOpen = !filterOpen },
                            modifier = Modifier.onGloballyPositioned { filterAnchorY = it.positionInRoot().y + it.size.height },
                        )
                    }
                }
                if (rows.isEmpty()) {
                    item(key = "none") {
                        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            MauMau(MauMauMood.Curious, width = 120.dp)
                            Spacer(Modifier.height(12.dp))
                            Text("Belum ada kucing di sini…", style = MacatType.titleLg, color = MacatPalette.Ink900)
                            Spacer(Modifier.height(12.dp))
                            ChunkyButton("Cari kucing!", onOpenCamera, Modifier.fillMaxWidth())
                        }
                    }
                }
                items(rows, key = { row -> "row-" + row.first().id }) { row ->
                    val i = rows.indexOf(row)
                    ShelfRow(row, i, first = i == 0, last = i == rows.lastIndex, onOpenSticker)
                }
            }
            // Soft fade into the mint page behind the floating nav.
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(130.dp)
                    .background(Brush.verticalGradient(0f to MacatPalette.Mint.copy(alpha = 0f), 0.55f to MacatPalette.Mint, 1f to MacatPalette.Mint)),
            )
        }

        if (filterOpen) {
            Box(Modifier.fillMaxSize().clickableNoRipple { filterOpen = false })
        }
        AnimatedVisibility(
            filterOpen,
            enter = fadeIn() + scaleIn(initialScale = 0.9f, transformOrigin = TransformOrigin(1f, 0f)),
            exit = fadeOut() + scaleOut(targetScale = 0.9f, transformOrigin = TransformOrigin(1f, 0f)),
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp)
                .offset(y = with(LocalDensity.current) { (filterAnchorY - rootY).toDp() } + 8.dp),
        ) {
            FilterMenu(state) { vm.setFilter(it); filterOpen = false }
        }

        val msg = state.importing
        AnimatedVisibility(
            msg != null,
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 124.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().background(MacatPalette.Ink900, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MauMau(MauMauMood.Happy, width = 28.dp, breathe = false)
                Spacer(Modifier.width(10.dp))
                Text(msg ?: "", style = MacatType.bodyMd, color = Color.White)
            }
        }
    }
}

private fun filterLabel(state: MyCatsState): String = when (val f = state.filter) {
    CatFilter.All -> "Semua"
    CatFilter.Favorites -> "Favorit"
    is CatFilter.Month -> state.monthCounts.firstOrNull { it.first == f.key }?.second ?: "Bulan"
    is CatFilter.Name -> f.name
}

/** Lime header: feather wand, MauMau in his bed, a hand teasing him, the import button and the level card. */
@Composable
private fun Header(state: MyCatsState, onImport: () -> Unit, onOpenLevels: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        LimeHeader(292.dp)
        Box(Modifier.fillMaxWidth().statusBarsPadding().pullUp(40.dp)) {
            // Coordinates below are Figma frame coordinates (status bar = 40 dp).
            CatToyScene()
            ChunkyIconButton(
                R.drawable.ic_gallery, "Impor dari galeri", onImport,
                Modifier.align(Alignment.TopEnd).offset(x = (-19).dp, y = 40.dp), kind = IconButtonKind.Cream,
            )
            HeroCard(state, Modifier.padding(top = 261.dp).padding(horizontal = 16.dp), onClick = onOpenLevels)
        }
    }
}

/**
 * The hand teasing MauMau with the feather wand. Idle: the wand sways in the hand.
 * Drag sideways: the hand follows the finger and the feather swings over MauMau, springing back on release.
 * Tap: a quick wiggle and MauMau hops. MauMau leans towards the feather the whole time.
 */
@Composable
private fun CatToyScene() {
    val view = androidx.compose.ui.platform.LocalView.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val sway by androidx.compose.animation.core.rememberInfiniteTransition(label = "toy").animateFloat(
        -4f, 4f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "sway",
    )
    val drag = remember { androidx.compose.animation.core.Animatable(0f) }   // dp the finger moved sideways
    val wiggle = remember { androidx.compose.animation.core.Animatable(0f) } // extra degrees on tap
    val hop = remember { androidx.compose.animation.core.Animatable(0f) }    // MauMau's jump, dp (negative = up)

    fun mauMauHop() = scope.launch {
        hop.animateTo(-14f, androidx.compose.animation.core.tween(140))
        hop.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 400f))
    }
    val angle = sway + (drag.value * 0.3f).coerceIn(-28f, 28f) + wiggle.value
    val shift = drag.value * 0.35f
    // Grip of the wand, in Figma coordinates: both the wand and the hand rotate around it.
    val wandOrigin = androidx.compose.ui.graphics.TransformOrigin(0.257f, 0.58f)
    val handOrigin = androidx.compose.ui.graphics.TransformOrigin(0.753f, 0.168f)

    Box(
        Modifier.fillMaxWidth().height(240.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    scope.launch {
                        for (a in listOf(18f, -14f, 10f, -6f, 0f)) wiggle.animateTo(a, androidx.compose.animation.core.tween(90))
                    }
                    mauMauHop()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch { drag.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.3f, stiffness = 180f)) }
                        mauMauHop()
                    },
                    onDragCancel = { scope.launch { drag.animateTo(0f, androidx.compose.animation.core.spring()) } },
                ) { change, dx ->
                    change.consume()
                    val d = with(density) { dx.toDp().value }
                    scope.launch { drag.snapTo((drag.value + d).coerceIn(-90f, 90f)) }
                }
            },
    ) {
        Box(
            Modifier.offset(x = 1.dp, y = (-6).dp).size(249.3.dp, 195.9.dp)
                .graphicsLayer { translationX = shift.dp.toPx(); rotationZ = angle; transformOrigin = wandOrigin },
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ill_feather_wand), null, Modifier.size(220.dp, 146.dp).rotate(-14.32f))
        }
        MauMauInBed(
            255.dp, Modifier.align(Alignment.TopCenter).offset(y = 97.dp),
            catModifier = Modifier.graphicsLayer {
                rotationZ = angle * 0.3f
                translationX = (shift * 0.25f).dp.toPx()
                translationY = hop.value.dp.toPx()
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
            },
        )
        Box(
            Modifier.offset(x = (-33.94).dp, y = 88.33.dp).size(131.4.dp, 117.2.dp)
                .graphicsLayer { translationX = shift.dp.toPx(); rotationZ = angle; transformOrigin = handOrigin },
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.patpat_hand), null, Modifier.size(114.dp, 95.6.dp).rotate(168f))
        }
    }
}

/** Level card; tapping it opens the level path. Shared with [LevelPathScreen] (no click there). */
@Composable
internal fun HeroCard(state: MyCatsState, modifier: Modifier, onClick: (() -> Unit)? = null) {
    ChunkyCard(modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Kucing yang sudah difoto", style = MacatType.titleMd, color = MacatPalette.Ink900)
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_star), null, tint = MacatPalette.Honey400, modifier = Modifier.size(20.dp))
                Spacer(Modifier.weight(1f))
                Text("${state.levelGoal - state.total} lagi ke Lv ${state.level + 1}", style = MacatType.caption, color = MacatPalette.Green700)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CandyProgress(state.total / state.levelGoal.toFloat(), "${state.total}/${state.levelGoal}", Modifier.weight(1f))
                Spacer(Modifier.width(18.dp))
                MacatBadge("Lv ${state.level}", bg = MacatPalette.Ink900)
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ChunkySurface(
        modifier, color = MacatPalette.White, foot = MacatPalette.Green300, shape = RoundedCornerShape(17.dp), depth = 3.dp,
        onClick = onClick, glow = MacatPalette.GreenGlow, glowElevation = 5.dp,
    ) {
        Row(Modifier.padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MacatType.labelMd, color = MacatPalette.Ink900, maxLines = 1)
            Spacer(Modifier.width(2.dp))
            Icon(
                painterResource(R.drawable.ic_chevron_right), null, tint = MacatPalette.Ink900,
                modifier = Modifier.size(16.dp).rotate(if (open) -90f else 90f),
            )
        }
    }
}

/** 11 My Cats · Filter terbuka — Semua, Favorit, then one row per month with its cat count. */
@Composable
private fun FilterMenu(state: MyCatsState, onSelect: (CatFilter) -> Unit) {
    ChunkyCard(Modifier.width(236.dp), glow = MacatPalette.GreenGlow) {
        Column(
            Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()).padding(8.dp),
        ) {
            FilterRow(R.drawable.ic_cat_face, null, "Semua", state.total, state.filter == CatFilter.All) { onSelect(CatFilter.All) }
            FilterRow(R.drawable.ic_heart_paw, MacatPalette.Pink400, "Favorit", state.favorites, state.filter == CatFilter.Favorites) { onSelect(CatFilter.Favorites) }
            if (state.monthCounts.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(2.dp).background(MacatPalette.Green100))
                Text("Bulan", style = MacatType.labelSm, color = MacatPalette.Ink500, modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp))
                state.monthCounts.forEach { (key, label, n) ->
                    FilterRow(R.drawable.ic_calendar, MacatPalette.Ink400, label, n, state.filter == CatFilter.Month(key)) { onSelect(CatFilter.Month(key)) }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(icon: Int, tint: Color?, label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(42.dp)
            .background(if (selected) MacatPalette.Green100 else Color.Transparent, RoundedCornerShape(14.dp))
            .clickableNoRipple(onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (tint == null) Image(painterResource(icon), null, Modifier.size(20.dp))
        else Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MacatType.labelMd, color = if (selected) MacatPalette.Ink900 else MacatPalette.Ink400, modifier = Modifier.weight(1f), maxLines = 1)
        Text(count.toString(), style = MacatType.labelSm, color = MacatPalette.Ink500)
    }
}

/** One shelf of the cat tree: two sisal posts, an orange plank and up to three cats standing on it (166 dp tall). */
@Composable
private fun ShelfRow(row: List<StickerWithPhoto>, rowIndex: Int, first: Boolean, last: Boolean, onOpen: (Long) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(166.dp)) {
        val w = maxWidth
        // Posts run through every shelf; only the very top and bottom ends are rounded.
        val postH = if (last) 150.dp else 166.dp
        SisalPost(postH, Modifier.offset(x = 44.dp), roundTop = first, roundBottom = last)
        SisalPost(postH, Modifier.offset(x = w - 64.dp), roundTop = first, roundBottom = last)
        Plank(Modifier.padding(horizontal = 16.dp).offset(y = 103.dp))
        // Three columns centred like Figma (x = 24, 147, 270 in a 402 frame).
        val step = (w - 48.dp - 108.dp) / 2
        row.forEachIndexed { i, s ->
            Box(Modifier.offset(x = 24.dp + step * i)) {
                StaggerIn(rowIndex * 3 + i) { CatOnShelf(s) { onOpen(s.id) } }
            }
        }
    }
}

/** Figma "Cat Card / Cat Tree": 108 × 146, transparent cat on a contact shadow, name tag under the plank edge. */
@Composable
private fun CatOnShelf(s: StickerWithPhoto, onClick: () -> Unit) {
    Box(Modifier.size(108.dp, 146.dp).clickableNoRipple(onClick)) {
        ContactShadow(Modifier.offset(x = 16.dp, y = 103.dp).size(76.dp, 10.dp))
        StickerCutout(
            s.filePath,
            Modifier.offset(y = 1.dp).size(108.dp).graphicsLayer { rotationZ = s.rotation * 0.4f },
            contentDescription = s.displayName,
            alignment = Alignment.BottomCenter,
        )
        NameTag(s.displayName, Modifier.align(Alignment.TopCenter).offset(y = 117.dp))
        if (s.isFavorite) FavoriteDot(Modifier.offset(x = 84.dp, y = (-8).dp))
    }
}

/** stagger-in: translateY 24dp → 0 + alpha, 40 ms between items, max 8 staggered. */
@Composable
private fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    val reduce = MacatTheme.reduceMotion
    val p = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduce) { delay(40L * index.coerceAtMost(8)); p.animateTo(1f, MacatMotion.playful()) } }
    Box(Modifier.graphicsLayer { translationY = (1 - p.value) * 24.dp.toPx(); alpha = p.value.coerceIn(0f, 1f) }) { content() }
}

/** 12 My Cats · Kosong — MauMau asleep in his bed, an empty shelf waiting for the first cat. */
@Composable
private fun EmptyCats(onCamera: () -> Unit, onImport: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 130.dp)) {
        Box(Modifier.fillMaxWidth()) {
            LimeHeader(292.dp)
            Box(Modifier.fillMaxWidth().statusBarsPadding().pullUp(40.dp)) {
                MauMauInBed(255.dp, Modifier.align(Alignment.TopCenter).offset(y = 97.dp), mood = MauMauMood.Sleep)
                ChunkyIconButton(
                    R.drawable.ic_gallery, "Impor dari galeri", onImport,
                    Modifier.align(Alignment.TopEnd).offset(x = (-19).dp, y = 40.dp), kind = IconButtonKind.Cream,
                )
                ChunkyCard(Modifier.padding(top = 261.dp).padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Belum ada kucing di sini", style = MacatType.titleLg.copy(fontSize = MacatType.headlineMd.fontSize * 0.92f), color = MacatPalette.Ink900, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "MauMau ketiduran nungguin. Potret kucing pertamamu, nanti otomatis masuk koleksi di sini.",
                            style = MacatType.bodyMd.copy(fontSize = MacatType.bodyLg.fontSize * 0.94f, lineHeight = MacatType.bodyLg.lineHeight),
                            color = MacatPalette.Ink500, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        // Empty shelf (Figma frame y 404–576): three dashed paw slots on a plank, posts down to a lower plank.
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 5.dp).height(172.dp)) {
            val w = maxWidth
            SisalPost(150.dp, Modifier.offset(x = 44.dp, y = 14.dp))
            SisalPost(150.dp, Modifier.offset(x = w - 64.dp, y = 14.dp))
            Plank(Modifier.padding(horizontal = 16.dp).offset(y = 86.dp))
            Plank(Modifier.padding(horizontal = 32.dp).offset(y = 156.dp), height = 16.dp)
            val step = (w - 72.dp - 84.dp) / 2
            repeat(3) { i ->
                DashedCircle(Modifier.offset(x = 36.dp + step * i).size(84.dp)) {
                    Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Green300, modifier = Modifier.size(48.dp))
                }
            }
        }
        Spacer(Modifier.height(25.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 51.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ChunkyButton("Potret Kucing Pertama", onCamera, Modifier.fillMaxWidth())
            ChunkyButton("Impor dari Galeri", onImport, Modifier.fillMaxWidth(), kind = ButtonKind.Soft, height = 48.dp, textStyle = MacatType.labelMd)
        }
    }
}
