package com.macat.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val STICKER_WITH_PHOTO = """
    SELECT s.id, s.photoId, s.filePath, s.thumbPath, s.confidence, s.createdAt, s.monthKey,
           s.isFavorite, s.catName, s.rotation,
           p.mediaStoreUri, p.takenAt, p.source, p.spotId, p.lat, p.lng
    FROM stickers s JOIN photos p ON p.id = s.photoId
"""

@Dao
interface StickerDao {
    @Insert suspend fun insert(sticker: StickerEntity): Long
    @Update suspend fun update(sticker: StickerEntity)
    @Query("SELECT * FROM stickers WHERE id = :id") suspend fun get(id: Long): StickerEntity?
    @Query("DELETE FROM stickers WHERE id = :id") suspend fun delete(id: Long)

    @Query("$STICKER_WITH_PHOTO ORDER BY p.takenAt DESC, s.id DESC")
    fun observeAll(): Flow<List<StickerWithPhoto>>

    @Query("$STICKER_WITH_PHOTO WHERE s.id = :id")
    fun observe(id: Long): Flow<StickerWithPhoto?>

    @Query("$STICKER_WITH_PHOTO WHERE p.spotId = :spotId ORDER BY p.takenAt DESC")
    fun observeBySpot(spotId: Long): Flow<List<StickerWithPhoto>>

    @Query("SELECT COUNT(*) FROM stickers WHERE photoId = :photoId") suspend fun countForPhoto(photoId: Long): Int
    @Query("UPDATE stickers SET isFavorite = :fav WHERE id = :id") suspend fun setFavorite(id: Long, fav: Boolean)
    @Query("UPDATE stickers SET catName = :name WHERE id = :id") suspend fun setName(id: Long, name: String?)
    @Query("SELECT DISTINCT catName FROM stickers WHERE catName IS NOT NULL AND catName != '' ORDER BY catName")
    fun observeNames(): Flow<List<String>>
}

@Dao
interface PhotoDao {
    @Insert suspend fun insert(photo: PhotoEntity): Long
    @Update suspend fun update(photo: PhotoEntity)
    @Query("SELECT * FROM photos WHERE id = :id") suspend fun get(id: Long): PhotoEntity?
    @Query("DELETE FROM photos WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM photos WHERE spotId = :spotId ORDER BY takenAt DESC") fun observeBySpot(spotId: Long): Flow<List<PhotoEntity>>
    @Query("SELECT * FROM photos ORDER BY takenAt DESC LIMIT 1") fun observeLatest(): Flow<PhotoEntity?>
    @Query("UPDATE photos SET lat = NULL, lng = NULL, accuracyM = NULL, locationSource = 'NONE', spotId = NULL")
    suspend fun clearAllLocations()
}

@Dao
interface SpotDao {
    @Insert suspend fun insert(spot: SpotEntity): Long
    @Update suspend fun update(spot: SpotEntity)
    @Query("SELECT * FROM spots WHERE id = :id") suspend fun get(id: Long): SpotEntity?
    @Query("SELECT * FROM spots WHERE id = :id") fun observe(id: Long): Flow<SpotEntity?>
    @Query("SELECT * FROM spots") fun observeAll(): Flow<List<SpotEntity>>
    @Query(
        "SELECT * FROM spots WHERE centerLat BETWEEN :minLat AND :maxLat AND centerLng BETWEEN :minLng AND :maxLng"
    )
    suspend fun inBox(minLat: Double, maxLat: Double, minLng: Double, maxLng: Double): List<SpotEntity>
    @Query("DELETE FROM spots WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM spots") suspend fun deleteAll()
}

@Dao
interface CollageDao {
    @Insert suspend fun insert(collage: CollageEntity): Long
    @Update suspend fun update(collage: CollageEntity)
    @Query("SELECT * FROM collages WHERE id = :id") suspend fun get(id: Long): CollageEntity?
    @Query("SELECT * FROM collages ORDER BY createdAt DESC") fun observeAll(): Flow<List<CollageEntity>>
    @Query("SELECT * FROM collages") suspend fun all(): List<CollageEntity>
    @Query("DELETE FROM collages WHERE id = :id") suspend fun delete(id: Long)
}

@Database(
    entities = [PhotoEntity::class, SpotEntity::class, StickerEntity::class, CollageEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class MacatDatabase : RoomDatabase() {
    abstract fun stickers(): StickerDao
    abstract fun photos(): PhotoDao
    abstract fun spots(): SpotDao
    abstract fun collages(): CollageDao

    companion object {
        fun create(context: Context): MacatDatabase =
            Room.databaseBuilder(context, MacatDatabase::class.java, "macat.db").build()
    }
}
