package com.macat.app.feature.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.macat.app.R
import com.macat.app.container
import com.macat.app.cv.LiveCatAnalyzer
import com.macat.app.data.ProcessStep
import com.macat.app.feature.settings.SettingsSheet
import com.macat.app.ui.components.ButtonKind
import com.macat.app.ui.components.ChunkyButton
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.EarShape
import com.macat.app.ui.components.IconButtonKind
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.components.MacatBadge
import com.macat.app.ui.components.MacatToast
import com.macat.app.ui.components.Sparkle
import com.macat.app.ui.components.SpeechBubble
import com.macat.app.ui.components.StatusPill
import com.macat.app.ui.components.StickerCutout
import com.macat.app.ui.components.TextAction
import com.macat.app.ui.components.clickableNoRipple
import com.macat.app.ui.theme.MacatMotion
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Space reserved at the bottom for the floating nav (72 + margins). */
private val NavSpace = 96.dp

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun CameraScreen(
    onOpenSticker: (Long) -> Unit,
    onOpenCats: () -> Unit,
    onStickerLanded: (Int) -> Unit,
    onOpenPatPat: () -> Unit = {},
    vm: CameraViewModel = viewModel(),
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    val scope = rememberCoroutineScope()
    fun canExplainLocation() = context.findActivity()
        ?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_COARSE_LOCATION) } ?: false
    var couldExplain by rememberSaveable { mutableStateOf(false) }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        when {
            res.values.any { it } -> vm.onLocationGranted()
            // No rationale before or after: Android didn't show its dialog, so offer the settings page instead.
            !couldExplain && !canExplainLocation() -> vm.onLocationBlocked()
            else -> vm.snoozeLocation()
        }
    }
    val appSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (context.container.location.hasPermission()) vm.onLocationGranted()
    }
    val turnOnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) vm.checkLocation() else vm.snoozeLocation()
    }
    // Every time the camera is shown (tab opened, or back from another app/settings).
    if (hasPermission) LifecycleResumeEffect(vm) {
        vm.checkLocation()
        onPauseOrDispose { }
    }
    var showSettings by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(MacatPalette.Ink900)) {
        if (!hasPermission) {
            CameraPermissionInline(onAllow = { permLauncher.launch(Manifest.permission.CAMERA) })
        } else {
            CameraContent(vm, onOpenSticker, onOpenCats, onStickerLanded, onOpenPatPat, onSettings = { showSettings = true })
        }
        val state by vm.state.collectAsState()
        val hide = state.askLocation != null || state.phase is CameraPhase.NoCat
        LaunchedEffect(hide) { context.container.navHidden.value = hide }
        DisposableEffect(Unit) { onDispose { context.container.navHidden.value = false } }
        state.askLocation?.let { ask ->
            LocationAskSheet(
                ask,
                onAllow = {
                    when (ask) {
                        LocationAsk.PERMISSION -> {
                            couldExplain = canExplainLocation()
                            locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                        LocationAsk.APP_SETTINGS -> appSettingsLauncher.launch(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                        LocationAsk.DEVICE_OFF -> scope.launch {
                            val dialog = context.container.location.turnOnDialog()
                            if (dialog != null) turnOnLauncher.launch(IntentSenderRequest.Builder(dialog).build())
                            else context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }
                    }
                },
                onLater = vm::snoozeLocation,
            )
        }
    }
    if (showSettings) SettingsSheet(onDismiss = { showSettings = false })
}

@Composable
private fun CameraContent(
    vm: CameraViewModel,
    onOpenSticker: (Long) -> Unit,
    onOpenCats: () -> Unit,
    onStickerLanded: (Int) -> Unit,
    onOpenPatPat: () -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val state by vm.state.collectAsState()
    val latestThumb by vm.latestThumb.collectAsState()
    val latestStickerId by vm.latestStickerId.collectAsState()

    var flashOn by remember { mutableStateOf(false) }
    var front by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var minZoom by remember { mutableFloatStateOf(1f) }
    var flash by remember { mutableIntStateOf(0) }
    // Fish reward for the last catch; outlives the Done phase so it stays readable after the sticker flies off.
    var fishToast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.phase) {
        val done = state.phase as? CameraPhase.Done ?: return@LaunchedEffect
        val f = done.fish ?: return@LaunchedEffect
        val limit = com.macat.app.data.PatPatStore.DAILY_REWARDS
        fishToast = if (f.gained > 0) "Kucing tertangkap! +${f.gained} ikan (${f.rewardedToday}/$limit hari ini)"
        else "Kucing tertangkap! Jatah ikan hari ini sudah habis ($limit/$limit)"
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS)
            imageCaptureMode = ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
        }
    }
    val analyzer = remember { LiveCatAnalyzer { r -> vm.onLive(r.confidence, r.box) } }
    DisposableEffect(lifecycleOwner) {
        controller.setImageAnalysisAnalyzer(ContextCompat.getMainExecutor(context), analyzer)
        controller.bindToLifecycle(lifecycleOwner)
        onDispose { controller.clearImageAnalysisAnalyzer(); controller.unbind(); analyzer.close() }
    }
    LaunchedEffect(controller) {
        controller.zoomState.observe(lifecycleOwner) { z -> minZoom = z.minZoomRatio }
    }
    LaunchedEffect(front) {
        controller.cameraSelector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
    }
    // Flash = torch: the light stays on in the preview and in the photo, so the user can see it works.
    // The camera (re)binds asynchronously, so wait for cameraInfo before toggling, and re-apply after a flip.
    LaunchedEffect(flashOn, front) {
        controller.imageCaptureFlashMode = ImageCapture.FLASH_MODE_OFF
        delay(if (front) 0 else 150)
        var info = controller.cameraInfo
        var tries = 0
        while (info == null && tries++ < 30) { delay(100); info = controller.cameraInfo }
        if (info == null) return@LaunchedEffect
        if (flashOn && !info.hasFlashUnit()) {
            android.widget.Toast.makeText(context, "Kamera ini nggak punya flash", android.widget.Toast.LENGTH_SHORT).show()
            flashOn = false
            return@LaunchedEffect
        }
        runCatching { controller.enableTorch(flashOn) }
    }
    LaunchedEffect(zoom) { runCatching { controller.setZoomRatio(zoom) } }

    // Tap-to-focus (PreviewView handles the tap): the centre reticle shrinks to show focus is locked,
    // then eases back so the user knows they can tap again to refocus.
    var focusEvent by remember { mutableStateOf(CameraController.TAP_TO_FOCUS_NOT_STARTED to 0) }
    var focusLabel by remember { mutableStateOf<String?>(null) }
    var focusLocked by remember { mutableStateOf(false) }
    val reticleScale = remember { Animatable(1f) }
    DisposableEffect(controller, lifecycleOwner) {
        val observer = androidx.lifecycle.Observer<Int> { st -> focusEvent = st to focusEvent.second + 1 }
        controller.tapToFocusState.observe(lifecycleOwner, observer)
        onDispose { controller.tapToFocusState.removeObserver(observer) }
    }
    LaunchedEffect(focusEvent) {
        when (focusEvent.first) {
            CameraController.TAP_TO_FOCUS_STARTED -> {
                focusLocked = false
                focusLabel = "Memfokuskan…"
                reticleScale.animateTo(0.88f, tween(160, easing = FastOutSlowInEasing))
            }
            CameraController.TAP_TO_FOCUS_FOCUSED, CameraController.TAP_TO_FOCUS_NOT_FOCUSED -> {
                val ok = focusEvent.first == CameraController.TAP_TO_FOCUS_FOCUSED
                if (ok) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                focusLocked = ok
                focusLabel = if (ok) "Fokus! Ketuk lagi buat fokus ulang" else "Belum fokus. Ketuk lagi, ya"
                reticleScale.animateTo(if (ok) 0.62f else 0.9f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                delay(1800)
                focusLocked = false
                reticleScale.animateTo(1f, MacatMotion.bouncy())
                focusLabel = null
            }
            CameraController.TAP_TO_FOCUS_FAILED -> {
                focusLocked = false
                focusLabel = null
                reticleScale.animateTo(1f, MacatMotion.bouncy())
            }
        }
    }

    // Haptic tick when a cat appears (once per change, not continuously).
    val detected = state.phase is CameraPhase.Searching && state.liveBox != null
    LaunchedEffect(detected) { if (detected) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }

    fun capture() {
        if (state.phase !is CameraPhase.Searching) return
        view.performHapticFeedback(if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
        flash++
        scope.launch {
            val loc = vm.currentLocation()
            val name = "MaCat_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val values = context.container.storage.newGalleryEntry("$name.jpg")
            val options = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values,
            ).setMetadata(ImageCapture.Metadata().apply {
                isReversedHorizontal = front
                if (loc != null) location = Location("macat").apply { latitude = loc.lat; longitude = loc.lng }
            }).build()
            controller.takePicture(options, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    output.savedUri?.let { vm.onCaptured(it, loc) } ?: vm.onCaptureFailed("Foto gagal disimpan")
                }
                override fun onError(exception: ImageCaptureException) = vm.onCaptureFailed("Kamera lagi ngambek. Coba lagi, ya.")
            })
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenW = maxWidth; val screenH = maxHeight
        AndroidView(
            factory = { ctx -> PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER; this.controller = controller } },
            modifier = Modifier.fillMaxSize(),
        )
        // Frozen shot while processing / result
        val frozen: Uri? = when (val p = state.phase) {
            is CameraPhase.Processing -> p.photoUri
            is CameraPhase.Done -> p.photoUri
            is CameraPhase.NoCat -> p.photoUri
            else -> null
        }
        if (frozen != null) {
            AsyncImage(frozen, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(MacatPalette.Ink900.copy(alpha = if (state.phase is CameraPhase.NoCat) 0.55f else 0.35f)))
        }
        // Scrims
        Box(Modifier.fillMaxWidth().height(150.dp).background(Brush.verticalGradient(listOf(Color(0x8C231A1F), Color.Transparent))))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(320.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3231A1F)))))

        // Live overlays
        if (state.phase is CameraPhase.Searching) {
            val box = state.liveBox
            if (box == null) {
                ScanReticle(
                    Modifier.align(Alignment.TopCenter).padding(top = screenH * 0.286f).size(260.dp)
                        .graphicsLayer { scaleX = reticleScale.value; scaleY = reticleScale.value },
                    color = if (focusLocked) MacatPalette.Honey300 else Color.White,
                )
                Text(focusLabel ?: "Arahkan kamera ke kucing", style = MacatType.labelMd, color = Color.White, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = screenH * 0.286f + 278.dp))
            } else {
                CatBox(box, front, screenW, screenH, (state.liveConfidence * 100).roundToInt())
            }
        }

        // Top bar
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChunkyIconButton(R.drawable.ic_flash, if (flashOn) "Flash nyala" else "Flash mati", { flashOn = !flashOn }, kind = IconButtonKind.White,
                tint = if (flashOn) MacatPalette.Honey500 else MacatPalette.Ink900)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                when (state.phase) {
                    is CameraPhase.Searching -> if (state.liveBox != null)
                        StatusPill("Kucing terdeteksi!", bg = MacatPalette.Green400, fg = Color.White, pawTint = Color.White, foot = MacatPalette.Green500)
                    else StatusPill("Mencari kucing…")
                    is CameraPhase.Processing -> StatusPill("Memproses di HP · offline")
                    else -> {}
                }
            }
            ChunkyIconButton(R.drawable.ic_settings, "Pengaturan", onSettings, kind = IconButtonKind.White)
        }

        // Bottom controls
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(bottom = NavSpace),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(state.phase is CameraPhase.Processing, enter = slideInVertically { it / 2 } + fadeIn(), exit = fadeOut()) {
                val step = (state.phase as? CameraPhase.Processing)?.step ?: ProcessStep.FINDING
                ProcessingCard(step, Modifier.padding(horizontal = 32.dp))
            }
            if (state.phase is CameraPhase.Searching) {
                Box(Modifier.fillMaxWidth()) {
                    ZoomPill(zoom, minZoom < 1f, { zoom = it }, Modifier.align(Alignment.Center))
                    val mood = if (state.liveBox != null) MauMauMood.Happy else MauMauMood.Curious
                    Box(Modifier.align(if (state.liveBox != null) Alignment.CenterStart else Alignment.CenterEnd).padding(horizontal = 10.dp)) {
                        MauMau(mood, width = 80.dp)
                        if (state.liveBox != null) SpeechBubble("Ada kucing!", Modifier.offset(x = 64.dp, y = (-6).dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                com.macat.app.ui.components.ChunkySurface(
                    Modifier.size(52.dp).clickableNoRipple { latestStickerId?.let(onOpenSticker) ?: onOpenCats() },
                    color = Color.White, foot = MacatPalette.Green300, shape = RoundedCornerShape(14.dp), depth = 3.dp,
                ) {
                    Box(Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(11.dp)).background(MacatPalette.Cream200)) {
                        if (latestThumb != null) AsyncImage(java.io.File(latestThumb!!), "Stiker terakhir", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Shutter(detected = detected, busy = state.phase !is CameraPhase.Searching, onClick = ::capture)
                }
                ChunkyIconButton(R.drawable.ic_flip_camera, "Balik kamera", { front = !front }, kind = IconButtonKind.White)
            }
            Spacer(Modifier.height(16.dp))
        }

        // Result: sticker done → flies to the My Cats tab
        (state.phase as? CameraPhase.Done)?.let { done ->
            StickerDoneOverlay(done, screenW, screenH,
                onOpen = { done.stickers.firstOrNull()?.let { onOpenSticker(it.id) }; vm.reset() },
                onLanded = { onStickerLanded(done.stickers.size); vm.reset() })
        }
        fishToast?.let { msg ->
            MacatToast(
                msg, onDismiss = { fishToast = null },
                modifier = Modifier.statusBarsPadding().padding(top = 70.dp, start = 16.dp, end = 16.dp),
                actionText = "PatPat", onAction = onOpenPatPat, millis = 4500,
                leading = { MauMau(MauMauMood.Amazed, width = 34.dp) },
            )
        }
        if (state.askLocation == null) (state.phase as? CameraPhase.NoCat)?.let {
            NoCatSheet(onRetry = vm::reset, onManual = vm::processManually, onCancel = vm::discardPhoto, modifier = Modifier.align(Alignment.BottomCenter))
        }
        (state.phase as? CameraPhase.Failed)?.let { f ->
            LaunchedEffect(f) { delay(2500); vm.reset() }
            Box(Modifier.align(Alignment.Center).padding(24.dp).background(MacatPalette.Ink900, RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text(f.message, style = MacatType.bodyMd, color = Color.White)
            }
        }

        // Shutter flash (80 ms white)
        val flashAlpha = remember { Animatable(0f) }
        LaunchedEffect(flash) { if (flash > 0) { flashAlpha.snapTo(1f); flashAlpha.animateTo(0f, tween(MacatMotion.Instant * 3)) } }
        if (flashAlpha.value > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flashAlpha.value)))
    }
}

/** Corner-bracket reticle shown while searching. */
@Composable
private fun ScanReticle(modifier: Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val s = size.minDimension; val l = s * 0.18f; val w = 5.dp.toPx(); val r = 18.dp.toPx()
        val c = color
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(x, y + dy * l); lineTo(x, y + dy * r)
                quadraticTo(x, y, x + dx * r, y)
                lineTo(x + dx * l, y)
            }
            drawPath(path, c, style = Stroke(w, cap = StrokeCap.Round))
        }
        val p = w / 2
        corner(p, p, 1f, 1f); corner(s - p, p, -1f, 1f); corner(p, s - p, 1f, -1f); corner(s - p, s - p, -1f, -1f)
    }
}

