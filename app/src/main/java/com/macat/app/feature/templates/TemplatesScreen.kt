package com.macat.app.feature.templates

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.collage.CollageFormat
import com.macat.app.collage.TemplateDef
import com.macat.app.collage.indonesianMonth
import com.macat.app.collage.slotCount
import com.macat.app.collage.titleFor
import com.macat.app.container
import com.macat.app.data.CatRepository
import com.macat.app.feature.settings.SettingsSheet
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MacatBadge
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** 15 Templates */
@Composable
fun TemplatesScreen(onOpenEditor: (String) -> Unit) {
    val c = LocalContext.current.container
    val stickers by remember { c.repo.observeStickers() }.collectAsState(emptyList())
    var showSettings by remember { mutableStateOf(false) }
    // Themes aren't monthly: every theme uses the phone's current month in its title.
    val nowMonth = LocalDate.now().monthValue
    val hero = remember { c.templates.featured }
    val others = remember { c.templates.all.filter { it.id != hero.id } }
    val nowKey = CatRepository.monthKey(System.currentTimeMillis())
    val thisMonth = stickers.filter { it.monthKey == nowKey }

    LazyColumn(
        Modifier.fillMaxSize().dotGrid(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Templates", style = MacatType.headlineLg, color = MacatPalette.Ink900)
                    Text("Kolase ${indonesianMonth(nowMonth)} siap pamer", style = MacatType.bodyMd, color = MacatPalette.Ink500)
                }
                ChunkyIconButton(R.drawable.ic_settings, "Pengaturan", { showSettings = true })
            }
        }
        item {
            // Hero: this month's template
            ChunkySurface(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                color = MacatPalette.Honey400, foot = MacatPalette.Honey600, shape = RoundedCornerShape(28.dp), depth = 5.dp,
                contentAlignment = Alignment.TopStart,
            ) {
                Row(Modifier.padding(18.dp)) {
                    Column(Modifier.weight(1f)) {
                        MacatBadge("BARU", bg = MacatPalette.Ink900)
                        Spacer(Modifier.height(10.dp))
                        Text(hero.titleFor(nowMonth).replace("\n", " "), style = MacatType.headlineMd, color = MacatPalette.Ink900)
                        Spacer(Modifier.height(4.dp))
                        Text("${hero.themeName} · ${hero.layoutLabel}", style = MacatType.labelSm, color = MacatPalette.Ink700)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (thisMonth.isEmpty()) "Belum ada stiker bulan ini" else "${thisMonth.size} stiker bulan ini siap dipakai",
                            style = MacatType.caption, color = MacatPalette.Ink700,
                        )
                        Spacer(Modifier.height(14.dp))
                        ChunkyButton("Buat Kolase", { onOpenEditor(hero.id) }, kind = ButtonKind.Strong, height = 48.dp,
                            textStyle = MacatType.labelMd)
                    }
                    Spacer(Modifier.width(12.dp))
                    TemplatePreview(hero, thisMonth.take(hero.slotCount).map { it.thumbPath }, Modifier.width(104.dp).padding(top = 8.dp).rotate(5f))
                }
            }
        }
        if (others.isNotEmpty()) item {
            Text("Pilih tema", style = MacatType.titleLg, color = MacatPalette.Ink900, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        items(others, key = { it.id }) { t ->
            ChunkyCard(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                onClick = if (t.available) ({ onOpenEditor(t.id) }) else null,
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TemplatePreview(t, emptyList(), Modifier.width(56.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.themeName, style = MacatType.titleMd, color = if (t.available) MacatPalette.Ink900 else MacatPalette.Ink400)
                        Text(
                            if (t.available) "${t.layoutLabel} · ${indonesianMonth(nowMonth)}" else "Segera hadir · v1.1",
                            style = MacatType.caption, color = MacatPalette.Ink400,
                        )
                    }
                    if (t.available) ChunkyIconButton(R.drawable.ic_chevron_right, "Buka", { onOpenEditor(t.id) }, kind = IconButtonKind.Honey, size = 40.dp, iconSize = 20.dp)
                }
            }
        }
    }
    if (showSettings) SettingsSheet(onDismiss = { showSettings = false })
}

/** Small live render of a template (story format). */
@Composable
fun TemplatePreview(template: TemplateDef, thumbs: List<String?>, modifier: Modifier = Modifier) {
    val renderer = LocalContext.current.container.renderer
    var bmp by remember(template.id, thumbs) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(template.id, thumbs) {
        bmp = withContext(Dispatchers.Default) {
            renderer.render(template, CollageFormat.STORY, template.titleFor(), List(template.slotCount) { thumbs.getOrNull(it) }, 270, drawEmptySlots = true)
        }
    }
    Box(modifier.aspectRatio(9f / 16f).shadow(4.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(MacatPalette.Cream200)) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) }
    }
}
