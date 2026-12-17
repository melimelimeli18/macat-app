package com.macat.app.feature.stickers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.macat.app.R
import com.macat.app.container
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.CandyProgress
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.Maco
import com.macat.app.ui.components.MacoAvatar
import com.macat.app.ui.components.MacoMood
import com.macat.app.ui.components.MacatBadge
import com.macat.app.ui.components.MacatChip
import com.macat.app.ui.components.SpeechBubble
import com.macat.app.ui.components.StickerTile
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatTheme
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.delay

@Composable
fun MyCatsScreen(onOpenSticker: (Long) -> Unit, onOpenCamera: () -> Unit, vm: MyCatsViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val seeding by LocalContext.current.container.demo.progress.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { vm.import(it) }
    fun pick() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(3000); toast = null } }

    Box(Modifier.fillMaxSize().dotGrid()) {
        if (state.loading) return@Box
        if (state.total == 0) {
            EmptyCats(state.userName, onOpenCamera, ::pick, onBell = { toast = "Belum ada notifikasi. MauMau lagi tidur 😴" })
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Header(state, vm.monthlyGoal, ::pick, onBell = { toast = "Belum ada notifikasi. MauMau lagi tidur 😴" })
                }
                item(span = { GridItemSpan(maxLineSpan) }) { Filters(state, vm::setFilter) }
                if (state.groups.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Maco(MacoMood.Curious, width = 120.dp)
                            Spacer(Modifier.height(12.dp))
                            Text("Bulan ini masih sepi…", style = MacatType.titleLg, color = MacatPalette.Ink900)
                            Spacer(Modifier.height(12.dp))
                            ChunkyButton("Cari kucing!", onOpenCamera, Modifier.fillMaxWidth())
                        }
                    }
                }
                state.groups.forEach { group ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "h-${group.key}") {
                        Row(Modifier.padding(horizontal = 16.dp).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(group.label, style = MacatType.titleLg, color = MacatPalette.Ink900, modifier = Modifier.weight(1f))
                            Box(Modifier.background(MacatPalette.Cream200, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("${group.stickers.size} stiker", style = MacatType.labelSm, color = MacatPalette.Ink500)
                            }
                        }
                    }
                    items(group.stickers, key = { it.id }) { s ->
                        val col = group.stickers.indexOf(s) % 3
                        StaggerIn(index = group.stickers.indexOf(s)) {
                            StickerTile(
                                thumbPath = s.thumbPath, rotation = s.rotation, favorite = s.isFavorite,
                                onClick = { onOpenSticker(s.id) },
                                // Every column gives up 16dp in total so all tiles end up the same size.
                                modifier = Modifier.padding(
                                    start = when (col) { 0 -> 16.dp; 1 -> 8.dp; else -> 0.dp },
                                    end = when (col) { 0 -> 0.dp; 1 -> 8.dp; else -> 16.dp },
                                ),
                            )
                        }
                    }
                }
                if (seeding != null || state.importing != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {}
                }
            }
        }
        val msg = state.importing ?: seeding ?: toast
        AnimatedVisibility(
            msg != null,
            enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 104.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().background(MacatPalette.Ink900, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Maco(MacoMood.Happy, width = 28.dp, breathe = false)
                Spacer(Modifier.width(10.dp))
                Text(msg ?: "", style = MacatType.bodyMd, color = Color.White)
            }
        }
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

@Composable
private fun HeaderTop(name: String, onImport: () -> Unit, onBell: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MacoAvatar(48.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Hai,", style = MacatType.bodyMd, color = MacatPalette.Ink900)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MacatType.titleLg, color = MacatPalette.Ink900, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Ink900, modifier = Modifier.size(18.dp))
            }
        }
        ChunkyIconButton(R.drawable.ic_gallery, "Impor dari galeri", onImport)
        Spacer(Modifier.width(8.dp))
        ChunkyIconButton(R.drawable.ic_bell, "Notifikasi", onBell)
    }
}

@Composable
private fun Header(state: MyCatsState, goal: Int, onImport: () -> Unit, onBell: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().height(300.dp + 24.dp)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .dotGrid(MacatPalette.Honey400, MacatPalette.Honey300)
        )
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            HeaderTop(state.userName, onImport, onBell)
            Box(Modifier.fillMaxWidth().height(130.dp)) {
                SpeechBubble("${state.thisMonth} kucing bulan ini!", Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 24.dp))
                Maco(MacoMood.Peek, Modifier.align(Alignment.BottomEnd).padding(end = 16.dp).offset(y = 30.dp), width = 140.dp)
            }
            ChunkyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), radius = 24.dp) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Kolektor Kucing", style = MacatType.titleMd, color = MacatPalette.Ink900)
                        Spacer(Modifier.width(6.dp))
                        Icon(painterResource(R.drawable.ic_star), null, tint = MacatPalette.Honey400, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.weight(1f))
                        Text("Total ${state.total} ›", style = MacatType.caption, color = MacatPalette.Ink400)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CandyProgress(state.thisMonth / goal.toFloat(), "${state.thisMonth}/$goal", Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        MacatBadge("Lv ${state.level}", bg = MacatPalette.Ink900)
                    }
                }
            }
        }
    }
}

@Composable
private fun Filters(state: MyCatsState, onFilter: (CatFilter) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        item { MacatChip("Semua", state.filter == CatFilter.All, { onFilter(CatFilter.All) }) }
        state.months.forEach { (key, label) ->
            item(key = key) { MacatChip(label, state.filter == CatFilter.Month(key), { onFilter(CatFilter.Month(key)) }) }
        }
        item { MacatChip("Favorit", state.filter == CatFilter.Favorites, { onFilter(CatFilter.Favorites) }, icon = R.drawable.ic_heart_paw, iconTint = MacatPalette.Cherry) }
        state.names.forEach { n ->
            item(key = "n-$n") { MacatChip(n, state.filter == CatFilter.Name(n), { onFilter(CatFilter.Name(n)) }) }
        }
    }
}

/** 12 My Cats · Kosong */
@Composable
private fun EmptyCats(name: String, onCamera: () -> Unit, onImport: () -> Unit, onBell: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .dotGrid(MacatPalette.Honey400, MacatPalette.Honey300).statusBarsPadding().padding(bottom = 16.dp),
        ) { HeaderTop(name, onImport, onBell) }
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 32.dp).padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Maco(MacoMood.Sleep, width = 200.dp)
            Box(Modifier.padding(top = 18.dp).size(200.dp, 36.dp).background(MacatPalette.Cream200, RoundedCornerShape(12.dp)))
            Spacer(Modifier.height(24.dp))
            Text("Belum ada kucing di sini", style = MacatType.titleLg.copy(fontSize = 22.sp), color = MacatPalette.Ink900, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "MauMau ketiduran nungguin. Potret kucing pertamamu, nanti otomatis jadi stiker di sini.",
                style = MacatType.bodyMd, color = MacatPalette.Ink500, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            ChunkyButton("Potret Kucing Pertama", onCamera, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            ChunkyButton("Impor dari Galeri", onImport, Modifier.fillMaxWidth(), kind = ButtonKind.Soft, height = 48.dp, textStyle = MacatType.labelMd)
            TextAction("Coba pakai kucing contoh di ⚙ Pengaturan Kamera", {}, color = MacatPalette.Ink400)
        }
    }
}