/** Detected cat: green corners + dashed white frame + "Kucing · 96%" label, mapped from the frame. */
@Composable
private fun CatBox(box: android.graphics.RectF, mirrored: Boolean, screenW: Dp, screenH: Dp, percent: Int) {
    val density = LocalDensity.current
    // Analysis frame is roughly 4:3 portrait; preview uses FILL_CENTER → scale to cover, centre-crop.
    val frameAspect = 3f / 4f
    val sw = with(density) { screenW.toPx() }; val sh = with(density) { screenH.toPx() }
    val scale = maxOf(sw / frameAspect, sh) // virtual frame height in px
    val fw = scale * frameAspect; val fh = scale
    val ox = (sw - fw) / 2; val oy = (sh - fh) / 2
    val left = if (mirrored) 1 - box.right else box.left
    val right = if (mirrored) 1 - box.left else box.right
    val x0 = ox + left * fw; val x1 = ox + right * fw
    val y0 = oy + box.top * fh; val y1 = oy + box.bottom * fh
    Canvas(Modifier.fillMaxSize()) {
        val w = x1 - x0; val h = y1 - y0
        drawRoundRect(Color.White, Offset(x0, y0), Size(w, h), CornerRadius(24.dp.toPx()),
            style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))))
        val l = minOf(w, h) * 0.22f; val sw2 = 7.dp.toPx(); val r = 24.dp.toPx()
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(x, y + dy * l); lineTo(x, y + dy * r); quadraticTo(x, y, x + dx * r, y); lineTo(x + dx * l, y)
            }
            drawPath(path, MacatPalette.Green400, style = Stroke(sw2, cap = StrokeCap.Round))
        }
        corner(x0, y0, 1f, 1f); corner(x1, y0, -1f, 1f); corner(x0, y1, 1f, -1f); corner(x1, y1, -1f, -1f)
    }
    with(density) {
        StatusPill(
            "Kucing · $percent%", bg = Color.White, fg = MacatPalette.Ink900, pawTint = MacatPalette.Green400,
            modifier = Modifier.offset(x = (x0 + 12.dp.toPx()).toDp(), y = (y0 - 17.dp.toPx()).toDp()),
        )
    }
}

