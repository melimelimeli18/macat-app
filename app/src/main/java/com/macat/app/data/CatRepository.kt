package com.macat.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import androidx.core.content.FileProvider
import com.macat.app.cv.CatDetector
import com.macat.app.cv.StickerMaker
import com.macat.app.cv.SubjectSegmenter
import com.macat.app.data.db.CollageEntity
import com.macat.app.data.db.LocationSource
import com.macat.app.data.db.MacatDatabase
import com.macat.app.data.db.PhotoEntity
import com.macat.app.data.db.PhotoSource
import com.macat.app.data.db.SpotEntity
import com.macat.app.data.db.StickerEntity
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.data.storage.MediaStorage
import com.macat.app.location.GeoPoint
import com.macat.app.location.LocationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

sealed interface ProcessResult {
    data class Stickers(val stickers: List<StickerEntity>) : ProcessResult
    data object NoCat : ProcessResult
    data class Failed(val message: String) : ProcessResult
}

/** Steps reported while a photo is turned into stickers (shown in the camera "processing" card). */
enum class ProcessStep { FINDING, CUTTING, SHINING }

class CatRepository(
    private val context: Context,
    private val db: MacatDatabase,
    private val storage: MediaStorage,
    private val settings: SettingsStore,
) {
    private val detector by lazy { CatDetector() }
    private val segmenter by lazy { SubjectSegmenter(context) }
    /** One photo at a time keeps memory low on budget phones (PLAN.md §9). */
    private val pipelineLock = Mutex()

    /** Downloads the Play Services segmentation module early so the first sticker is already a clean cut-out. */
    suspend fun prepareSegmenter() = withContext(Dispatchers.IO) { segmenter.ensureModule(timeoutMs = 120_000) }

    // ---------- Observation ----------
    fun observeStickers(): Flow<List<StickerWithPhoto>> = db.stickers().observeAll()
    fun observeSticker(id: Long): Flow<StickerWithPhoto?> = db.stickers().observe(id)
    fun observeCatNames(): Flow<List<String>> = db.stickers().observeNames()
    fun observeSpots(): Flow<List<SpotEntity>> = db.spots().observeAll()
    fun observeSpot(id: Long): Flow<SpotEntity?> = db.spots().observe(id)
    fun observeSpotStickers(spotId: Long): Flow<List<StickerWithPhoto>> = db.stickers().observeBySpot(spotId)
    fun observeSpotPhotos(spotId: Long): Flow<List<PhotoEntity>> = db.photos().observeBySpot(spotId)
    fun observeLatestPhoto(): Flow<PhotoEntity?> = db.photos().observeLatest()

    // ---------- Photos ----------
    suspend fun registerPhoto(
        uri: Uri,
        source: PhotoSource,
        location: GeoPoint?,
        locationSource: LocationSource,
        takenAt: Long = System.currentTimeMillis(),
    ): Long = withContext(Dispatchers.IO) {
        val bmp = storage.decode(uri, maxSide = 64)
        val photo = PhotoEntity(
            mediaStoreUri = uri.toString(),
            takenAt = takenAt,
            width = bmp?.width ?: 0,
            height = bmp?.height ?: 0,
            source = source,
            lat = location?.lat,
            lng = location?.lng,
            accuracyM = location?.accuracyM,
            locationSource = if (location == null) LocationSource.NONE else locationSource,
        )
        val id = db.photos().insert(photo)
        if (location != null) assignSpot(id)
        id
    }

    /** Copies a picked image into app storage so it stays readable after the picker grant ends. */
    suspend fun importImage(source: Uri): Long =
        withContext(Dispatchers.IO) {
            val exif = storage.readExifLocation(source)
            val dir = File(context.filesDir, "originals").apply { mkdirs() }
            val file = File(dir, "import_${System.currentTimeMillis()}_${(0..9999).random()}.jpg")
            context.contentResolver.openInputStream(source)?.use { input -> file.outputStream().use { input.copyTo(it) } }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            registerPhoto(
                uri = uri,
                source = PhotoSource.IMPORT,
                location = exif?.let { GeoPoint(it.first, it.second) },
                locationSource = LocationSource.EXIF,
                takenAt = System.currentTimeMillis(),
            )
        }

    /** Detect → segment → sticker files → Room. [force] skips the "is there a cat?" gate (manual processing). */
    suspend fun processPhoto(photoId: Long, force: Boolean = false, onStep: (ProcessStep) -> Unit = {}): ProcessResult =
        pipelineLock.withLock {
            try { processLocked(photoId, force, onStep) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (t: Throwable) {
                // ML Kit / bitmap failures (incl. OOM on big photos) must not take the whole app down.
                android.util.Log.e("MaCat", "processPhoto failed", t)
                ProcessResult.Failed("MauMau gagal memproses foto ini. Coba foto lain, ya.")
            }
        }

    private suspend fun processLocked(photoId: Long, force: Boolean, onStep: (ProcessStep) -> Unit): ProcessResult =
            withContext(Dispatchers.Default) {
                val photo = db.photos().get(photoId) ?: return@withContext ProcessResult.Failed("Foto tidak ditemukan")
                val bitmap = runCatching { storage.decode(Uri.parse(photo.mediaStoreUri)) }
                    .onFailure { android.util.Log.w("MaCat", "decode failed", it) }.getOrNull()
                    ?: return@withContext ProcessResult.Failed("Foto tidak bisa dibuka")
                onStep(ProcessStep.FINDING)
                val detection = detector.detect(bitmap)
                if (detection.confidence < CatDetector.CAT_THRESHOLD && !force) return@withContext ProcessResult.NoCat

                onStep(ProcessStep.CUTTING)
                val outline = settings.current().stickerOutline
                val subjects = segmenter.segment(bitmap)
                data class Cut(val sticker: Bitmap, val bounds: Rect, val conf: Float)
                val cuts = mutableListOf<Cut>()
                if (subjects != null && subjects.isNotEmpty()) {
                    // Keep subjects that look like cats on their own (drops people/objects in the frame).
                    val scored = subjects.map { s -> s to detector.catConfidence(onWhite(s.bitmap)) }
                    var cats = scored.filter { it.second >= 0.4f }
                    if (cats.isEmpty()) cats = listOf(scored.maxBy { it.first.bounds.width() * it.first.bounds.height() })
                    cats.forEach { (s, c) ->
                        cuts += Cut(StickerMaker.cutout(s.bitmap, outline), s.bounds, max(c, detection.confidence))
                    }
                } else {
                    // Fallback (no Play Services segmentation): round sticker around the detected box.
                    val box = detection.boxes.firstOrNull() ?: Rect(0, 0, bitmap.width, bitmap.height)
                    val badge = StickerMaker.badgeCrop(bitmap, box)
                    cuts += Cut(StickerMaker.roundSticker(badge, outline), box, detection.confidence)
                }

                onStep(ProcessStep.SHINING)
                val monthKey = monthKey(photo.takenAt)
                val saved = cuts.map { cut ->
                    val stickerFile = storage.writePng(cut.sticker, storage.newStickerFile("sticker"))
                    val thumbFile = storage.writeWebp(StickerMaker.badgeCrop(bitmap, cut.bounds), storage.newStickerFile("thumb", "webp"))
                    val entity = StickerEntity(
                        photoId = photoId,
                        filePath = stickerFile.absolutePath,
                        thumbPath = thumbFile.absolutePath,
                        bboxX = cut.bounds.left, bboxY = cut.bounds.top,
                        bboxW = cut.bounds.width(), bboxH = cut.bounds.height(),
                        confidence = cut.conf,
                        createdAt = System.currentTimeMillis(),
                        monthKey = monthKey,
                    )
                    val id = db.stickers().insert(entity)
                    val withId = entity.copy(id = id, rotation = StickerMaker.rotationFor(id))
                    db.stickers().update(withId)
                    withId
                }
                photo.spotId?.let { refreshSpot(it) }
                ProcessResult.Stickers(saved)
            }

    private fun onWhite(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        Canvas(out).apply { drawColor(Color.WHITE); drawBitmap(src, 0f, 0f, null) }
        return out
    }

    // ---------- Stickers ----------
    suspend fun setFavorite(id: Long, fav: Boolean) = db.stickers().setFavorite(id, fav)
    suspend fun setName(id: Long, name: String?) = db.stickers().setName(id, name?.trim()?.ifBlank { null })

    suspend fun deleteSticker(id: Long) = withContext(Dispatchers.IO) {
        val s = db.stickers().get(id) ?: return@withContext
        db.stickers().delete(id)
        storage.deleteFile(s.filePath); storage.deleteFile(s.thumbPath)
        db.photos().get(s.photoId)?.spotId?.let { refreshSpot(it) }
    }

    /** "Gajadi Foto": forget a photo that produced no sticker (the file in the phone's Gallery stays). */
    suspend fun discardPhoto(photoId: Long) = withContext(Dispatchers.IO) {
        val spotId = db.photos().get(photoId)?.spotId
        db.photos().delete(photoId)
        spotId?.let { refreshSpot(it) }
    }

    suspend fun stickerById(id: Long): StickerEntity? = db.stickers().get(id)
    suspend fun allStickers(): List<StickerWithPhoto> = db.stickers().observeAll().first()

    // ---------- Spots ----------
    private suspend fun assignSpot(photoId: Long) {
        val photo = db.photos().get(photoId) ?: return
        val lat = photo.lat ?: return; val lng = photo.lng ?: return
        val d = 0.0006 // ~60 m bounding box, refined with Haversine below
        val near = db.spots().inBox(lat - d, lat + d, lng - d, lng + d)
            .map { it to LocationProvider.distanceM(lat, lng, it.centerLat, it.centerLng) }
            .filter { it.second <= SPOT_RADIUS_M }
            .minByOrNull { it.second }?.first
        val spotId = if (near != null) {
            val n = near.photoCount + 1
            db.spots().update(
                near.copy(
                    centerLat = (near.centerLat * near.photoCount + lat) / n,
                    centerLng = (near.centerLng * near.photoCount + lng) / n,
                    photoCount = n,
                    lastSeenAt = max(near.lastSeenAt, photo.takenAt),
                )
            )
            near.id
        } else {
            db.spots().insert(SpotEntity(centerLat = lat, centerLng = lng, photoCount = 1, firstSeenAt = photo.takenAt, lastSeenAt = photo.takenAt))
        }
        db.photos().update(photo.copy(spotId = spotId))
    }

    private suspend fun refreshSpot(spotId: Long) {
        val spot = db.spots().get(spotId) ?: return
        val stickers = db.stickers().observeBySpot(spotId).first()
        val photos = db.photos().observeBySpot(spotId).first()
        if (photos.isEmpty()) { db.spots().delete(spotId); return }
        db.spots().update(
            spot.copy(
                photoCount = photos.size,
                catCount = stickers.size,
                lastSeenAt = photos.maxOf { it.takenAt },
                coverStickerId = stickers.firstOrNull()?.id,
            )
        )
    }

    suspend fun renameSpot(spotId: Long, name: String) {
        val spot = db.spots().get(spotId) ?: return
        db.spots().update(spot.copy(name = name.trim().ifBlank { null }))
    }

    /** Long-press on the map: attach a photo without GPS to a manual location. */
    suspend fun setManualLocation(photoId: Long, point: GeoPoint) {
        val photo = db.photos().get(photoId) ?: return
        db.photos().update(photo.copy(lat = point.lat, lng = point.lng, locationSource = LocationSource.MANUAL))
        assignSpot(photoId)
        db.photos().get(photoId)?.spotId?.let { refreshSpot(it) }
    }

    suspend fun clearLocations() {
        db.photos().clearAllLocations()
        db.spots().deleteAll()
    }

    // ---------- Collages ----------
    suspend fun saveCollage(c: CollageEntity): Long = if (c.id == 0L) db.collages().insert(c) else c.also { db.collages().update(it) }.id
    suspend fun collage(id: Long): CollageEntity? = db.collages().get(id)
    fun observeCollages(): Flow<List<CollageEntity>> = db.collages().observeAll()

    /** Sticker ids already placed in a saved collage (a cat can only be in one collage), except [exceptCollageId]. */
    suspend fun stickersInCollages(exceptCollageId: Long? = null): Set<Long> =
        db.collages().all().filter { it.id != exceptCollageId }.flatMapTo(mutableSetOf()) { it.stickerIds }

    /** Removes a collage from the archive (and its exported PNG), freeing its cats for other collages. */
    suspend fun deleteCollage(id: Long) = withContext(Dispatchers.IO) {
        db.collages().get(id)?.exportedPath?.let { File(it).delete() }
        db.collages().delete(id)
    }

    companion object {
        const val SPOT_RADIUS_M = 50.0
        private val MONTH_KEY = DateTimeFormatter.ofPattern("yyyy-MM")
        fun monthKey(epochMs: Long): String = MONTH_KEY.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
    }
}
