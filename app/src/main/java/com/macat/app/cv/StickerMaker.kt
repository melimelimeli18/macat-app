package com.macat.app.cv

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Turns masks/crops into the classic sticker look: thick white outline + soft shadow. */
object StickerMaker {

    /** Cut-out sticker from a transparent subject bitmap. */
    fun cutout(subject: Bitmap, outline: Boolean, maxSide: Int = 720): Bitmap {
        val scale = min(1f, maxSide.toFloat() / max(subject.width, subject.height))
        val src = if (scale < 1f) Bitmap.createScaledBitmap(subject, (subject.width * scale).roundToInt(), (subject.height * scale).roundToInt(), true) else subject
        val stroke = if (outline) max(6, (max(src.width, src.height) * 0.035f).roundToInt()) else 0
        val shadow = max(6, stroke)
        val pad = stroke + shadow * 2
        val out = Bitmap.createBitmap(src.width + pad * 2, src.height + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Soft drop shadow under everything.
        val alphaMask = src.extractAlpha()
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 122, 74, 16)
            maskFilter = BlurMaskFilter(shadow.toFloat(), BlurMaskFilter.Blur.NORMAL)
        }
        if (outline) {
            // Outline = mask stamped in a ring of offsets (cheap dilation), tinted white.
            val white = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
            }
            val ring = Bitmap.createBitmap(out.width, out.height, Bitmap.Config.ARGB_8888)
            val rc = Canvas(ring)
            val steps = 24
            for (r in listOf(stroke * 0.5f, stroke.toFloat())) {
                for (i in 0 until steps) {
                    val a = (i * 2 * Math.PI / steps)
                    rc.drawBitmap(src, pad + (cos(a) * r).toFloat(), pad + (sin(a) * r).toFloat(), white)
                }
            }
            canvas.drawBitmap(ring.extractAlpha(), 0f, shadow * 0.6f, shadowPaint)
            canvas.drawBitmap(ring, 0f, 0f, null)
            ring.recycle()
        } else {
            canvas.drawBitmap(alphaMask, pad.toFloat(), pad + shadow * 0.6f, shadowPaint)
        }
        canvas.drawBitmap(src, pad.toFloat(), pad.toFloat(), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** Square crop around [bounds] (expanded 30%) from the original photo, used for round badges. */
    fun badgeCrop(source: Bitmap, bounds: Rect, size: Int = 512): Bitmap {
        val cx = bounds.exactCenterX(); val cy = bounds.exactCenterY()
        var side = max(bounds.width(), bounds.height()) * 1.3f
        side = min(side, min(source.width, source.height).toFloat())
        var left = cx - side / 2; var top = cy - side / 2
        left = left.coerceIn(0f, source.width - side); top = top.coerceIn(0f, source.height - side)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(
            source,
            Rect(left.toInt(), top.toInt(), (left + side).toInt(), (top + side).toInt()),
            Rect(0, 0, size, size),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        return out
    }

    /** Fallback sticker when segmentation is unavailable: round crop with a white ring. */
    fun roundSticker(badge: Bitmap, outline: Boolean): Bitmap {
        val size = badge.width
        val ring = if (outline) (size * 0.045f) else 0f
        val shadow = size * 0.03f
        val total = (size + ring * 2 + shadow * 3).roundToInt()
        val out = Bitmap.createBitmap(total, total, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val cx = total / 2f; val cy = total / 2f - shadow
        val r = size / 2f
        c.drawCircle(cx, cy + shadow, r + ring, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 122, 74, 16); maskFilter = BlurMaskFilter(shadow, BlurMaskFilter.Blur.NORMAL)
        })
        c.drawCircle(cx, cy, r + ring, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val layer = c.saveLayer(RectF(0f, 0f, total.toFloat(), total.toFloat()), null)
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG))
        c.drawBitmap(badge, cx - r, cy - r, Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        })
        c.restoreToCount(layer)
        return out
    }

    /** Stable small tilt (-4°..+4°) per sticker so tiles look hand-placed (DESIGN_SYSTEM §10.4). */
    fun rotationFor(seed: Long): Float = (((seed * 2654435761L) ushr 8) % 9 - 4).toFloat()
}
