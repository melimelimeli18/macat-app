package com.macat.app

import android.app.Application
import android.content.Context
import com.macat.app.collage.CollageRenderer
import com.macat.app.collage.TemplateRepository
import com.macat.app.data.CatRepository
import com.macat.app.data.PatPatStore
import com.macat.app.data.SettingsStore
import com.macat.app.data.db.MacatDatabase
import com.macat.app.data.storage.MediaStorage
import com.macat.app.location.LocationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre

/** Manual dependency container (keeps the build simple; swap for Hilt if the app grows). */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob())
    val db = MacatDatabase.create(context)
    val settings = SettingsStore(context)
    val patPat = PatPatStore(context)
    val storage = MediaStorage(context)
    val location = LocationProvider(context)
    val repo = CatRepository(context, db, storage, settings)
    val templates = TemplateRepository(context)
    val renderer = CollageRenderer(context)

    /** New stickers not yet seen in My Cats (badge on the tab). */
    val unseenStickers = MutableStateFlow(0)

    /** Full-screen overlays (e.g. "no cat found" sheet) hide the floating nav. */
    val navHidden = MutableStateFlow(false)

    /** "Nanti saja" on the camera's location popup: don't ask again until the app is restarted. */
    var locationAskSnoozed = false
}

class MacatApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        MapLibre.getInstance(this)
        container.appScope.launch { runCatching { container.repo.prepareSegmenter() } }
    }
}

val Context.container: AppContainer get() = (applicationContext as MacatApp).container
