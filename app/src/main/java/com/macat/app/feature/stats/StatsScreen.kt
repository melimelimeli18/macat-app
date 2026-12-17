package com.macat.app.feature.stats

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.macat.app.R
import com.macat.app.collage.indonesianMonth
import com.macat.app.container
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.feature.settings.SettingsSheet
import com.macat.app.share.ShareHelper
import com.macat.app.share.ShareTarget
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.ChunkySurface
import com.macat.app.ui.components.Maco
import com.macat.app.ui.components.MacoMood
import com.macat.app.ui.components.dotGrid
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Cat counts by the day the cat was met (photo time). Every value starts at 0. */
data class CatStats(val today: Int = 0, val month: Int = 0, val year: Int = 0, val total: Int = 0) {
    companion object {
        fun from(stickers: List<StickerWithPhoto>, now: LocalDate = LocalDate.now()): CatStats {
            val zone = ZoneId.systemDefault()
            val days = stickers.map { Instant.ofEpochMilli(it.takenAt).atZone(zone).toLocalDate() }
            return CatStats(
                today = days.count { it == now },
                month = days.count { it.year == now.year && it.monthValue == now.monthValue },
                year = days.count { it.year == now.year },
                total = days.size,
            )
        }
    }
}

/** Statistik tab: today / this month / this year cat counts, shareable as an image. */
@Composable
fun StatsScreen() {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val stickers by remember { c.repo.observeStickers() }.collectAsState(emptyList())
    val stats = CatStats.from(stickers)
    val now = LocalDate.now()
    var showSettings by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }

    fun share() {
        if (sharing) return
        sharing = true
        scope.launch {
            val file = withContext(Dispatchers.IO) { StatsImage.render(context, stats, now) }
            sharing = false
            val ok = ShareHelper.share(context, file, ShareTarget.OTHER)
            if (!ok) Toast.makeText(context, "Nggak ada app untuk berbagi", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().dotGrid(),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Statistik", style = MacatType.headlineLg, color = MacatPalette.Ink900)
                    Text("Berapa kucing yang kamu temui", style = MacatType.bodyMd, color = MacatPalette.Ink500)
                }
                ChunkyIconButton(R.drawable.ic_settings, "Pengaturan", { showSettings = true })
            }
        }
        item {
            StatCard(
                label = "Kucing hari ini",
                sub = "${now.dayOfMonth} ${indonesianMonth(now.monthValue)} ${now.year}",
                value = stats.today,
                bg = MacatPalette.Honey400, foot = MacatPalette.Honey600,
                big = true,
                trailing = { Maco(if (stats.today > 0) MacoMood.Happy else MacoMood.Sleep, width = 96.dp) },
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Bulan ini", indonesianMonth(now.monthValue), stats.month, MacatPalette.White, MacatPalette.Cream300, Modifier.weight(1f), padded = false)
                StatCard("Tahun ini", "${now.year}", stats.year, MacatPalette.White, MacatPalette.Cream300, Modifier.weight(1f), padded = false)
            }
        }
        item {
            StatCard("Total semua kucing", "Sejak pertama pakai MaCat", stats.total, MacatPalette.Cream50, MacatPalette.Cream300)
        }
        item {
            Spacer(Modifier.height(4.dp))
            ChunkyButton(
                if (sharing) "Menyiapkan…" else "Bagikan Statistik", ::share,
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                leadingIcon = R.drawable.ic_share,
                enabled = !sharing,
            )
        }
    }
    if (showSettings) SettingsSheet(onDismiss = { showSettings = false })
}

@Composable
private fun StatCard(
    label: String,
    sub: String,
    value: Int,
    bg: Color,
    foot: Color,
    modifier: Modifier = Modifier,
    padded: Boolean = true,
    big: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    ChunkySurface(
        modifier.fillMaxWidth().then(if (padded) Modifier.padding(horizontal = 16.dp) else Modifier),
        color = bg, foot = foot, shape = RoundedCornerShape(24.dp), depth = 4.dp,
        contentAlignment = Alignment.TopStart,
    ) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_paw), null, tint = MacatPalette.Ink900, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(label, style = MacatType.labelMd, color = MacatPalette.Ink900, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    value.toString(),
                    style = MacatType.display.copy(fontSize = if (big) 64.sp else 44.sp, lineHeight = if (big) 68.sp else 48.sp),
                    color = MacatPalette.Ink900,
                )
                Text(sub, style = MacatType.caption, color = MacatPalette.Ink500, maxLines = 1)
            }
            if (trailing != null) Box(Modifier.padding(start = 8.dp)) { trailing() }
        }
    }
}

/** Renders the stats as a shareable 1080×1350 PNG (same share flow as a sticker). */
object StatsImage {
    fun render(context: Context, s: CatStats, now: LocalDate): File {
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val title = ResourcesCompat.getFont(context, R.font.fredoka) ?: Typeface.DEFAULT_BOLD
        val body = ResourcesCompat.getFont(context, R.font.nunito) ?: Typeface.DEFAULT
        val ink = MacatPalette.Ink900.toArgb()
        cv.drawColor(MacatPalette.Honey400.toArgb())
        // Dot grid like the app background.
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MacatPalette.Honey300.toArgb() }
        var y = 24f
        while (y < h) { var x = 24f; while (x < w) { cv.drawCircle(x, y, 4f, dot); x += 48f }; y += 48f }

        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; typeface = Typeface.create(title, Typeface.BOLD) }
        text.textSize = 96f
        cv.drawText("Statistik Kucingku", 80f, 200f, text)
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MacatPalette.Ink700.toArgb(); typeface = body; textSize = 42f }
        cv.drawText("${now.dayOfMonth} ${indonesianMonth(now.monthValue)} ${now.year}", 84f, 270f, small)

        fun card(top: Float, height: Float, left: Float, right: Float, label: String, value: Int, fill: Int, valueSize: Float) {
            val r = RectF(left, top, right, top + height)
            cv.drawRoundRect(RectF(r.left, r.top + 14f, r.right, r.bottom + 14f), 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MacatPalette.Honey600.toArgb() })
            cv.drawRoundRect(r, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MacatPalette.Ink500.toArgb(); typeface = Typeface.create(body, Typeface.BOLD); textSize = 44f }
            cv.drawText(label, r.left + 48f, r.top + 90f, lp)
            if (valueSize > 0f) {
                val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; typeface = Typeface.create(title, Typeface.BOLD); textSize = valueSize }
                cv.drawText(value.toString(), r.left + 44f, r.bottom - 52f, vp)
            }
        }
        val white = MacatPalette.White.toArgb()
        card(340f, 330f, 80f, 1000f, "Kucing hari ini", s.today, white, 190f)
        card(720f, 280f, 80f, 520f, "Bulan ini", s.month, white, 140f)
        card(720f, 280f, 560f, 1000f, "Tahun ini", s.year, white, 140f)
        card(1050f, 180f, 80f, 1000f, "Total semua", s.total, MacatPalette.Cream50.toArgb(), 0f)
        // Total value right-aligned inside its slim card.
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; typeface = Typeface.create(title, Typeface.BOLD); textSize = 96f; textAlign = Paint.Align.RIGHT }
        cv.drawText(s.total.toString(), 952f, 1175f, tp)
        val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MacatPalette.Ink700.toArgb(); typeface = Typeface.create(body, Typeface.BOLD); textSize = 36f; textAlign = Paint.Align.CENTER }
        cv.drawText("dibuat dengan MaCat", w / 2f, 1310f, foot)

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "macat_stats.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return file
    }
}
