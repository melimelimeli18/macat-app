package com.macat.app.data

import android.content.Context
import android.net.Uri
import com.macat.app.data.db.PhotoSource
import com.macat.app.location.GeoPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * Loads the 12 sample cat photos from the design file (Unsplash) through the *real* sticker
 * pipeline, spread over a few spots and months, so every screen can be tried without cats nearby.
 */
class DemoSeeder(
    private val context: Context,
    private val repo: CatRepository,
    private val settings: SettingsStore,
) {
    /** Human-readable progress while seeding, null when idle. Survives the settings sheet closing. */
    val progress = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    private data class Seed(val file: String, val name: String?, val spot: Int, val daysAgo: Long, val favorite: Boolean = false)

    private val seeds = listOf(
        Seed("cat_5.jpg", "Oyen", 0, 3, favorite = true),
        Seed("cat_1.jpg", "Belang", 0, 5),
        Seed("cat_2.jpg", "Tuxie", 0, 9),
        Seed("cat_3.jpg", "Mochi", 0, 12),
        Seed("cat_4.jpg", null, 1, 1, favorite = true),
        Seed("cat_6.jpg", null, 1, 6),
        Seed("cat_7.jpg", null, 2, 2),
        Seed("cat_8.jpg", null, 2, 8, favorite = true),
        Seed("cat_9.jpg", null, 3, 15),
        Seed("cat_10.jpg", null, 3, 35),
        Seed("cat_11.jpg", null, 4, 40),
        Seed("cat_12.jpg", null, 4, 45),
    )

    /** Offsets in degrees from the map centre for each demo spot. */
    private val spotOffsets = listOf(0.0 to 0.0, 0.004 to -0.003, -0.003 to 0.004, 0.006 to 0.005, -0.005 to -0.006)

    suspend fun seed(center: GeoPoint?) = try {
        progress.value = "Menyiapkan…"
        seedInternal(center) { i, n -> progress.value = if (i < n) "Memproses kucing ${i + 1} dari $n…" else "Selesai!" }
    } finally {
        progress.value = null
    }

    private suspend fun seedInternal(center: GeoPoint?, onProgress: (Int, Int) -> Unit) = withContext(Dispatchers.IO) {
        val c = center ?: GeoPoint(-6.2088, 106.8456) // Jakarta, when no location permission
        val tmp = File(context.cacheDir, "demo").apply { mkdirs() }
        seeds.forEachIndexed { i, s ->
            onProgress(i, seeds.size)
            val file = File(tmp, s.file)
            context.assets.open("demo/${s.file}").use { input -> file.outputStream().use { input.copyTo(it) } }
            val (dLat, dLng) = spotOffsets[s.spot]
            val jitter = (i % 3) * 0.00007
            val takenAt = LocalDate.now().minusDays(s.daysAgo).atTime(10 + i % 8, 15 + i)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val photoId = repo.importImage(
                Uri.fromFile(file),
                takenAt = takenAt,
                demoLocation = GeoPoint(c.lat + dLat + jitter, c.lng + dLng - jitter),
                photoSource = PhotoSource.DEMO,
            )
            val result = repo.processPhoto(photoId, force = true)
            if (result !is ProcessResult.Stickers) android.util.Log.w("MaCat", "Demo ${s.file}: $result")
            if (result is ProcessResult.Stickers) {
                result.stickers.firstOrNull()?.let { st ->
                    s.name?.let { repo.setName(st.id, it) }
                    if (s.favorite) repo.setFavorite(st.id, true)
                }
            }
            file.delete()
        }
        onProgress(seeds.size, seeds.size)
        settings.setDemoLoaded()
    }
}
