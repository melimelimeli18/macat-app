package com.macat.app.feature.stickers

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.macat.app.data.db.displayName
import com.macat.app.R
import com.macat.app.collage.indonesianMonth
import com.macat.app.container
import com.macat.app.data.PatPatStore
import com.macat.app.data.db.PhotoSource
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
import com.macat.app.ui.components.MacatToast
import com.macat.app.ui.components.MacatTopBar
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauDialog
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.Plank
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

/** 13 Detail Kucing (+ 14 hapus, 14b beri nama, 14c/d bagikan, 29 masukkan ke PatPat). */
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
    val stickers by remember { c.repo.observeStickers() }.collectAsState(emptyList())
    val patPat by remember { c.patPat.data }.collectAsState(null)
    var showDelete by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showSlotPick by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    var deleted by remember { mutableStateOf(false) }

    LaunchedEffect(deleted) { if (deleted) onBack() }
    val s = sticker ?: run {
        Box(Modifier.fillMaxSize().dotGrid())
        return
    }
    val title = s.displayName
    val catKey = "s${s.id}"
    val pop = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, MacatMotion.bouncy()) }

    // PatPat slots 2… (slot 1 is MauMau).
    val userSlots = (patPat?.slots ?: emptyList()).let { saved ->
        List(PatPatStore.slotCount(stickers.size) - 1) { i -> saved.getOrNull(i)?.takeIf { k -> stickers.any { "s${it.id}" == k } } }
    }
    val inPatPat = catKey in userSlots

    fun putInPatPat(slot: Int) {
        scope.launch {
            c.patPat.setSlot(slot, catKey)
            showSlotPick = false
            toast = "🎊 $title masuk PatPat! 🐾"
        }
    }

    Box(Modifier.fillMaxSize().dotGrid()) {
        LimeHeader(464.dp)
        BgPaw(45.dp, -16f, Modifier.offset(x = 14.dp, y = 590.dp))
        BgPaw(56.dp, 14f, Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 700.dp))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MacatTopBar(title, onBack, action = {
                ChunkyIconButton(R.drawable.ic_more, "Lainnya", { showMore = true })
            })
            // Cat standing on a plank (Figma: sticker 240 at y 142, plank 236 × 22 at y 376).
            Box(Modifier.padding(top = 30.dp).size(240.dp, 258.dp), contentAlignment = Alignment.TopCenter) {
                Plank(Modifier.offset(y = 234.dp).width(236.dp), height = 22.dp)
                ContactShadow(Modifier.offset(y = 231.dp).size(160.dp, 14.dp))
                // Cut-outs keep a few dp of transparent margin under the paws; nudge so the cat stands on the plank.
                StickerCutout(
                    s.filePath,
                    Modifier.offset(y = 12.dp).size(240.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) },
                    contentDescription = title,
                    alignment = Alignment.BottomCenter,
                )
            }
            Spacer(Modifier.height(27.dp))
            ChunkyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            Uri.parse(s.mediaStoreUri), "Foto asli",
                            Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MacatPalette.Honey200),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(Modifier.clickableNoRipple { showRename = true }, verticalAlignment = Alignment.CenterVertically) {
                                Text(title, style = MacatType.headlineMd, color = MacatPalette.Ink900, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Spacer(Modifier.width(6.dp))
                                Icon(painterResource(R.drawable.ic_edit), "Beri nama", tint = MacatPalette.Ink400, modifier = Modifier.size(18.dp))
                            }
                            val source = when (s.source) { PhotoSource.CAMERA -> "Kamera"; PhotoSource.IMPORT -> "Impor"; PhotoSource.DEMO -> "Contoh" }
                            Text(
                                SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("id")).format(Date(s.takenAt)) + " · $source",
                                style = MacatType.caption, color = MacatPalette.Ink400,
                            )
                            Text(
                                "Lihat foto asli ›", style = MacatType.labelSm, color = MacatPalette.Honey700,
                                modifier = Modifier.padding(top = 2.dp).clickableNoRipple {
                                    if (s.spotId != null) onOpenSpot(s.spotId, s.id)
                                    else ShareHelper.openInGallery(context, Uri.parse(s.mediaStoreUri))
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (s.isFavorite) InfoTag("❤️ Favorit", MacatPalette.Pink100, MacatPalette.Pink700)
                        val month = s.monthKey.substringAfter("-").toIntOrNull() ?: 1
                        InfoTag(indonesianMonth(month), MacatPalette.Honey100, MacatPalette.Honey700)
                        InfoTag("Outline putih", MacatPalette.Sky100, MacatPalette.Sky700)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Action(
                    R.drawable.ic_heart_solid, if (s.isFavorite) "Difavoritkan" else "Favorit",
                    fill = if (s.isFavorite) MacatPalette.Pink500 else MacatPalette.White,
                    tint = if (s.isFavorite) MacatPalette.White else MacatPalette.Pink400,
                    labelColor = if (s.isFavorite) MacatPalette.Pink700 else MacatPalette.Ink900,
                ) { scope.launch { c.repo.setFavorite(s.id, !s.isFavorite) } }
                Action(R.drawable.ic_tab_patpat, if (inPatPat) "Di PatPat" else "PatPat", tint = MacatPalette.Pink300) {
                    when {
                        inPatPat -> toast = "$title sudah ada di PatPat 💕"
                        userSlots.indexOf(null) >= 0 -> putInPatPat(userSlots.indexOf(null))
                        else -> showSlotPick = true
                    }
                }
                Action(R.drawable.ic_edit, "Beri nama") { showRename = true }
                Action(R.drawable.ic_share, "Bagikan") { showShare = true }
                Action(R.drawable.ic_trash, "Hapus", fill = MacatPalette.Cherry, foot = MacatPalette.Cherry600, tint = MacatPalette.White) { showDelete = true }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(40.dp))
            ChunkyButton(
                "Pakai di Kolase", { onUseInCollage(s.id) },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                trailingIcon = R.drawable.ic_sparkle,
            )
        }

        AnimatedVisibility(
            toast != null, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.statusBarsPadding().padding(top = 396.dp, start = 24.dp, end = 24.dp),
        ) { MacatToast(toast ?: "", onDismiss = { toast = null }) }
    }

    if (showDelete) {
        MauMauDialog(
            mood = MauMauMood.Curious,
            title = "Hapus $title dari koleksi?",
            body = "$title hilang dari koleksi, tapi foto aslinya tetap aman di Galeri.",
            confirmText = "Hapus",
            onConfirm = { scope.launch { c.repo.deleteSticker(s.id); showDelete = false; deleted = true } },
            dismissText = "Jangan deh",
            onDismiss = { showDelete = false },
            confirmKind = ButtonKind.Danger,
        )
    }
    if (showRename) {
        NameDialog(s.catName ?: "", onDismiss = { showRename = false }) { name ->
            c.repo.setName(s.id, name)
            showRename = false
        }
    }
    if (showShare) {
        ShareSheet(
            title = title, stickerPath = s.filePath,
            onDismiss = { showShare = false },
            onCopied = { toast = "🎊 Foto $title disalin! 🐾" },
            onSaved = { toast = "Foto $title tersimpan di Galeri" },
        )
    }
    if (showSlotPick) {
        MacatSheet(onDismiss = { showSlotPick = false }) {
            Text("Slot PatPat penuh", style = MacatType.titleLg, color = MacatPalette.Ink900)
            Text("Pilih kucing yang mau digantikan $title.", style = MacatType.caption, color = MacatPalette.Ink500)
            Spacer(Modifier.height(12.dp))
            userSlots.forEachIndexed { i, key ->
                val other = stickers.firstOrNull { "s${it.id}" == key }
                SheetRow(R.drawable.ic_tab_patpat, "Slot ${i + 2} · ${other?.displayName ?: "Kosong"}", tint = MacatPalette.Ink900) { putInPatPat(i) }
            }
            TextAction("Batal", { showSlotPick = false }, Modifier.align(Alignment.CenterHorizontally))
        }
    }
    if (showMore) {
        MacatSheet(onDismiss = { showMore = false }) {
            SheetRow(R.drawable.ic_image, "Buka foto di Galeri HP") { showMore = false; ShareHelper.openInGallery(context, Uri.parse(s.mediaStoreUri)) }
            SheetRow(R.drawable.ic_share, "Bagikan") { showMore = false; showShare = true }
            SheetRow(R.drawable.ic_trash, "Hapus dari koleksi", tint = MacatPalette.Cherry) { showMore = false; showDelete = true }
        }
    }
}

