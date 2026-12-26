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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

/** What is still missing before a photo can be placed on the cat map. */
enum class LocationAsk {
    /** The app has no location permission yet. */
    PERMISSION,
    /** Android no longer shows the permission dialog; only the app settings page can grant it. */
    APP_SETTINGS,
    /** Permission is fine, but the phone's location switch is off. */
    DEVICE_OFF,
}

data class CameraUiState(
    val phase: CameraPhase = CameraPhase.Searching,
    val liveConfidence: Float = 0f,
    val liveBox: RectF? = null,
    val askLocation: LocationAsk? = null,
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

    private val locationMutex = Mutex()

    /** Called whenever the camera is shown: pops up the location sheet if photos can't be put on the map. */
    fun checkLocation() {
        viewModelScope.launch { locationMutex.withLock { refreshLocationAsk() } }
    }

    private suspend fun refreshLocationAsk() {
        val s = c.settings.current()
        val granted = c.location.hasPermission()
        // Permission granted but the toggle is off = the user switched off "Catat lokasi foto" on purpose.
        val optedOut = granted && s.locationAsked && !s.locationEnabled
        val ask = when {
            c.locationAskSnoozed || optedOut -> null
            !granted -> _state.value.askLocation?.takeIf { it == LocationAsk.APP_SETTINGS } ?: LocationAsk.PERMISSION
            !s.locationEnabled -> LocationAsk.PERMISSION
            !c.location.isDeviceLocationOn() -> LocationAsk.DEVICE_OFF
            else -> null
        }
        // Never cover a photo that is being processed; closing the sheet is always fine.
        _state.update { if (ask == null || it.phase is CameraPhase.Searching) it.copy(askLocation = ask) else it }
    }

    /** Permission granted from the popup: start tagging photos, then check the phone's location switch. */
    fun onLocationGranted() {
        viewModelScope.launch {
            locationMutex.withLock {
                c.settings.setLocationEnabled(true)
                refreshLocationAsk()
            }
        }
    }

    fun onLocationBlocked() = _state.update { it.copy(askLocation = LocationAsk.APP_SETTINGS) }

    /** "Nanti saja", or the system dialog was declined: the camera keeps working without location. */
    fun snoozeLocation() {
        c.locationAskSnoozed = true
        _state.update { it.copy(askLocation = null) }
    }
}
