package com.macat.app.feature.share

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.macat.app.R
import com.macat.app.collage.indonesianMonth
import com.macat.app.collage.slotCount
import com.macat.app.collage.titleFor
import com.macat.app.container
import com.macat.app.data.CatRepository
import com.macat.app.data.db.CollageEntity
import com.macat.app.feature.settings.SettingsSheet
import com.macat.app.feature.stats.CatStats
import com.macat.app.feature.stats.StatsImage
import com.macat.app.feature.templates.TemplatePreview
import com.macat.app.share.ShareHelper
import com.macat.app.share.ShareTarget
import com.macat.app.ui.components.BgPaw
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.ContactShadow
import com.macat.app.ui.components.LimeHeader
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.MauMauInBed
import com.macat.app.ui.components.NameTag
import com.macat.app.ui.components.Plank
import com.macat.app.ui.components.SisalPost
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.components.clickableNoRipple
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 15 Bagikan: today / month / year / total stats, the collage template and the collage archive on a cat tree. */
@Composable
fun ShareHubScreen(onOpenEditor: (String) -> Unit, onOpenCollage: (Long) -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val stickers by remember { c.repo.observeStickers() }.collectAsState(emptyList())
    val collages by remember { c.repo.observeCollages() }.collectAsState(emptyList())
    val stats = CatStats.from(stickers)
    val now = LocalDate.now()
    var showSettings by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<CollageEntity?>(null) }
    val hero = remember { c.templates.featured }
    val nowKey = CatRepository.monthKey(System.currentTimeMillis())
    val thisMonth = stickers.filter { it.monthKey == nowKey }

    fun shareStats() {
        if (sharing) return
        sharing = true
        scope.launch {
            val file = withContext(Dispatchers.IO) { StatsImage.render(context, stats, now) }
            sharing = false
            if (!ShareHelper.share(context, file, ShareTarget.OTHER)) {
                Toast.makeText(context, "Nggak ada app untuk berbagi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(Modifier.fillMaxSize().dotGrid()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth()) {
                LimeHeader(260.dp) // the hero card overlaps the header edge like in Figma
                MauMauInBed(204.dp, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 90.dp))
                BgPaw(34.dp, 18f, Modifier.offset(x = 311.dp, y = 526.dp))
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp).padding(top = 12.dp)) {
                    Row(Modifier.fillMaxWidth().height(170.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text("Bagikan", style = MacatType.headlineLg, color = MacatPalette.White)
                            Text("Pamerkan statistik dan kolase kucingmu", style = MacatType.bodyMd, color = MacatPalette.White)
                        }
                        ChunkyIconButton(R.drawable.ic_settings, "Pengaturan", { showSettings = true })
                    }
                    Spacer(Modifier.height(12.dp))
                    // Hero: today
                    ChunkyCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatLabel("Kucing hari ini")
                                Text("${now.dayOfMonth} ${indonesianMonth(now.monthValue)} ${now.year}", style = MacatType.caption, color = MacatPalette.Ink500)
                            }
                            Text(stats.today.toString(), style = MacatType.display.copy(fontSize = 52.sp, lineHeight = 54.sp), color = MacatPalette.Ink900)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallStat("Bulan ini", stats.month, indonesianMonth(now.monthValue), Modifier.weight(1f))
                    SmallStat("Tahun ini", stats.year, "${now.year}", Modifier.weight(1f))
                    SmallStat("Total", stats.total, "Semua kucing", Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                ChunkyButton(
                    if (sharing) "Menyiapkan…" else "Bagikan Statistik", ::shareStats, Modifier.fillMaxWidth(),
                    trailingIcon = R.drawable.ic_share, enabled = !sharing,
                )

                Spacer(Modifier.height(28.dp))
                Text("Kolase", style = MacatType.titleLg, color = MacatPalette.Ink900)
                Spacer(Modifier.height(12.dp))
                ChunkySurface(
                    Modifier.fillMaxWidth(), color = MacatPalette.Honey400, foot = MacatPalette.Honey600,
                    shape = RoundedCornerShape(28.dp), depth = 5.dp, glow = MacatPalette.GreenGlow,
                    contentAlignment = Alignment.TopStart,
                ) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 166.dp).padding(start = 18.dp, end = 22.dp, top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // "BARU" only while this template has never been used for a saved collage.
                            if (collages.none { it.templateId == hero.id }) {
                                Text(
                                    "BARU", style = MacatType.labelSm, color = Color.White,
                                    modifier = Modifier.background(MacatPalette.Ink900, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text(hero.titleFor(now.monthValue).replace("\n", " "), style = MacatType.headlineMd, color = MacatPalette.Ink900)
                            Text(hero.layoutLabel.replace("Foto ·", "Foto ${hero.slotCount} Kotak ·"), style = MacatType.labelSm, color = MacatPalette.Honey700)
                            Text(
                                if (thisMonth.isEmpty()) "Belum ada kucing bulan ini" else "${thisMonth.size} kucing bulan ini siap dipakai",
                                style = MacatType.labelSm, color = MacatPalette.Honey700,
                            )
                            ChunkyButton(
                                "Buat Kolase", { onOpenEditor(hero.id) }, Modifier.width(163.dp).padding(top = 6.dp),
                                kind = ButtonKind.Strong, height = 39.dp, textStyle = MacatType.labelMd.copy(fontSize = 13.sp),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        TemplatePreview(hero, thisMonth.take(hero.slotCount).map { it.thumbPath }, Modifier.width(73.dp).rotate(5f))
                    }
                }

                Spacer(Modifier.height(28.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Arsip kolase", style = MacatType.titleLg, color = MacatPalette.Ink900, modifier = Modifier.weight(1f))
                    if (collages.isNotEmpty()) {
                        Box(Modifier.background(MacatPalette.Cream200, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text("${collages.size} kolase", style = MacatType.labelSm, color = MacatPalette.Ink500)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (collages.isEmpty()) {
                    Text(
                        "Belum ada kolase. Kolase yang kamu simpan muncul di sini, dan kucing di dalamnya nggak bisa dipakai di kolase lain.",
                        style = MacatType.bodyMd, color = MacatPalette.Ink500,
                    )
                } else {
                    collages.chunked(3).forEach { row ->
                        ArchiveShelf(row, onOpen = onOpenCollage, onDelete = { confirmDelete = it })
                        Spacer(Modifier.height(12.dp))
                    }
                }
                Spacer(Modifier.height(140.dp))
            }
        }
    }

    if (showSettings) SettingsSheet(onDismiss = { showSettings = false })
    confirmDelete?.let { col ->
        MacatSheet(onDismiss = { confirmDelete = null }) {
            Text("Hapus dari arsip?", style = MacatType.headlineMd, color = MacatPalette.Ink900)
            Spacer(Modifier.height(4.dp))
            Text(
                "\"${col.title.replace("\n", " ")}\" dihapus dari arsip. ${col.stickerIds.size} kucing di dalamnya bisa dipakai lagi di kolase lain.",
                style = MacatType.bodyMd, color = MacatPalette.Ink500,
            )
            Spacer(Modifier.height(16.dp))
            ChunkyButton("Hapus Kolase", { scope.launch { c.repo.deleteCollage(col.id) }; confirmDelete = null }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger)
            TextAction("Batal", { confirmDelete = null }, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun StatLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Ink900, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MacatType.labelMd, color = MacatPalette.Ink900, maxLines = 1)
    }
}

@Composable
private fun SmallStat(label: String, value: Int, sub: String, modifier: Modifier) {
    ChunkyCard(modifier, depth = 3.dp, glow = MacatPalette.GreenGlow.copy(alpha = 0.15f)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StatLabel(label)
            Text(value.toString(), style = MacatType.display.copy(fontSize = 40.sp, lineHeight = 44.sp), color = MacatPalette.Ink900)
            Text(sub, style = MacatType.caption, color = MacatPalette.Ink500, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** One shelf of up to three saved collages (Figma "cat-tree / arsip"). */
@Composable
private fun ArchiveShelf(row: List<CollageEntity>, onOpen: (Long) -> Unit, onDelete: (CollageEntity) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(262.dp)) {
        val colW = (maxWidth - 20.dp) / 3 // 3 columns with 10 dp outer margin
        SisalPost(202.dp, Modifier.offset(x = 28.dp, y = 30.dp))
        SisalPost(202.dp, Modifier.offset(x = maxWidth - 48.dp, y = 30.dp))
        Plank(Modifier.offset(y = 190.dp))
        row.forEachIndexed { i, col ->
            val x = 10.dp + colW * i + (colW - 104.dp) / 2
            ArchiveItem(col, x, onOpen = { onOpen(col.id) }, onDelete = { onDelete(col) })
        }
    }
}

@Composable
private fun ArchiveItem(collage: CollageEntity, x: Dp, onOpen: () -> Unit, onDelete: () -> Unit) {
    val d = remember(collage.createdAt) { Instant.ofEpochMilli(collage.createdAt).atZone(ZoneId.systemDefault()).toLocalDate() }
    ContactShadow(Modifier.offset(x = x, y = 188.dp).size(104.dp, 10.dp))
    Box(
        Modifier.offset(x = x, y = 8.dp).size(104.dp, 184.9.dp)
            .shadow(4.dp, RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp)).background(MacatPalette.Cream100)
            .border(4.dp, MacatPalette.White, RoundedCornerShape(9.dp))
            .clickableNoRipple(onOpen),
    ) {
        collage.exportedPath?.let { path ->
            AsyncImage(File(path), collage.title, Modifier.fillMaxSize().padding(4.dp).aspectRatio(9f / 16f), contentScale = ContentScale.Crop)
        }
    }
    Box(Modifier.offset(x = x, y = 203.dp).width(104.dp), contentAlignment = Alignment.Center) {
        NameTag(indonesianMonth(d.monthValue))
    }
    Text(
        "${d.dayOfMonth} ${indonesianMonth(d.monthValue).take(3)} ${d.year}",
        style = MacatType.caption, color = MacatPalette.Ink500,
        modifier = Modifier.offset(x = x, y = 238.dp).width(104.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    Box(
        Modifier.offset(x = x + 86.dp, y = (-4).dp).size(28.dp)
            .shadow(2.dp, CircleShape, ambientColor = MacatPalette.GreenGlow, spotColor = MacatPalette.GreenGlow)
            .background(MacatPalette.White, CircleShape).clickableNoRipple(onDelete),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.ic_trash), "Hapus kolase", tint = MacatPalette.Ink900, modifier = Modifier.size(16.dp))
    }
}