@Composable
private fun InfoTag(text: String, bg: Color, fg: Color) {
    Box(Modifier.background(bg, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) {
        Text(text, style = MacatType.labelSm, color = fg, maxLines = 1)
    }
}

/** Figma "actions": 48 dp icon button (white + green foot, or filled) with a label under it. */
@Composable
private fun Action(
    @DrawableRes icon: Int,
    label: String,
    fill: Color = MacatPalette.White,
    foot: Color = MacatPalette.Green300,
    tint: Color = MacatPalette.Ink900,
    labelColor: Color = MacatPalette.Ink900,
    onClick: () -> Unit,
) {
    Column(Modifier.width(74.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChunkySurface(
            Modifier.size(48.dp, 51.dp), color = fill, foot = foot, shape = RoundedCornerShape(16.dp), depth = 3.dp,
            onClick = onClick, glow = if (fill == MacatPalette.Cherry) Color.Transparent else MacatPalette.GreenGlow, glowElevation = 6.dp,
        ) {
            Icon(painterResource(icon), label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(label, style = MacatType.labelSm, color = labelColor, maxLines = 1)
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

private data class Target(val target: ShareTarget, val label: String, @DrawableRes val icon: Int, val color: Color)

private val TARGETS = listOf(
    Target(ShareTarget.WHATSAPP, "WhatsApp", R.drawable.ic_share_whatsapp, Color(0xFF25D366)),
    Target(ShareTarget.INSTAGRAM, "Instagram", R.drawable.ic_share_instagram, Color(0xFFE1306C)),
    Target(ShareTarget.X, "X", R.drawable.ic_share_x, Color(0xFF141414)),
    Target(ShareTarget.FACEBOOK, "Facebook", R.drawable.ic_share_facebook, Color(0xFF1877F2)),
    Target(ShareTarget.TELEGRAM, "Telegram", R.drawable.ic_share_telegram, Color(0xFF29A9EB)),
)

/** 14c / 14d Bagikan ke sosmed: share targets, copy the photo, save it to the gallery. */
@Composable
private fun ShareSheet(title: String, stickerPath: String, onDismiss: () -> Unit, onCopied: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val file = File(stickerPath)
    MacatSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(76.dp).background(MacatPalette.Cream100, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                StickerCutout(stickerPath, Modifier.size(64.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Bagikan $title", style = MacatType.titleLg, color = MacatPalette.Ink900, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Pamerin kucing temuanmu ke teman-teman.", style = MacatType.caption, color = MacatPalette.Ink500)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TARGETS.forEach { t ->
                ShareTargetItem(t.label, t.color, iconRes = t.icon, iconTint = null) {
                    if (!ShareHelper.share(context, file, t.target)) {
                        error = "${t.label} belum terpasang. Coba \"Lainnya\"."
                    } else onDismiss()
                }
            }
            ShareTargetItem("Lainnya", MacatPalette.Cream100, iconRes = R.drawable.ic_more, iconTint = MacatPalette.Ink900) {
                ShareHelper.share(context, file, ShareTarget.OTHER); onDismiss()
            }
        }
        error?.let { Text(it, style = MacatType.caption, color = MacatPalette.Cherry, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(16.dp))
        ChunkyButton(
            if (copied) "Foto Disalin" else "Salin Foto",
            {
                ShareHelper.copyImage(context, file, title)
                copied = true
                onCopied()
            },
            Modifier.fillMaxWidth(), trailingIcon = if (copied) R.drawable.ic_check else R.drawable.ic_copy,
        )
        Spacer(Modifier.height(12.dp))
        ChunkyButton(
            if (saving) "Menyimpan…" else "Simpan ke Galeri",
            {
                if (saving) return@ChunkyButton
                saving = true
                scope.launch {
                    try {
                        val bmp = android.graphics.BitmapFactory.decodeFile(stickerPath) ?: error("decode failed")
                        c.storage.saveToGallery(bmp, "MaCat_${title.replace(' ', '_')}", png = true)
                        onSaved()
                        onDismiss()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = "Gagal menyimpan ke Galeri. Coba lagi ya."
                    } finally {
                        saving = false
                    }
                }
            },
            Modifier.fillMaxWidth(), kind = ButtonKind.Cream, height = 48.dp, textStyle = MacatType.labelMd,
            trailingIcon = R.drawable.ic_download, enabled = !saving,
        )
    }
}

@Composable
private fun ShareTargetItem(label: String, color: Color, @DrawableRes iconRes: Int, iconTint: Color?, onClick: () -> Unit) {
    Column(Modifier.widthIn(min = 52.dp).clickableNoRipple(onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(52.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
            if (iconTint == null) Image(painterResource(iconRes), label, Modifier.size(26.dp))
            else Icon(painterResource(iconRes), label, tint = iconTint, modifier = Modifier.size(26.dp))
        }
        Text(label, style = MacatType.labelSm.copy(fontSize = 11.sp, letterSpacing = 0.sp), color = MacatPalette.Ink900, maxLines = 1, softWrap = false)
    }
}

/**
 * 14b Dialog · Beri Nama: MauMau peeks over a card with a 20-character field.
 * [onSave] runs before the dialog closes; on failure the dialog stays open with the name kept.
 */
@Composable
fun NameDialog(initial: String, onDismiss: () -> Unit, title: String = "Kasih nama kucingnya", onSave: suspend (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.padding(horizontal = 41.dp).widthIn(max = 340.dp)) {
            ChunkyCard(Modifier.padding(top = 60.dp).fillMaxWidth(), radius = 28.dp) {
                Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 76.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, style = MacatType.headlineMd, color = MacatPalette.Ink900, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    BasicTextField(
                        value = name, onValueChange = { name = it.take(20); error = null }, singleLine = true,
                        textStyle = MacatType.bodyLg.copy(color = MacatPalette.Ink900),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (name.isEmpty()) Text("Oyen, Belang, Mochi…", style = MacatType.bodyLg, color = MacatPalette.Ink300)
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).background(MacatPalette.Cream50, RoundedCornerShape(16.dp))
                            .border(2.dp, MacatPalette.Green400, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                    Text(
                        error ?: "${name.length}/20", style = MacatType.caption,
                        color = if (error != null) MacatPalette.Cherry else MacatPalette.Ink400,
                        textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    ChunkyButton(
                        if (saving) "Menyimpan…" else "Simpan Nama",
                        {
                            if (saving) return@ChunkyButton
                            saving = true
                            scope.launch {
                                try { onSave(name.trim()) }
                                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                                catch (e: Exception) { error = "Gagal menyimpan. Coba lagi ya." }
                                finally { saving = false }
                            }
                        },
                        Modifier.fillMaxWidth(), height = 48.dp, textStyle = MacatType.labelLg, enabled = !saving,
                    )
                    TextAction("Batal", onDismiss, Modifier.padding(top = 4.dp))
                }
            }
            MauMau(MauMauMood.Curious, Modifier.align(Alignment.TopCenter), width = 128.dp)
        }
    }
}

/** Bottom-sheet rename (still used for spots on the map). */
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
                    if (name.isEmpty()) Text("Warung Bu Sri, Taman…", style = MacatType.bodyLg, color = MacatPalette.Ink300)
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp).background(MacatPalette.White, RoundedCornerShape(16.dp))
                .border(2.dp, MacatPalette.Green400, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        )
        Spacer(Modifier.height(16.dp))
        ChunkyButton("Simpan", { onSave(name) }, Modifier.fillMaxWidth())
        TextAction("Batal", onDismiss, Modifier.align(Alignment.CenterHorizontally))
    }
}