@Composable
private fun ZoomPill(zoom: Float, hasUltraWide: Boolean, onZoom: (Float) -> Unit, modifier: Modifier) {
    val stops = buildList { if (hasUltraWide) add(0.5f); add(1f); add(2f) }
    com.macat.app.ui.components.ChunkySurface(modifier, color = Color.White, foot = MacatPalette.Cream300, shape = CircleShape, depth = 3.dp) {
    Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stops.forEach { z ->
            val active = zoom == z
            Box(
                Modifier.size(36.dp).background(if (active) MacatPalette.Honey400 else Color.Transparent, CircleShape)
                    .clickableNoRipple { onZoom(z) },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (z == 0.5f) ".5" else "${z.toInt()}x", style = MacatType.labelSm, color = MacatPalette.Ink900)
            }
        }
    }
    }
}

/** Cat-eared shutter (DESIGN_SYSTEM §10.2): honey ring, green + paw when a cat is detected. */
@Composable
private fun Shutter(detected: Boolean, busy: Boolean, onClick: () -> Unit) {
    val press = remember { Animatable(1f) }
    val ears = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(detected) { ears.animateTo(if (detected) 1.2f else 1f, MacatMotion.bouncy()) }
    val ring = if (detected) MacatPalette.Green400 else MacatPalette.Honey400
    Box(
        Modifier.size(84.dp, 96.dp)
            .graphicsLayer { scaleX = press.value; scaleY = press.value; alpha = if (busy) 0.85f else 1f }
            .clickable(enabled = !busy, indication = null, interactionSource = null) {
                scope.launch { press.animateTo(0.88f, tween(80)); press.animateTo(1f, MacatMotion.bouncy()) }
                onClick()
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(Modifier.align(Alignment.TopCenter).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            repeat(2) { i ->
                Box(Modifier.rotate(if (i == 0) -16f else 16f).graphicsLayer { scaleY = ears.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }
                    .size(28.dp, 26.dp).clip(EarShape).background(ring))
            }
        }
        Box(
            Modifier.size(80.dp).background(ring, CircleShape).padding(8.dp)
                .background(if (detected) MacatPalette.Green400 else Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (detected) Icon(painterResource(R.drawable.ic_paw), "Jepret", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun ProcessingCard(step: ProcessStep, modifier: Modifier) {
    val titles = mapOf(
        ProcessStep.FINDING to "Lagi nyari kucingnya…",
        ProcessStep.CUTTING to "Lagi motong bulunya…",
        ProcessStep.SHINING to "Lagi nambah kilau…",
    )
    ChunkyCard(modifier.fillMaxWidth(), color = MacatPalette.White) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MauMau(MauMauMood.Peek, width = 64.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titles.getValue(step), style = MacatType.titleMd, color = MacatPalette.Ink900)
                Spacer(Modifier.height(2.dp))
                val labels = listOf("Mencari kucing", "Memotong", "Kilau")
                Text(
                    labels.mapIndexed { i, l -> if (i < step.ordinal) "$l ✓" else l }.joinToString(" · "),
                    style = MacatType.caption, color = MacatPalette.Ink400, maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                val target = (step.ordinal + 1) / 3f
                val anim = remember { Animatable(0f) }
                LaunchedEffect(step) { anim.animateTo(target, MacatMotion.gentle()) }
                Box(Modifier.fillMaxWidth().height(10.dp).background(MacatPalette.Cream200, CircleShape)) {
                    Box(Modifier.fillMaxWidth(anim.value).height(10.dp).background(MacatPalette.Green400, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun StickerDoneOverlay(
    done: CameraPhase.Done,
    screenW: Dp,
    screenH: Dp,
    onOpen: () -> Unit,
    onLanded: () -> Unit,
) {
    val sticker = done.stickers.firstOrNull() ?: return
    val enter = remember { Animatable(0f) }
    val fly = remember { Animatable(0f) }
    LaunchedEffect(done) {
        enter.animateTo(1f, MacatMotion.playful())
        delay(1300)
        fly.animateTo(1f, tween(MacatMotion.Playful, easing = FastOutSlowInEasing))
        onLanded()
    }
    val startSize = 260.dp
    // Target = "My Cats" tab icon (2nd tab in the floating nav).
    val navInset = with(LocalDensity.current) { androidx.compose.foundation.layout.WindowInsets.navigationBars.getBottom(this).toDp() }
    val targetX = 16.dp + (screenW - 32.dp) / com.macat.app.ui.components.MainTab.entries.size * 1.5f
    val targetY = screenH - navInset - 8.dp - 56.dp
    val startX = screenW / 2; val startY = screenH * 0.42f
    val t = fly.value
    // Curved flight: quadratic bezier with a control point off to the right.
    val cx = screenW * 0.85f; val cy = screenH * 0.6f
    val x = startX * (1 - t) * (1 - t) + cx * 2 * t * (1 - t) + targetX * t * t
    val y = startY * (1 - t) * (1 - t) + cy * 2 * t * (1 - t) + targetY * t * t
    val size = startSize + (24.dp - startSize) * t

    Box(Modifier.fillMaxSize()) {
        if (t < 0.05f) {
            Text(
                "Kucing tertangkap!",
                style = MacatType.display.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 96.dp)
                    .graphicsLayer { scaleX = enter.value; scaleY = enter.value },
            )
            MauMau(MauMauMood.Amazed, Modifier.align(Alignment.CenterStart).padding(start = 16.dp, top = 220.dp), width = 96.dp)
        }
        Box(
            Modifier.offset(x = x - size / 2, y = y - size / 2).size(size)
                .graphicsLayer { scaleX = enter.value; scaleY = enter.value; rotationZ = -8f * t + sticker.rotation * (1 - t) }
                .clickableNoRipple(onOpen),
        ) {
            StickerCutout(sticker.filePath, Modifier.fillMaxSize())
            if (t < 0.05f) {
                Sparkle(Modifier.align(Alignment.TopEnd).offset(x = 20.dp, y = (-10).dp), size = 34.dp)
                Sparkle(Modifier.align(Alignment.TopStart).offset(x = (-14).dp, y = 30.dp), size = 22.dp, delayMs = 200)
                Sparkle(Modifier.align(Alignment.BottomEnd).offset(x = 14.dp, y = (-30).dp), size = 26.dp, delayMs = 400)
            }
        }
        if (done.stickers.size > 1 && t < 0.05f) {
            MacatBadge("+${done.stickers.size} kucing", modifier = Modifier.offset(x = startX + 60.dp, y = startY + 80.dp))
        }
    }
}

@Composable
private fun NoCatSheet(onRetry: () -> Unit, onManual: () -> Unit, onCancel: () -> Unit, modifier: Modifier) {
    BottomOverlaySheet(modifier) {
        com.macat.app.ui.components.MauMauInBed(190.dp, mood = MauMauMood.Sad)
        Spacer(Modifier.height(16.dp))
        Text("Hmm, MauMau nggak nemu kucing", style = MacatType.headlineMd, color = MacatPalette.Ink900, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Fotonya tetap tersimpan di Galeri. Coba dekati kucingnya, atau proses manual kalau kucingnya ngumpet.",
            style = MacatType.bodyMd, color = MacatPalette.Ink500, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        ChunkyButton("Coba Lagi", onRetry, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ChunkyButton("Gajadi Foto", onCancel, Modifier.fillMaxWidth(), kind = ButtonKind.Soft, height = 48.dp, textStyle = MacatType.labelMd)
        TextAction("Proses manual", onManual)
    }
}

/** 19 Izin Lokasi — appears when the camera opens while location is not available. */
@Composable
private fun LocationAskSheet(ask: LocationAsk, onAllow: () -> Unit, onLater: () -> Unit) {
    Box(Modifier.fillMaxSize().background(MacatPalette.Ink900.copy(alpha = 0.4f)).clickableNoRipple(onLater)) {
        BottomOverlaySheet(Modifier.align(Alignment.BottomCenter).clickableNoRipple {}) {
            Box {
                com.macat.app.ui.components.MauMauInBed(190.dp, mood = MauMauMood.Curious)
                Box(Modifier.align(Alignment.TopEnd).offset(x = 44.dp, y = (-4).dp)) {
                    androidx.compose.foundation.Image(painterResource(R.drawable.pin_single), null, Modifier.size(48.dp, 61.dp))
                    MacatBadge("1", modifier = Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                if (ask == LocationAsk.DEVICE_OFF) "Lokasi HP kamu lagi mati" else "Mau ingat di mana kamu ketemu kucing?",
                style = MacatType.headlineMd, color = MacatPalette.Ink900, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when (ask) {
                    LocationAsk.PERMISSION -> "Izinkan lokasi supaya kucing hasil buruanmu muncul di Peta Kucing. Lokasi cuma disimpan di HP kamu dan nggak ikut di kolase."
                    LocationAsk.APP_SETTINGS -> "Izin lokasi MaCat diblokir. Buka Pengaturan > Izin > Lokasi, lalu izinkan supaya kucing hasil buruanmu muncul di Peta Kucing."
                    LocationAsk.DEVICE_OFF -> "Nyalakan lokasi supaya kucing hasil buruanmu muncul di Peta Kucing. Lokasi cuma disimpan di HP kamu dan nggak ikut di kolase."
                },
                style = MacatType.bodyMd, color = MacatPalette.Ink500, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            ChunkyButton(
                when (ask) {
                    LocationAsk.PERMISSION -> "Izinkan Lokasi"
                    LocationAsk.APP_SETTINGS -> "Buka Pengaturan"
                    LocationAsk.DEVICE_OFF -> "Nyalakan Lokasi"
                },
                onAllow, Modifier.fillMaxWidth(),
            )
            TextAction("Nanti saja", onLater)
        }
    }
}

@Composable
private fun BottomOverlaySheet(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val y = remember { Animatable(400f) }
    LaunchedEffect(Unit) { y.animateTo(0f, MacatMotion.playful()) }
    Column(
        modifier.fillMaxWidth().graphicsLayer { translationY = y.value }
            .background(MacatPalette.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.padding(vertical = 12.dp).size(40.dp, 5.dp).background(MacatPalette.Green300, CircleShape))
        content()
    }
}

@Composable
private fun CameraPermissionInline(onAllow: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MacatPalette.Cream100).padding(24.dp).padding(bottom = NavSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MauMau(MauMauMood.Sad, width = 140.dp)
        Spacer(Modifier.height(16.dp))
        Text("Kamera belum diizinkan", style = MacatType.titleLg, color = MacatPalette.Ink900)
        Spacer(Modifier.height(8.dp))
        Text("MauMau butuh kamera buat memotret kucing. Fotonya cuma disimpan di HP kamu.",
            style = MacatType.bodyMd, color = MacatPalette.Ink500, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        ChunkyButton("Izinkan Kamera", onAllow, Modifier.fillMaxWidth())
    }
}
