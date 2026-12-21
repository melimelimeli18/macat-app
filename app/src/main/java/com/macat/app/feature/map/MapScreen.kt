package com.macat.app.feature.map

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.gson.JsonObject
import com.macat.app.R
import com.macat.app.container
import com.macat.app.data.CatRepository
import com.macat.app.data.db.SpotEntity
import com.macat.app.data.db.StickerWithPhoto
import com.macat.app.feature.settings.SettingsSheet
import com.macat.app.ui.components.ChunkyCard
import com.macat.app.ui.components.ChunkyIconButton
import com.macat.app.ui.components.MacatChip
import com.macat.app.ui.components.MauMau
import com.macat.app.ui.components.MauMauMood
import com.macat.app.ui.theme.MacatPalette
import com.macat.app.ui.theme.MacatType
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/positron"
private const val SRC_SPOTS = "spots"
private const val SRC_ME = "me"
private const val L_CLUSTERS = "clusters"
private const val L_SPOTS = "spot-pins"

/** Spot with counts after the current filter is applied. */
data class MapSpot(val spot: SpotEntity, val stickers: List<StickerWithPhoto>)

sealed interface MapFilter {
    data object Month : MapFilter
    data object All : MapFilter
    data object Favorites : MapFilter
    data class Name(val name: String) : MapFilter
}

