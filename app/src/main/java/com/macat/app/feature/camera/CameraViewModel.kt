package com.macat.app.feature.camera

import android.app.Application
import android.graphics.RectF
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.macat.app.container
import com.macat.app.cv.CatDetector
import com.macat.app.data.ProcessResult
import com.macat.app.data.ProcessStep
import com.macat.app.data.db.LocationSource
import com.macat.app.data.db.PhotoSource
import com.macat.app.data.db.StickerEntity
import com.macat.app.location.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CameraPhase {
    data object Searching : CameraPhase
    data class Processing(val photoUri: Uri, val step: ProcessStep) : CameraPhase
    data class Done(
        val photoUri: Uri,
        val stickers: List<StickerEntity>,
        /** Fish earned for this photo (null until the reward is stored). */
        val fish: com.macat.app.data.FishReward? = null,
    ) : CameraPhase
    data class NoCat(val photoId: Long, val photoUri: Uri) : CameraPhase
    data class Failed(val message: String) : CameraPhase
}

data class CameraUiState(
    val phase: CameraPhase = CameraPhase.Searching,
    val liveConfidence: Float = 0f,
    val liveBox: RectF? = null,
    val askLocation: Boolean = false,
)

class CameraViewModel(app: Application) : AndroidViewModel(app) {
    private val c = app.container
    private val _state = MutableStateFlow(CameraUiState())
    val state: StateFlow<CameraUiState> = _state.asStateFlow()

    val latestThumb: StateFlow<String?> = c.repo.observeStickers()
        .map { it.firstOrNull()?.thumbPath }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val latestStickerId: StateFlow<Long?> = c.repo.observeStickers()
        .map { it.firstOrNull()?.id }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val catDetected: Boolean get() = _state.value.liveConfidence >= CatDetector.CAT_THRESHOLD

    fun onLive(confidence: Float, box: RectF?) {
        if (_state.value.phase !is CameraPhase.Searching) return
        _state.update { it.copy(liveConfidence = confidence, liveBox = if (confidence >= CatDetector.CAT_THRESHOLD) box else null) }
    }

    /** Location for the next shot (null when disabled / not permitted). */
    suspend fun currentLocation(): GeoPoint? {
        val s = c.settings.current()
        if (!s.locationEnabled || !c.location.hasPermission()) return null
        return c.location.current(s.approximateLocation)
    }

    fun onCaptured(uri: Uri, location: GeoPoint?) {
        _state.update { it.copy(phase = CameraPhase.Processing(uri, ProcessStep.FINDING), liveBox = null) }
        viewModelScope.launch {
            val photoId = c.repo.registerPhoto(uri, PhotoSource.CAMERA, location, LocationSource.GPS)
            runPipeline(photoId, uri, force = false)
            val s = c.settings.current()
            if (!s.locationAsked) _state.update { it.copy(askLocation = true) }
        }
    }

    fun processManually() {
        val phase = _state.value.phase as? CameraPhase.NoCat ?: return
        _state.update { it.copy(phase = CameraPhase.Processing(phase.photoUri, ProcessStep.CUTTING)) }
        viewModelScope.launch { runPipeline(phase.photoId, phase.photoUri, force = true) }
    }

    /** "Gajadi Foto" on the no-cat sheet: drop the photo and go back to the viewfinder. */
    fun discardPhoto() {
        val phase = _state.value.phase as? CameraPhase.NoCat ?: return
        reset()
        viewModelScope.launch { c.repo.discardPhoto(phase.photoId) }
    }

    private suspend fun runPipeline(photoId: Long, uri: Uri, force: Boolean) {
        val result = c.repo.processPhoto(photoId, force) { step ->
            _state.update { s -> if (s.phase is CameraPhase.Processing) s.copy(phase = CameraPhase.Processing(uri, step)) else s }
        }
        _state.update {
            it.copy(
                phase = when (result) {
                    is ProcessResult.Stickers -> CameraPhase.Done(uri, result.stickers, c.patPat.rewardPhoto(fromCamera = true))
                    ProcessResult.NoCat -> CameraPhase.NoCat(photoId, uri)
                    is ProcessResult.Failed -> CameraPhase.Failed(result.message)
                }
            )
        }
    }

    fun onCaptureFailed(message: String) = _state.update { it.copy(phase = CameraPhase.Failed(message)) }

    fun reset() = _state.update { it.copy(phase = CameraPhase.Searching, liveConfidence = 0f, liveBox = null) }

    fun answerLocation(enabled: Boolean) {
        _state.update { it.copy(askLocation = false) }
        viewModelScope.launch { if (enabled) c.settings.setLocationEnabled(true) else c.settings.setLocationAsked() }
    }

    fun dismissLocationAsk() = _state.update { it.copy(askLocation = false) }
}
