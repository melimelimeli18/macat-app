package com.macat.app.data.storage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/** Files owned by the app (stickers) plus helpers for the shared "MaCat" gallery album. */
class MediaStorage(private val context: Context) {

    val stickerDir: File get() = File(context.filesDir, "stickers").apply { mkdirs() }
    val shareDir: File get() = File(context.cacheDir, "share").apply { mkdirs() }

    fun newStickerFile(prefix: String, ext: String = "png"): File =
        File(stickerDir, "${prefix}_${System.currentTimeMillis()}_${(0..9999).random()}.$ext")

    fun writePng(bitmap: Bitmap, file: File): File {
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    fun writeWebp(bitmap: Bitmap, file: File, quality: Int = 90): File {
        val format = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
        FileOutputStream(file).use { bitmap.compress(format, quality, it) }
        return file
    }

    /** ContentValues for a new image in Pictures/MaCat. */
    fun newGalleryEntry(displayName: String, mime: String = "image/jpeg"): ContentValues =
        ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MaCat")
            }
        }

    /** Saves a bitmap (collage or demo photo) to the "MaCat" album. No EXIF is written. */
    fun saveToGallery(bitmap: Bitmap, displayName: String, png: Boolean = true): Uri? {
        val mime = if (png) "image/png" else "image/jpeg"
        val values = newGalleryEntry(displayName, mime)
        if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.IS_PENDING, 1)
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use {
            bitmap.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, if (png) 100 else 92, it)
        }
        if (Build.VERSION.SDK_INT >= 29) {
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }

    /** Decodes an image downsampled so its longest side is <= [maxSide], applying EXIF rotation. */
    fun decode(uri: Uri, maxSide: Int = 1600): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // With inJustDecodeBounds decodeStream always returns null; only the stream itself can be missing.
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: run {
            if (bounds.outWidth <= 0) return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        var bmp = raw
        if (degrees != 0f) {
            bmp = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(degrees) }, true)
        }
        val scale = maxSide.toFloat() / max(bmp.width, bmp.height)
        if (scale < 1f) {
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        }
        return bmp
    }

    /** Reads GPS from EXIF (imported photos). Photo Picker may strip it, then null. */
    fun readExifLocation(uri: Uri): Pair<Double, Double>? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).latLong?.let { it[0] to it[1] }
        }
    }.getOrNull()

    fun deleteFile(path: String?) {
        if (path != null) runCatching { File(path).delete() }
    }
}