/** 20 Peta Kucing (+ 21 Popup Spot). */
@Composable
fun MapScreen(onOpenGallery: (spotId: Long, stickerId: Long?) -> Unit) {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val spots by remember { c.repo.observeSpots() }.collectAsState(emptyList())
    val stickers by remember { c.repo.observeStickers() }.collectAsState(emptyList())
    val names by remember { c.repo.observeCatNames() }.collectAsState(emptyList())
    var filter by remember { mutableStateOf<MapFilter>(MapFilter.Month) }
    var selected by remember { mutableStateOf<Long?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var me by remember { mutableStateOf<LatLng?>(null) }
    var centred by remember { mutableStateOf(false) }

    val nowKey = CatRepository.monthKey(System.currentTimeMillis())
    val filtered = stickers.filter {
        it.spotId != null && when (val f = filter) {
            MapFilter.Month -> it.monthKey == nowKey
            MapFilter.All -> true
            MapFilter.Favorites -> it.isFavorite
            is MapFilter.Name -> it.catName == f.name
        }
    }
    val bySpot = filtered.groupBy { it.spotId!! }
    val mapSpots = spots.mapNotNull { s -> bySpot[s.id]?.let { MapSpot(s, it) } }

    fun locate() = scope.launch {
        val p = c.location.current() ?: return@launch
        me = LatLng(p.lat, p.lng)
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat, p.lng), 15.5))
    }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) {
            // Granting here also turns on location tagging for new photos.
            scope.launch { c.settings.setLocationEnabled(true) }
            locate()
        }
    }
    // Ask for location as soon as the map opens (Android itself stops showing the dialog after repeated denials).
    LaunchedEffect(Unit) {
        if (!c.location.hasPermission()) {
            locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
            getMapAsync { m ->
                map = m
                m.uiSettings.isAttributionEnabled = false
                m.uiSettings.isLogoEnabled = false
                m.uiSettings.isCompassEnabled = false
                m.uiSettings.isRotateGesturesEnabled = false
                m.uiSettings.isTiltGesturesEnabled = false
                m.cameraPosition = CameraPosition.Builder().target(LatLng(-6.2088, 106.8456)).zoom(12.0).build()
                m.setStyle(Style.Builder().fromUri(STYLE_URL)) { st ->
                    recolor(st)
                    setupLayers(context, st)
                    style = st
                }
                m.addOnMapClickListener { point ->
                    val screen = m.projection.toScreenLocation(point)
                    val cluster = m.queryRenderedFeatures(screen, L_CLUSTERS).firstOrNull()
                    if (cluster != null) {
                        m.animateCamera(CameraUpdateFactory.newLatLngZoom(point, m.cameraPosition.zoom + 2))
                        return@addOnMapClickListener true
                    }
                    val f = m.queryRenderedFeatures(screen, L_SPOTS).firstOrNull()
                    selected = f?.getNumberProperty("spotId")?.toLong()
                    f != null
                }
            }
        }
    }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycle.removeObserver(obs)
            mapView.onPause(); mapView.onStop(); mapView.onDestroy()
        }
    }

    // Push data into the map whenever spots / filter / selection change.
    LaunchedEffect(style, mapSpots, selected, me) {
        val st = style ?: return@LaunchedEffect
        val features = mapSpots.map { ms ->
            val count = ms.stickers.size
            val sel = ms.spot.id == selected
            val icon = (if (sel) "pinsel-" else "pin-") + count
            if (st.getImage(icon) == null) st.addImage(icon, pinBitmap(context, count, sel))
            Feature.fromGeometry(Point.fromLngLat(ms.spot.centerLng, ms.spot.centerLat), JsonObject().apply {
                addProperty("spotId", ms.spot.id)
                addProperty("icon", icon)
                addProperty("cats", count)
            })
        }
        st.getSourceAs<GeoJsonSource>(SRC_SPOTS)?.setGeoJson(FeatureCollection.fromFeatures(features))
        st.getSourceAs<GeoJsonSource>(SRC_ME)?.setGeoJson(
            FeatureCollection.fromFeatures(listOfNotNull(me?.let { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) }))
        )
        if (!centred && mapSpots.isNotEmpty()) {
            centred = true
            val m = map ?: return@LaunchedEffect
            if (mapSpots.size == 1) {
                m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(mapSpots[0].spot.centerLat, mapSpots[0].spot.centerLng), 15.0))
            } else {
                val b = LatLngBounds.Builder().apply { mapSpots.forEach { include(LatLng(it.spot.centerLat, it.spot.centerLng)) } }.build()
                m.moveCamera(CameraUpdateFactory.newLatLngBounds(b, 160))
            }
        }
    }
    LaunchedEffect(style) {
        if (style != null && spots.isEmpty() && c.location.hasPermission()) locate()
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ mapView }, Modifier.fillMaxSize())

        // Header (Figma 20): lime band with MauMau + title, filter chips in a white card overlapping its bottom edge.
        com.macat.app.ui.components.LimeHeader(
            androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 122.dp,
        )
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).background(MacatPalette.Honey400, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.BottomCenter,
                ) { MauMau(MauMauMood.Happy, width = 36.dp) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Peta Kucing", style = MacatType.titleLg, color = MacatPalette.White)
                    val label = when (val f = filter) { MapFilter.Month -> "bulan ini"; MapFilter.All -> "semua"; MapFilter.Favorites -> "favorit"; is MapFilter.Name -> f.name }
                    Text("${filtered.size} kucing · ${mapSpots.size} spot · $label", style = MacatType.caption, color = MacatPalette.White.copy(alpha = 0.9f))
                }
                ChunkyIconButton(R.drawable.ic_settings, "Pengaturan", { showSettings = true })
            }
            Spacer(Modifier.height(14.dp))
            ChunkyCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), radius = 22.dp) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { MacatChip("Bulan ini", filter == MapFilter.Month, { filter = MapFilter.Month; selected = null }) }
                    item { MacatChip("Semua", filter == MapFilter.All, { filter = MapFilter.All; selected = null }) }
                    item { MacatChip("Favorit", filter == MapFilter.Favorites, { filter = MapFilter.Favorites; selected = null }, icon = R.drawable.ic_heart_solid, iconTint = MacatPalette.Cherry) }
                    items(names) { n -> MacatChip(n, filter == MapFilter.Name(n), { filter = MapFilter.Name(n); selected = null }) }
                }
            }
        }

        if (mapSpots.isEmpty() && style != null) {
            ChunkyCard(Modifier.align(Alignment.Center).padding(32.dp)) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    MauMau(MauMauMood.Curious, width = 96.dp)
                    Spacer(Modifier.height(8.dp))
                    Text("Belum ada kucing di peta", style = MacatType.titleMd, color = MacatPalette.Ink900)
                    Text(
                        when {
                            spots.isNotEmpty() -> "Coba ganti filter di atas."
                            c.location.hasPermission() -> "Potret kucing pakai kamera, nanti tempat ketemunya muncul di sini."
                            else -> "Nyalakan lokasi di ⚙ supaya MauMau ingat tempat kamu ketemu kucing."
                        },
                        style = MacatType.bodyMd, color = MacatPalette.Ink500,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }

        Column(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 108.dp),
            horizontalAlignment = Alignment.End,
        ) {
            ChunkyIconButton(R.drawable.ic_locate, "Lokasiku", {
                if (c.location.hasPermission()) locate()
                else locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }, tint = MacatPalette.Sky500)
        }
        Text(
            "© OpenStreetMap · OpenFreeMap", style = MacatType.caption, color = MacatPalette.Ink500,
            modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 16.dp, bottom = 100.dp)
                .background(MacatPalette.White.copy(alpha = 0.7f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }

    mapSpots.firstOrNull { it.spot.id == selected }?.let { ms ->
        SpotSheet(
            spot = ms.spot,
            stickers = stickers.filter { it.spotId == ms.spot.id },
            onDismiss = { selected = null },
            onOpenGallery = { stickerId -> selected = null; onOpenGallery(ms.spot.id, stickerId) },
            onRename = { name -> scope.launch { c.repo.renameSpot(ms.spot.id, name) } },
        )
    }
    if (showSettings) SettingsSheet(onDismiss = { showSettings = false })
}

