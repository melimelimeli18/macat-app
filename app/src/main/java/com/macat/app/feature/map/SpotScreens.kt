package com.macat.app.feature.map

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.macat.app.R
import com.macat.app.container
import com.macat.app.data.db.SpotEntity
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.data.db.displayName
import com.macat.app.feature.stickers.RenameSheet
import com.macat.app.share.ShareHelper
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.StickerBadge
import com.macat.app.ui.components.StickerCutout
import com.macat.app.ui.components.Plank
import com.macat.app.ui.components.ContactShadow
import com.macat.app.ui.components.NameTag
import com.macat.app.ui.components.FavoriteDot
import com.macat.app.ui.components.TitlePill
import com.macat.app.ui.components.clickableNoRipple
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun spotName(spot: SpotEntity) = spot.name ?: "Spot #${spot.id}"

fun relativeDays(time: Long): String {
    val days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - time)
    return when {
        days <= 0L -> "hari ini"
        days == 1L -> "kemarin"
        days < 30L -> "$days hari lalu"
        else -> "${days / 30} bulan lalu"
    }
}

/** A cat at a spot: named cats are grouped, unnamed stickers stand alone. */
private data class SpotCat(val label: String, val stickers: List<StickerWithPhoto>)

private fun catsOf(stickers: List<StickerWithPhoto>): List<SpotCat> {
    val named = stickers.filter { it.catName != null }.groupBy { it.catName!! }.map { (n, l) -> SpotCat(n, l) }
    val unnamed = stickers.filter { it.catName == null }.map { SpotCat(it.displayName, listOf(it)) }
    return (named + unnamed).sortedByDescending { it.stickers.size }
}

