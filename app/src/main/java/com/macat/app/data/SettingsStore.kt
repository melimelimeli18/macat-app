package com.macat.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "macat_settings")

data class MacatSettings(
    val onboarded: Boolean = false,
    val userName: String = "Pemburu Kucing",
    val locationEnabled: Boolean = false,
    val locationAsked: Boolean = false,
    val approximateLocation: Boolean = false,
    val stickerOutline: Boolean = true,
    val demoLoaded: Boolean = false,
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val onboarded = booleanPreferencesKey("onboarded")
        val userName = stringPreferencesKey("user_name")
        val locationEnabled = booleanPreferencesKey("location_enabled")
        val locationAsked = booleanPreferencesKey("location_asked")
        val approximate = booleanPreferencesKey("approximate_location")
        val outline = booleanPreferencesKey("sticker_outline")
        val demoLoaded = booleanPreferencesKey("demo_loaded")
    }

    val settings: Flow<MacatSettings> = context.dataStore.data.map { p ->
        MacatSettings(
            onboarded = p[Keys.onboarded] ?: false,
            userName = p[Keys.userName] ?: "Pemburu Kucing",
            locationEnabled = p[Keys.locationEnabled] ?: false,
            locationAsked = p[Keys.locationAsked] ?: false,
            approximateLocation = p[Keys.approximate] ?: false,
            stickerOutline = p[Keys.outline] ?: true,
            demoLoaded = p[Keys.demoLoaded] ?: false,
        )
    }

    suspend fun current(): MacatSettings = settings.first()

    suspend fun setOnboarded() = context.dataStore.edit { it[Keys.onboarded] = true }
    suspend fun setUserName(name: String) = context.dataStore.edit { it[Keys.userName] = name }
    suspend fun setLocationEnabled(enabled: Boolean) = context.dataStore.edit {
        it[Keys.locationEnabled] = enabled
        it[Keys.locationAsked] = true
    }
    suspend fun setLocationAsked() = context.dataStore.edit { it[Keys.locationAsked] = true }
    suspend fun setApproximate(value: Boolean) = context.dataStore.edit { it[Keys.approximate] = value }
    suspend fun setStickerOutline(value: Boolean) = context.dataStore.edit { it[Keys.outline] = value }
    suspend fun setDemoLoaded() = context.dataStore.edit { it[Keys.demoLoaded] = true }

    /** PatPat: how many times each cat was patted, keyed by PatPat cat key ("maco", "s<stickerId>"). Survives app kills. */
    val patCounts: Flow<Map<String, Int>> = context.dataStore.data.map { p ->
        p.asMap().mapNotNull { (k, v) ->
            if (k.name.startsWith(PAT_PREFIX) && v is Int) k.name.removePrefix(PAT_PREFIX) to v else null
        }.toMap()
    }

    suspend fun incrementPat(catKey: String) = context.dataStore.edit {
        val key = intPreferencesKey(PAT_PREFIX + catKey)
        it[key] = (it[key] ?: 0) + 1
    }

    private companion object {
        const val PAT_PREFIX = "pat_count_"
    }
}
