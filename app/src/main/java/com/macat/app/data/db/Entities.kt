package com.macat.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** DEMO is no longer created but stays so rows saved by older builds still load. */
enum class PhotoSource { CAMERA, IMPORT, DEMO }
enum class LocationSource { GPS, EXIF, MANUAL, NONE }

/** An original photo (lives in the phone gallery, album "MaCat"). */
@Entity(tableName = "photos", indices = [Index("spotId")])
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaStoreUri: String,
    val takenAt: Long,
    val width: Int,
    val height: Int,
    val source: PhotoSource,
    val lat: Double? = null,
    val lng: Double? = null,
    val accuracyM: Float? = null,
    val locationSource: LocationSource = LocationSource.NONE,
    val spotId: Long? = null,
)

/** Photos taken within ~50 m of each other are grouped into one spot on the cat map. */
@Entity(tableName = "spots")
data class SpotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val centerLat: Double,
    val centerLng: Double,
    val name: String? = null,
    val photoCount: Int = 0,
    val catCount: Int = 0,
    val firstSeenAt: Long,
    val lastSeenAt: Long,
    val coverStickerId: Long? = null,
)

/**
 * One cat cut out of a photo.
 * [filePath] = transparent PNG sticker with white outline (shared as a sticker);
 * [thumbPath] = round "badge" crop used throughout the UI and in collages (as in the Figma screens).
 */
@Entity(tableName = "stickers", indices = [Index("photoId"), Index("monthKey")])
data class StickerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val photoId: Long,
    val filePath: String,
    val thumbPath: String,
    val bboxX: Int,
    val bboxY: Int,
    val bboxW: Int,
    val bboxH: Int,
    val confidence: Float,
    val createdAt: Long,
    val monthKey: String,
    val isFavorite: Boolean = false,
    val catName: String? = null,
    val rotation: Float = 0f,
)

@Entity(tableName = "collages")
data class CollageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: String,
    val monthKey: String,
    val title: String,
    /** Comma separated sticker ids, "-" for an empty slot. */
    val slots: String,
    val exportedPath: String? = null,
    val createdAt: Long,
) {
    val stickerIds: List<Long> get() = slots.split(",").mapNotNull { it.toLongOrNull() }
}

/** A sticker joined with its source photo. */
data class StickerWithPhoto(
    val id: Long,
    val photoId: Long,
    val filePath: String,
    val thumbPath: String,
    val confidence: Float,
    val createdAt: Long,
    val monthKey: String,
    val isFavorite: Boolean,
    val catName: String?,
    val rotation: Float,
    val mediaStoreUri: String,
    val takenAt: Long,
    val source: PhotoSource,
    val spotId: Long?,
    val lat: Double?,
    val lng: Double?,
)

/** Name shown everywhere for a cat: the user's name for it, or "Kucing #<id>" until it has one. */
val StickerWithPhoto.displayName: String get() = catName?.takeIf { it.isNotBlank() } ?: "Kucing #$id"
