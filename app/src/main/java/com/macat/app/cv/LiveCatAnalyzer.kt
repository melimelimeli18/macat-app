package com.macat.app.cv

import android.graphics.RectF
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions

/**
 * Real-time "is there a cat?" for the camera preview. Runs at most every [intervalMs] to stay light.
 * Reports a box normalised to the upright frame (0..1) so the UI can map it onto the preview.
 */
class LiveCatAnalyzer(
    private val intervalMs: Long = 450,
    private val onResult: (LiveCat) -> Unit,
) : ImageAnalysis.Analyzer {

    data class LiveCat(val confidence: Float, val box: RectF?, val frameWidth: Int, val frameHeight: Int)

    // If ML Kit can't start (missing module, stripped build) the camera keeps working without live detection.
    private val labeler = runCatching {
        ImageLabeling.getClient(ImageLabelerOptions.Builder().setConfidenceThreshold(0.3f).build())
    }.onFailure { android.util.Log.w("MaCat", "live labeler unavailable", it) }.getOrNull()
    private val detector = runCatching {
        ObjectDetection.getClient(ObjectDetectorOptions.Builder().setDetectorMode(ObjectDetectorOptions.STREAM_MODE).build())
    }.onFailure { android.util.Log.w("MaCat", "live detector unavailable", it) }.getOrNull()
    private var last = 0L
    @Volatile private var busy = false

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(proxy: ImageProxy) {
        val now = System.currentTimeMillis()
        val media = proxy.image
        val labeler = labeler; val detector = detector
        if (labeler == null || detector == null || busy || media == null || now - last < intervalMs) { proxy.close(); return }
        busy = true; last = now
        val rotation = proxy.imageInfo.rotationDegrees
        val image = runCatching { InputImage.fromMediaImage(media, rotation) }.getOrNull()
            ?: run { busy = false; proxy.close(); return }
        val (w, h) = if (rotation % 180 == 0) proxy.width to proxy.height else proxy.height to proxy.width
        labeler.process(image).continueWithTask { labelsTask ->
            val conf = (if (labelsTask.isSuccessful) labelsTask.result else null)
                ?.filter { it.text.equals("Cat", true) || it.text.equals("Kitten", true) }
                ?.maxOfOrNull { it.confidence } ?: 0f
            detector.process(image).continueWith { objTask ->
                val box = (if (objTask.isSuccessful) objTask.result else null)?.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }?.boundingBox
                LiveCat(
                    confidence = conf,
                    box = box?.let { RectF(it.left / w.toFloat(), it.top / h.toFloat(), it.right / w.toFloat(), it.bottom / h.toFloat()) },
                    frameWidth = w, frameHeight = h,
                )
            }
        }.addOnSuccessListener { onResult(it) }
            .addOnCompleteListener { busy = false; proxy.close() }
    }

    fun close() {
        labeler?.close(); detector?.close()
    }
}
