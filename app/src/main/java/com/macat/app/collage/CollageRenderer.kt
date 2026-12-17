package com.macat.app.collage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.toColorInt
import com.macat.app.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Renders a collage off-screen. The same renderer feeds the editor preview (small) and the
 * exported PNG (1080 px wide), so what the user sees is exactly what gets shared. No EXIF/location.
 */
class CollageRenderer(private val context: Context) {

    private val thumbCache = ConcurrentHashMap<String, Bitmap>()

    private val titleFace: Typeface by lazy { fontWeight(R.font.fredoka, 700) }
    private val footerFace: Typeface by lazy { fontWeight(R.font.nunito, 800) }

    /** Variable font instance at [weight] (wght axis), via a cached copy of the font file. */
    private fun fontWeight(res: Int, weight: Int): Typeface = runCatching {
        val file = java.io.File(context.cacheDir, "font_$res.ttf")
        if (!file.exists()) context.resources.openRawResource(res).use { i -> file.outputStream().use { i.copyTo(it) } }
        Typeface.Builder(file).setFontVariationSettings("'wght' $weight").build()
    }.getOrNull() ?: ResourcesCompat.getFont(context, res) ?: Typeface.DEFAULT_BOLD

    private fun thumb(path: String): Bitmap? = thumbCache[path] ?: BitmapFactory.decodeFile(path)?.also { thumbCache[path] = it }

    /**
     * @param stickerThumbs thumb file path per slot (null = empty slot).
     * @param widthPx output width; height follows the layout's aspect ratio.
     * @param drawEmptySlots editor preview shows dashed placeholders; exports skip them.
     */
    fun render(
        template: TemplateDef,
        format: CollageFormat,
        title: String,
        stickerThumbs: List<String?>,
        widthPx: Int,
        drawEmptySlots: Boolean = false,
    ): Bitmap {
        val layout = template.layout(format)
        val s = widthPx / layout.width
        val heightPx = (layout.height * s).toInt()
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(template.background.toColorInt())

        // Decor (vector, designed for the 360x640 story canvas; feed keeps the same scale, clipped).
        if (template.decor.isNotEmpty()) {
            val id = context.resources.getIdentifier(template.decor, "drawable", context.packageName)
            if (id != 0) ContextCompat.getDrawable(context, id)?.let { d ->
                // Feed squeezes the story decor vertically so corner ornaments stay in the corners.
                d.setBounds(0, 0, widthPx, heightPx); d.draw(c)
            }
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = titleFace; textSize = layout.titleSize * s; color = template.titleColor.toColorInt()
        }
        val titleWidth = (300 * s).toInt()
        val sl = StaticLayout.Builder.obtain(title, 0, title.length, titlePaint, titleWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, layout.titleLineHeight / layout.titleSize)
            .setIncludePad(false)
            .setMaxLines(3)
            .build()

        if (template.isGrid) {
            drawGridSlots(c, layout, s, stickerThumbs, drawEmptySlots)
            drawTitleBadge(c, sl, widthPx, layout.titleY * s, s)
        } else {
            c.save(); c.translate((widthPx - titleWidth) / 2f, layout.titleY * s); sl.draw(c); c.restore()
            drawStickerSlots(c, layout, s, stickerThumbs, drawEmptySlots)
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = footerFace; textSize = 14 * s; color = template.footerColor.toColorInt(); textAlign = Paint.Align.CENTER
        }
        if (template.footer.isNotEmpty()) c.drawText(template.footer, widthPx / 2f, (layout.footerY + 14) * s, footerPaint)
        return bmp
    }

