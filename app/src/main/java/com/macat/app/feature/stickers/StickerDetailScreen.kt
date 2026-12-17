package com.macat.app.feature.stickers

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.macat.app.R
import com.macat.app.collage.indonesianMonth
import com.macat.app.container
import com.macat.app.data.db.PhotoSource
import com.macat.app.share.ShareHelper
import com.macat.app.share.ShareTarget
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MacatSheet
import com.macat.app.ui.components.MacatTag
import com.macat.app.ui.components.MacatTopBar
import com.macat.app.ui.components.MacoDialog
import com.macat.app.ui.components.MacoMood
import com.macat.app.ui.components.StickerCutout
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.clickableNoRipple
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 13 Detail Stiker (+ 14 Dialog Hapus, rename sheet). */
@Composable
fun StickerDetailScreen(
    stickerId: Long,
    onBack: () -> Unit,
    onUseInCollage: (Long) -> Unit,
    onOpenSpot: (spotId: Long, stickerId: Long) -> Unit,
) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val sticker by remember(stickerId) { c.repo.observeSticker(stickerId) }.collectAsState(null)
    var showDelete by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var deleted by remember { mutableStateOf(false) }

    LaunchedEffect(deleted) { if (deleted) onBack() }
    val s = sticker ?: run {
        Box(Modifier.fillMaxSize().dotGrid())
        return
    }
    val title = s.catName ?: "Kucing #${s.id}"
    val pop = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, MacatMotion.bouncy()) }

    fun share() {
        val ok = ShareHelper.share(context, File(s.filePath), ShareTarget.OTHER)
        if (!ok) android.widget.Toast.makeText(context, "Nggak ada app untuk berbagi", android.widget.Toast.LENGTH_SHORT).show()
    }

    Box(Modifier.fillMaxSize().dotGrid()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MacatTopBar(title, onBack, action = {
                ChunkyIconButton(R.drawable.ic_more, "Lainnya", { showMore = true })
            })
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
                // Only the cat's body (transparent cut-out) on top of a round container.
                Box(Modifier.size(270.dp).background(MacatPalette.Honey100, CircleShape))
                StickerCutout(
                    s.filePath,
                    Modifier.size(240.dp).rotate(s.rotation).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                )
            }
            Spacer(Modifier.height(20.dp))
            ChunkyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        Uri.parse(s.mediaStoreUri), "Foto asli",
                        Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MacatPalette.Cream200),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.clickableNoRipple { showRename = true }, verticalAlignment = Alignment.CenterVertically) {
                            Text(title, style = MacatType.titleLg, color = MacatPalette.Ink900, maxLines = 1)
                            Spacer(Modifier.width(6.dp))
                            Icon(painterResource(R.drawable.ic_edit), "Beri nama", tint = MacatPalette.Ink400, modifier = Modifier.size(16.dp))
                        }
                        val source = when (s.source) { PhotoSource.CAMERA -> "Kamera"; PhotoSource.IMPORT -> "Impor"; PhotoSource.DEMO -> "Contoh" }
                        Text(
                            SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("id")).format(Date(s.takenAt)) + " · $source",
                            style = MacatType.caption, color = MacatPalette.Ink400,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Lihat foto asli ›", style = MacatType.labelSm, color = MacatPalette.Sky500,
                            modifier = Modifier.clickableNoRipple {
                                if (s.spotId != null) onOpenSpot(s.spotId, s.id)
                                else ShareHelper.openInGallery(context, Uri.parse(s.mediaStoreUri))
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.isFavorite) MacatTag("Favorit", MacatPalette.Pink100, MacatPalette.Pink400, icon = R.drawable.ic_heart_paw)
                val month = s.monthKey.substringAfter("-").toIntOrNull() ?: 1
                MacatTag(indonesianMonth(month), MacatPalette.Honey100, MacatPalette.Honey600)
                MacatTag("Outline putih", MacatPalette.Sky100, MacatPalette.Sky500)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(R.drawable.ic_heart_paw, if (s.isFavorite) "Favorit" else "Favorit", Modifier.weight(1f),
                    tint = if (s.isFavorite) MacatPalette.Cherry else MacatPalette.Ink500) {
                    scope.launch { c.repo.setFavorite(s.id, !s.isFavorite) }
                }
                ActionTile(R.drawable.ic_edit, "Beri nama", Modifier.weight(1f)) { showRename = true }
                ActionTile(R.drawable.ic_share, "Bagikan", Modifier.weight(1f)) { share() }
                ActionTile(R.drawable.ic_trash, "Hapus", Modifier.weight(1f), tint = MacatPalette.Cherry, danger = true) { showDelete = true }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(20.dp))
            ChunkyButton(
                "Pakai di Kolase", { onUseInCollage(s.id) },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            )
        }
    }

    if (showDelete) {
        MacoDialog(
            mood = MacoMood.Curious,
            title = "Hapus stiker $title?",
            body = "Stikernya hilang dari koleksi, tapi foto aslinya tetap aman di Galeri.",
            confirmText = "Hapus",
            onConfirm = { showDelete = false; scope.launch { c.repo.deleteSticker(s.id); deleted = true } },
            dismissText = "Jangan deh",
            onDismiss = { showDelete = false },
            confirmKind = ButtonKind.Danger,
        )
    }
    if (showRename) {
        RenameSheet(s.catName ?: "", onDismiss = { showRename = false }) { name ->
            showRename = false
            scope.launch { c.repo.setName(s.id, name) }
        }
    }
    if (showMore) {
        MacatSheet(onDismiss = { showMore = false }) {
            SheetRow(R.drawable.ic_image, "Buka foto di Galeri HP") { showMore = false; ShareHelper.openInGallery(context, Uri.parse(s.mediaStoreUri)) }
            SheetRow(R.drawable.ic_download, "Simpan stiker ke Galeri") {
                showMore = false
                scope.launch {
                    val bmp = android.graphics.BitmapFactory.decodeFile(s.filePath)
                    if (bmp != null) {
                        c.storage.saveToGallery(bmp, "MaCat_sticker_${s.id}", png = true)
                        android.widget.Toast.makeText(context, "Stiker tersimpan di Galeri", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            SheetRow(R.drawable.ic_share, "Bagikan stiker") { showMore = false; share() }
            SheetRow(R.drawable.ic_trash, "Hapus stiker", tint = MacatPalette.Cherry) { showMore = false; showDelete = true }
        }
    }
}

@Composable
private fun ActionTile(
    @DrawableRes icon: Int,
    label: String,
    modifier: Modifier,
    tint: Color = MacatPalette.Ink500,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    ChunkySurface(
        modifier.height(76.dp),
        color = if (danger) MacatPalette.Pink100 else MacatPalette.White,
        foot = if (danger) MacatPalette.Pink400.copy(alpha = 0.5f) else MacatPalette.Cream300,
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MacatType.labelSm, color = if (danger) MacatPalette.Cherry else MacatPalette.Ink900)
        }
    }
}

@Composable
private fun SheetRow(@DrawableRes icon: Int, text: String, tint: Color = MacatPalette.Ink900, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickableNoRipple(onClick).padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, style = MacatType.bodyLg, color = tint)
    }
}

@Composable
fun RenameSheet(initial: String, onDismiss: () -> Unit, title: String = "Beri nama kucing", onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    MacatSheet(onDismiss = onDismiss) {
        Text(title, style = MacatType.headlineMd, color = MacatPalette.Ink900)
        Spacer(Modifier.height(12.dp))
        BasicTextField(
            value = name, onValueChange = { name = it.take(24) }, singleLine = true,
            textStyle = MacatType.bodyLg.copy(color = MacatPalette.Ink900),
            decorationBox = { inner ->
                Box {
                    if (name.isEmpty()) Text("Oyen, Belang, Mochi…", style = MacatType.bodyLg, color = MacatPalette.Ink300)
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp).background(MacatPalette.White, RoundedCornerShape(16.dp))
                .border(2.dp, MacatPalette.Honey400, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        )
        Spacer(Modifier.height(16.dp))
        ChunkyButton("Simpan", { onSave(name) }, Modifier.fillMaxWidth())
        TextAction("Batal", onDismiss, Modifier.align(Alignment.CenterHorizontally))
    }
}