/** 21 Popup Spot */
@Composable
fun SpotSheet(
    spot: SpotEntity,
    stickers: List<StickerWithPhoto>,
    onDismiss: () -> Unit,
    onOpenGallery: (stickerId: Long?) -> Unit,
    onRename: (String) -> Unit,
) {
    val context = LocalContext.current
    var rename by remember { mutableStateOf(false) }
    val cats = catsOf(stickers)
    val photos = stickers.map { it.photoId }.distinct().size
    MacatSheet(
        onDismiss = onDismiss, handleColor = MacatPalette.Green300, decorHeight = 44.dp,
        topDecor = { MauMau(MauMauMood.Happy, Modifier.align(Alignment.TopEnd).padding(end = 24.dp), width = 84.dp) },
    ) {
        Column(Modifier.padding(end = 96.dp)) {
            Row(Modifier.clickableNoRipple { rename = true }, verticalAlignment = Alignment.CenterVertically) {
                Text(spotName(spot), style = MacatType.titleLg, color = MacatPalette.Ink900, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Icon(painterResource(R.drawable.ic_edit), "Ganti nama spot", tint = MacatPalette.Ink400, modifier = Modifier.size(16.dp))
            }
            Text(
                "${cats.size} kucing · $photos foto · terakhir ${relativeDays(spot.lastSeenAt)}",
                style = MacatType.caption, color = MacatPalette.Ink400,
            )
        }
        Spacer(Modifier.height(14.dp))
        // Cats standing on one plank (Figma 21), cut-outs like the My Cats shelf.
        Box(Modifier.fillMaxWidth().height(146.dp)) {
            Plank(Modifier.offset(y = 82.dp), height = 16.dp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
                items(cats) { cat ->
                    val s0 = cat.stickers.first()
                    Box(Modifier.width(84.dp).height(146.dp).clickableNoRipple { onOpenGallery(s0.id) }) {
                        ContactShadow(Modifier.align(Alignment.TopCenter).offset(y = 76.dp).size(64.dp, 10.dp))
                        StickerCutout(s0.filePath, Modifier.align(Alignment.TopCenter).size(80.dp, 84.dp), contentDescription = cat.label, alignment = Alignment.BottomCenter)
                        if (cat.stickers.any { it.isFavorite }) FavoriteDot(Modifier.align(Alignment.TopEnd), size = 22.dp)
                        Column(Modifier.align(Alignment.TopCenter).offset(y = 92.dp).wrapContentWidth(unbounded = true), horizontalAlignment = Alignment.CenterHorizontally) {
                            NameTag(cat.label)
                            Spacer(Modifier.height(4.dp))
                            Text("${cat.stickers.map { it.photoId }.distinct().size} foto", style = MacatType.caption, color = MacatPalette.Ink500)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChunkyButton(
                "Rute", { ShareHelper.openRoute(context, spot.centerLat, spot.centerLng, spotName(spot)) },
                Modifier.weight(0.4f), kind = ButtonKind.Soft, trailingIcon = R.drawable.ic_route,
            )
            ChunkyButton("Buka Galeri Spot", { onOpenGallery(null) }, Modifier.weight(0.6f), trailingIcon = R.drawable.ic_sparkle)
        }
        Text(
            "Ketuk kucing untuk lihat fotonya di galeri", style = MacatType.caption, color = MacatPalette.Ink400,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
    }
    if (rename) {
        RenameSheet(spot.name ?: "", onDismiss = { rename = false }, title = "Nama spot") { rename = false; onRename(it) }
    }
}

/** 22 Galeri Spot — photos taken at a spot, newest first. */
@Composable
fun SpotGalleryScreen(spotId: Long, initialStickerId: Long?, onBack: () -> Unit, onOpenSticker: (Long) -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val spot by remember { c.repo.observeSpot(spotId) }.collectAsState(null)
    val photos by remember { c.repo.observeSpotPhotos(spotId) }.collectAsState(emptyList())
    val stickers by remember { c.repo.observeSpotStickers(spotId) }.collectAsState(emptyList())
    val sorted = photos.sortedByDescending { it.takenAt }
    val pager = rememberPagerState { sorted.size }
    val strip = rememberLazyListState()
    var jumped by remember { mutableStateOf(false) }

    LaunchedEffect(sorted, stickers) {
        if (!jumped && sorted.isNotEmpty() && stickers.isNotEmpty()) {
            jumped = true
            val photoId = stickers.firstOrNull { it.id == initialStickerId }?.photoId
            val idx = sorted.indexOfFirst { it.id == photoId }
            if (idx > 0) pager.scrollToPage(idx)
        }
    }
    LaunchedEffect(pager.currentPage) { if (sorted.isNotEmpty()) strip.animateScrollToItem(pager.currentPage) }

    Box(Modifier.fillMaxSize().background(MacatPalette.Mint)) {
        // Figma 22: lime band behind the top half of the photo.
        com.macat.app.ui.components.LimeHeader(
            androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 340.dp,
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                ChunkyIconButton(R.drawable.ic_arrow_left, "Kembali", onBack, Modifier.align(Alignment.CenterStart), kind = IconButtonKind.Honey)
                TitlePill(spot?.let(::spotName) ?: "", Modifier.align(Alignment.Center).padding(horizontal = 64.dp))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (sorted.isEmpty()) {
                    Text("Belum ada foto di spot ini", style = MacatType.bodyMd, color = MacatPalette.Ink900, modifier = Modifier.align(Alignment.Center))
                } else {
                    HorizontalPager(pager, Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 12.dp) { i ->
                        com.macat.app.ui.components.ChunkySurface(
                            Modifier.fillMaxSize().padding(vertical = 8.dp), color = Color.White, foot = MacatPalette.Green300,
                            shape = RoundedCornerShape(28.dp), depth = 4.dp,
                        ) {
                            AsyncImage(
                                Uri.parse(sorted[i].mediaStoreUri), "Foto kucing",
                                Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(22.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(28.dp).background(Color(0x99231A1F), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) { Text("${pager.currentPage + 1} / ${sorted.size}", style = MacatType.labelSm, color = Color.White) }
                }
            }
            val photo = sorted.getOrNull(pager.currentPage)
            val cat = stickers.firstOrNull { it.photoId == photo?.id }
            if (photo != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    StickerBadge(cat?.thumbPath, Modifier.size(48.dp), ring = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cat?.displayName ?: "Foto", style = MacatType.titleLg, color = MacatPalette.Ink900)
                        Text(
                            SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("id")).format(Date(photo.takenAt)) +
                                (spot?.let { " · " + spotName(it) } ?: ""),
                            style = MacatType.caption, color = MacatPalette.Ink400, maxLines = 1,
                        )
                    }
                    if (cat != null) Text(
                        "Lihat kucing ›", style = MacatType.labelSm, color = MacatPalette.Green700,
                        modifier = Modifier.clickableNoRipple { onOpenSticker(cat.id) },
                    )
                }
            }
            LazyRow(state = strip, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(sorted, key = { _, p -> p.id }) { i, p ->
                    val sel = i == pager.currentPage
                    AsyncImage(
                        Uri.parse(p.mediaStoreUri), null,
                        Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                            .border(if (sel) 3.dp else 0.dp, if (sel) MacatPalette.Honey400 else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickableNoRipple { scope.launch { pager.animateScrollToPage(i) } },
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            ChunkyButton(
                "Buka di Galeri HP", { photo?.let { ShareHelper.openInGallery(context, Uri.parse(it.mediaStoreUri)) } },
                Modifier.fillMaxWidth().padding(16.dp), kind = ButtonKind.Light, trailingIcon = R.drawable.ic_image,
                enabled = photo != null,
            )
        }
    }
}
