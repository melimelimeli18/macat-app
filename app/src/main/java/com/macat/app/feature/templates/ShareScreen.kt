package com.macat.app.feature.templates

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.macat.app.R
import com.macat.app.collage.CollageFormat
import com.macat.app.container
import com.macat.app.share.ShareHelper
import com.macat.app.share.ShareTarget
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.Confetti
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.PawLoader
import com.macat.app.ui.components.SpeechBubble
import com.macat.app.ui.components.Sunburst
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 18 Share · Kolase Jadi. Share = redirect to the target app with the image attached. */
@Composable
fun ShareScreen(collageId: Long, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<File?>(null) }
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var format by remember { mutableStateOf<CollageFormat?>(null) }
    var busy by remember { mutableStateOf(false) }

    suspend fun render(f: CollageFormat) {
        val col = c.repo.collage(collageId) ?: return
        val template = c.templates.byId(col.templateId)
        val ids = col.slots.split(",").map { it.toLongOrNull() }
        val all = c.repo.allStickers()
        val out = withContext(Dispatchers.IO) {
            val bmp = c.renderer.render(template, f, col.title, ids.map { id -> all.firstOrNull { it.id == id }?.thumbPath }, f.exportWidth)
            val existing = col.exportedPath?.let(::File)
            c.storage.writePng(bmp, existing ?: c.storage.newStickerFile("collage")).also { bmp.recycle() }
        }
        c.repo.saveCollage(col.copy(exportedPath = out.absolutePath))
        file = out
        image = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(out.absolutePath)?.asImageBitmap() }
    }

    LaunchedEffect(collageId) {
        val col = c.repo.collage(collageId) ?: return@LaunchedEffect
        val f = col.exportedPath?.let(::File)?.takeIf { it.exists() }
        if (f != null) {
            val bmp = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(f.absolutePath) }
            format = if (bmp != null && bmp.height.toFloat() / bmp.width > 1.5f) CollageFormat.STORY else CollageFormat.FEED
            file = f; image = bmp?.asImageBitmap()
        } else {
            format = CollageFormat.STORY; render(CollageFormat.STORY)
        }
    }

    fun shareTo(target: ShareTarget) {
        val f = file ?: return
        if (!ShareHelper.share(context, f, target)) {
            val name = if (target == ShareTarget.INSTAGRAM) "Instagram" else "WhatsApp"
            Toast.makeText(context, "$name belum terpasang. Pilih app lain, ya.", Toast.LENGTH_SHORT).show()
            ShareHelper.share(context, f, ShareTarget.OTHER)
        }
    }

    Box(Modifier.fillMaxSize().background(MacatPalette.Honey400)) {
        Sunburst(Modifier.fillMaxSize())
        Confetti(Modifier.fillMaxSize(), key = collageId)
        Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                ChunkyIconButton(R.drawable.ic_arrow_left, "Kembali ke editor", onBack, kind = IconButtonKind.White)
                Text("Kolase jadi!", style = MacatType.display, color = MacatPalette.Ink900, modifier = Modifier.align(Alignment.Center))
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                val aspect = if (format == CollageFormat.FEED) 4f / 5f else 9f / 16f
                val w = minOf(maxWidth * 0.62f, maxHeight * aspect)
                Box(Modifier.width(w).aspectRatio(aspect).rotate(-4f)) {
                    Box(Modifier.fillMaxSize().shadow(14.dp, RoundedCornerShape(12.dp)).background(Color.White, RoundedCornerShape(12.dp)).padding(6.dp)) {
                        val img = image
                        if (img == null || busy) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { PawLoader(tint = MacatPalette.Honey500) }
                        else Image(img, "Kolase", Modifier.fillMaxSize())
                    }
                    // Paperclip
                    Box(Modifier.align(Alignment.TopCenter).offset(y = (-12).dp).size(22.dp, 40.dp).rotate(8f)
                        .background(MacatPalette.Ink300, RoundedCornerShape(11.dp)).padding(4.dp).background(MacatPalette.Honey400, RoundedCornerShape(8.dp)))
                }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 8.dp)) {
                    SpeechBubble("Lucu banget!", Modifier.padding(start = 40.dp))
                    MauMau(MauMauMood.Amazed, width = 96.dp)
                }
            }
            // Share sheet
            Column(
                Modifier.fillMaxWidth().background(MacatPalette.Cream50, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Bagikan ke mana?", style = MacatType.headlineMd, color = MacatPalette.Ink900)
                Spacer(Modifier.height(4.dp))
                Text(
                    "App tujuan terbuka dengan gambar sudah terlampir. Kamu yang pilih Story, Feed, atau Status.",
                    style = MacatType.bodyMd, color = MacatPalette.Ink500, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ShareTile(R.drawable.ic_instagram, "Instagram", null, MacatPalette.White) { shareTo(ShareTarget.INSTAGRAM) }
                    ShareTile(R.drawable.ic_whatsapp, "WhatsApp", null, MacatPalette.White) { shareTo(ShareTarget.WHATSAPP) }
                    ShareTile(R.drawable.ic_download, "Simpan", MacatPalette.Ink900, MacatPalette.Honey100) {
                        val f = file ?: return@ShareTile
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                BitmapFactory.decodeFile(f.absolutePath)?.let { c.storage.saveToGallery(it, "MaCat_collage_${System.currentTimeMillis()}") } != null
                            }
                            Toast.makeText(context, if (ok) "Tersimpan di Galeri (album MaCat)" else "Gagal menyimpan", Toast.LENGTH_SHORT).show()
                        }
                    }
                    ShareTile(R.drawable.ic_more, "Lainnya", MacatPalette.Ink900, MacatPalette.Cream200) { shareTo(ShareTarget.OTHER) }
                }
                Spacer(Modifier.height(16.dp))
                format?.let { fmt ->
                    FormatToggle(fmt, { nf ->
                        if (nf != fmt && !busy) {
                            format = nf; busy = true
                            scope.launch { render(nf); busy = false }
                        }
                    })
                }
                Spacer(Modifier.height(12.dp))
                ChunkyButton("Selesai", onDone, Modifier.fillMaxWidth(), kind = ButtonKind.Strong)
            }
        }
    }
}

@Composable
private fun ShareTile(@DrawableRes icon: Int, label: String, tint: Color?, bg: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ChunkySurface(Modifier.size(60.dp), color = bg, shape = RoundedCornerShape(18.dp), onClick = onClick) {
            if (tint != null) Icon(painterResource(icon), label, tint = tint, modifier = Modifier.size(28.dp))
            else Image(painterResource(icon), label, Modifier.size(30.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MacatType.labelSm, color = MacatPalette.Ink900)
    }
}
