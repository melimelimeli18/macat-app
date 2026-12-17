package com.macat.app.cv

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import kotlinx.coroutines.tasks.await

/**
 * On-device cat detection.
 *
 * MVP implementation: ML Kit Image Labeling (base model, bundled, includes the label "Cat") tells
 * *whether* there is a cat; ML Kit Object Detection gives the box. The interface is kept small so a
 * fine-tuned YOLO11n INT8 LiteRT model (PLAN.md §3.2) can replace it without touching callers.
 */
class CatDetector {
    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(0.3f).build()
    )
    private val objects = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .build()
    )

    data class Detection(val confidence: Float, val boxes: List<Rect>)

    /** Confidence (0..1) that the image contains a cat. */
    suspend fun catConfidence(bitmap: Bitmap): Float = catConfidence(InputImage.fromBitmap(bitmap, 0))

    suspend fun catConfidence(image: InputImage): Float = runCatching {
        labeler.process(image).await()
            .filter { it.text.equals("Cat", ignoreCase = true) || it.text.equals("Kitten", ignoreCase = true) }
            .maxOfOrNull { it.confidence } ?: 0f
    }.getOrDefault(0f)

    suspend fun detect(bitmap: Bitmap): Detection {
        val image = InputImage.fromBitmap(bitmap, 0)
        val conf = catConfidence(image)
        val boxes = runCatching { objects.process(image).await().map { it.boundingBox } }.getOrDefault(emptyList())
        return Detection(conf, boxes.sortedByDescending { it.width() * it.height() })
    }

    fun close() {
        labeler.close(); objects.close()
    }

    companion object {
        const val CAT_THRESHOLD = 0.5f
    }
}