    private fun drawStickerSlots(c: Canvas, layout: LayoutDef, s: Float, stickerThumbs: List<String?>, drawEmptySlots: Boolean) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 122, 74, 16); maskFilter = BlurMaskFilter(10 * s, BlurMaskFilter.Blur.NORMAL)
        }
        layout.slots.forEachIndexed { i, slot ->
            val path = stickerThumbs.getOrNull(i)
            val cx = slot.cx * s; val cy = slot.cy * s; val r = slot.size / 2 * s
            c.save(); c.rotate(slot.rotation, cx, cy)
            if (path != null) {
                val t = thumb(path)
                c.drawCircle(cx, cy + 6 * s, r, shadowPaint)
                c.drawCircle(cx, cy, r, ringPaint)
                val inner = r - 6 * s
                if (t != null) {
                    val layer = c.saveLayer(RectF(cx - inner, cy - inner, cx + inner, cy + inner), null)
                    c.drawCircle(cx, cy, inner, Paint(Paint.ANTI_ALIAS_FLAG))
                    c.drawBitmap(t, null, RectF(cx - inner, cy - inner, cx + inner, cy + inner), Paint(Paint.FILTER_BITMAP_FLAG).apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                    })
                    c.restoreToCount(layer)
                }
            } else if (drawEmptySlots) {
                c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(140, 255, 255, 255) })
                c.drawCircle(cx, cy, r - 2 * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 2.5f * s; color = "#F2DDC2".toColorInt()
                    pathEffect = DashPathEffect(floatArrayOf(8 * s, 6 * s), 0f)
                })
                drawPlus(c, cx, cy, s)
            }
            c.restore()
        }
    }

    /** Full-bleed photo cells (center-cropped to the cell's shape), separated by [LayoutDef.gap]. */
    private fun drawGridSlots(c: Canvas, layout: LayoutDef, s: Float, stickerThumbs: List<String?>, drawEmptySlots: Boolean) {
        val inset = layout.gap / 2
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        layout.slots.forEachIndexed { i, slot ->
            val hw = slot.size / 2; val hh = slot.h / 2
            val dst = RectF((slot.cx - hw + inset) * s, (slot.cy - hh + inset) * s, (slot.cx + hw - inset) * s, (slot.cy + hh - inset) * s)
            val t = stickerThumbs.getOrNull(i)?.let(::thumb)
            if (t != null) {
                c.drawBitmap(t, centerCropSrc(t, dst), dst, bitmapPaint)
            } else if (drawEmptySlots) {
                c.drawRect(dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 255, 255, 255) })
                val d = 2 * s
                c.drawRoundRect(RectF(dst.left + d, dst.top + d, dst.right - d, dst.bottom - d), 6 * s, 6 * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 2f * s; color = "#F2DDC2".toColorInt()
                    pathEffect = DashPathEffect(floatArrayOf(8 * s, 6 * s), 0f)
                })
                drawPlus(c, dst.centerX(), dst.centerY(), s)
            }
        }
    }

    private fun centerCropSrc(b: Bitmap, dst: RectF): Rect {
        val dstAspect = dst.width() / dst.height()
        val srcAspect = b.width.toFloat() / b.height
        return if (srcAspect > dstAspect) {
            val w = (b.height * dstAspect).toInt(); val x = (b.width - w) / 2
            Rect(x, 0, x + w, b.height)
        } else {
            val h = (b.width / dstAspect).toInt(); val y = (b.height - h) / 2
            Rect(0, y, b.width, y + h)
        }
    }

    /** Title as a tilted white sticker badge centred at [centerY] (grid templates). */
    private fun drawTitleBadge(c: Canvas, sl: StaticLayout, widthPx: Int, centerY: Float, s: Float) {
        var textW = 0f
        for (line in 0 until sl.lineCount) textW = maxOf(textW, sl.getLineWidth(line))
        val padX = 18 * s; val padY = 12 * s
        val w = textW + padX * 2; val h = sl.height + padY * 2
        val cx = widthPx / 2f
        val rect = RectF(cx - w / 2, centerY - h / 2, cx + w / 2, centerY + h / 2)
        val radius = 22 * s
        c.save(); c.rotate(-4f, cx, centerY)
        c.drawRoundRect(RectF(rect.left, rect.top + 5 * s, rect.right, rect.bottom + 5 * s), radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 35, 26, 31); maskFilter = BlurMaskFilter(8 * s, BlurMaskFilter.Blur.NORMAL) })
        c.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        c.drawRoundRect(RectF(rect.left + 4 * s, rect.top + 4 * s, rect.right - 4 * s, rect.bottom - 4 * s), radius - 4 * s, radius - 4 * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f * s; color = "#F2DDC2".toColorInt()
                pathEffect = DashPathEffect(floatArrayOf(6 * s, 5 * s), 0f) })
        // StaticLayout is laid out in a fixed width with centred lines: shift so its centre matches the badge.
        c.translate(cx - sl.width / 2f, centerY - sl.height / 2f)
        sl.draw(c)
        c.restore()
    }

    private fun drawPlus(c: Canvas, cx: Float, cy: Float, s: Float) {
        val plus = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#C7BAB2".toColorInt(); strokeWidth = 3 * s; strokeCap = Paint.Cap.ROUND }
        c.drawLine(cx - 10 * s, cy, cx + 10 * s, cy, plus); c.drawLine(cx, cy - 10 * s, cx, cy + 10 * s, plus)
    }

    fun clearCache() = thumbCache.clear()
}
