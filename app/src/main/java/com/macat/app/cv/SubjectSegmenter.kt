package com.macat.app.cv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** ML Kit Subject Segmentation (Play Services): one transparent bitmap per foreground subject. */
class SubjectSegmenter(private val context: Context) {
    private val segmenter = SubjectSegmentation.getClient(
        SubjectSegmenterOptions.Builder()
            .enableMultipleSubjects(
                SubjectSegmenterOptions.SubjectResultOptions.Builder().enableSubjectBitmap().build()
            )
            .build()
    )

    @Volatile private var moduleReady = false

    /** A cut-out subject; [bitmap] is ARGB with transparent background, positioned at [bounds] in the source. */
    data class Subject(val bitmap: Bitmap, val bounds: Rect)

    /**
     * Makes sure the Play Services segmentation module is on the device. Without it the pipeline
     * falls back to a round crop that still contains the photo background.
     */
    suspend fun ensureModule(timeoutMs: Long = 60_000): Boolean {
        if (moduleReady) return true
        val client = ModuleInstall.getClient(context)
        val available = runCatching { client.areModulesAvailable(segmenter).await().areModulesAvailable() }.getOrDefault(false)
        if (available) { moduleReady = true; return true }
        val installed = withTimeoutOrNull(timeoutMs) {
            runCatching {
                client.installModules(ModuleInstallRequest.newBuilder().addApi(segmenter).build()).await()
                client.areModulesAvailable(segmenter).await().areModulesAvailable()
            }.getOrDefault(false)
        } ?: false
        moduleReady = installed
        return installed
    }

    /** Returns subjects, or null when the module is unavailable (no Play Services / still downloading). */
    suspend fun segment(source: Bitmap): List<Subject>? {
        ensureModule()
        // One retry: the first call right after the module download can still fail.
        repeat(2) { attempt ->
            val result = runCatching {
                segmenter.process(InputImage.fromBitmap(source, 0)).await().subjects.mapNotNull { s ->
                    val bmp = s.bitmap ?: return@mapNotNull null
                    Subject(bmp, Rect(s.startX, s.startY, s.startX + s.width, s.startY + s.height))
                }
            }
            result.getOrNull()?.let { return it }
            android.util.Log.w("MaCat", "segmentation attempt ${attempt + 1} failed", result.exceptionOrNull())
            moduleReady = false
            ensureModule()
        }
        return null
    }

    fun close() = segmenter.close()
}