/** Tints the positron basemap towards the MaCat palette (cream land, sky water, soft green parks). */
private fun recolor(style: Style) {
    style.layers.forEach { layer ->
        val id = layer.id.lowercase()
        when (layer) {
            is BackgroundLayer -> layer.setProperties(PropertyFactory.backgroundColor("#D9F7E1"))
            is FillLayer -> when {
                "water" in id -> layer.setProperties(PropertyFactory.fillColor("#D3E9F8"))
                "park" in id || "grass" in id || "wood" in id || "landcover" in id -> layer.setProperties(PropertyFactory.fillColor("#A9E6B8"))
                "building" in id -> layer.setProperties(PropertyFactory.fillColor("#C2EDCC"))
                "landuse" in id -> layer.setProperties(PropertyFactory.fillColor("#CDF2D6"))
            }
            is LineLayer -> when {
                "waterway" in id -> layer.setProperties(PropertyFactory.lineColor("#D3E9F8"))
                "highway" in id || "road" in id || "street" in id -> layer.setProperties(PropertyFactory.lineColor("#FFFFFF"))
            }
            else -> {}
        }
    }
}

private fun setupLayers(context: Context, st: Style) {
    st.addImage("cluster", ContextCompat.getDrawable(context, R.drawable.pin_cluster)!!.toBitmap())
    st.addSource(
        GeoJsonSource(
            SRC_SPOTS, FeatureCollection.fromFeatures(emptyList()),
            GeoJsonOptions().withCluster(true).withClusterRadius(48).withClusterMaxZoom(14)
                .withClusterProperty("cats", Expression.literal("+"), Expression.get("cats")),
        )
    )
    st.addSource(GeoJsonSource(SRC_ME, FeatureCollection.fromFeatures(emptyList())))
    st.addLayer(
        CircleLayer("me-halo", SRC_ME).withProperties(
            PropertyFactory.circleRadius(18f), PropertyFactory.circleColor("#5BB8F0"), PropertyFactory.circleOpacity(0.25f),
        )
    )
    st.addLayer(
        CircleLayer("me-dot", SRC_ME).withProperties(
            PropertyFactory.circleRadius(8f), PropertyFactory.circleColor("#3A9EE0"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(3f),
        )
    )
    st.addLayer(
        SymbolLayer(L_CLUSTERS, SRC_SPOTS).withProperties(
            PropertyFactory.iconImage("cluster"),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.textField(Expression.toString(Expression.get("cats"))),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(16f),
            PropertyFactory.textColor("#231A1F"),
            PropertyFactory.textAllowOverlap(true),
        ).withFilter(Expression.has("point_count"))
    )
    st.addLayer(
        SymbolLayer(L_SPOTS, SRC_SPOTS).withProperties(
            PropertyFactory.iconImage(Expression.get("icon")),
            PropertyFactory.iconAnchor("bottom"),
            PropertyFactory.iconAllowOverlap(true),
        ).withFilter(Expression.not(Expression.has("point_count")))
    )
}

/** MauMau pin + orange count badge, drawn once per (count, selected). */
private fun pinBitmap(context: Context, count: Int, selected: Boolean): Bitmap {
    val d = context.resources.displayMetrics.density
    val pin = ContextCompat.getDrawable(context, if (selected) R.drawable.pin_selected else R.drawable.pin_single)!!
    val pw = (48 * d).toInt(); val ph = (pw * pin.intrinsicHeight / pin.intrinsicWidth.toFloat()).toInt()
    val pad = (12 * d).toInt()
    val out = createBitmap(pw + pad, ph + pad)
    val cv = Canvas(out)
    pin.setBounds(0, pad, pw, pad + ph); pin.draw(cv)
    if (count > 1) {
        val r = 11 * d
        val cx = pw + pad - r - 1; val cy = r + 1
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.WHITE; cv.drawCircle(cx, cy, r, p)
        p.color = 0xFFFF8A3D.toInt(); cv.drawCircle(cx, cy, r - 2 * d, p)
        p.color = android.graphics.Color.WHITE; p.textSize = 12 * d; p.typeface = Typeface.DEFAULT_BOLD; p.textAlign = Paint.Align.CENTER
        cv.drawText(count.toString(), cx, cy - (p.descent() + p.ascent()) / 2, p)
    }
    return out
}
