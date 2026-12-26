package com.macat.app.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lng: Double, val accuracyM: Float? = null)

/** Foreground-only location for tagging photos. Never leaves the device. */
class LocationProvider(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** The phone's own location switch (quick settings), independent of the app permission. */
    fun isDeviceLocationOn(): Boolean =
        LocationManagerCompat.isLocationEnabled(context.getSystemService(Context.LOCATION_SERVICE) as LocationManager)

    /** System "turn on location" dialog from Play Services, or null when it can't be offered (open settings instead). */
    suspend fun turnOnDialog(): IntentSender? {
        val request = LocationSettingsRequest.Builder()
            .addLocationRequest(LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 10_000).build())
            .setAlwaysShow(true)
            .build()
        return try {
            // Don't leave the button dead if Play Services hangs.
            withTimeoutOrNull(3_000) { LocationServices.getSettingsClient(context).checkLocationSettings(request).await() }
            null
        } catch (e: ResolvableApiException) {
            e.resolution.intentSender
        } catch (e: com.google.android.gms.common.api.ApiException) {
            null
        }
    }

    /** Current fix within 2 s (accuracy <= 100 m preferred), else last known, else null. */
    @SuppressLint("MissingPermission")
    suspend fun current(approximate: Boolean = false): GeoPoint? {
        if (!hasPermission()) return null
        val loc: Location? = runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            withTimeoutOrNull(2_000) {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
            } ?: run { cts.cancel(); client.lastLocation.await() }
        }.getOrNull() ?: lastKnownFallback()
        loc ?: return null
        val point = GeoPoint(loc.latitude, loc.longitude, if (loc.hasAccuracy()) loc.accuracy else null)
        return if (approximate) point.rounded() else point
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownFallback(): Location? = runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
    }.getOrNull()

    companion object {
        /** Great-circle distance in metres. */
        fun distanceM(aLat: Double, aLng: Double, bLat: Double, bLng: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(bLat - aLat)
            val dLng = Math.toRadians(bLng - aLng)
            val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLng / 2).pow(2)
            return 2 * r * atan2(sqrt(h), sqrt(1 - h))
        }
    }
}

/** "Kira-kira" precision: rounds to roughly ±100 m. */
fun GeoPoint.rounded(): GeoPoint = GeoPoint(
    (lat * 1000).roundToLong() / 1000.0,
    (lng * 1000).roundToLong() / 1000.0,
    100f,
)
