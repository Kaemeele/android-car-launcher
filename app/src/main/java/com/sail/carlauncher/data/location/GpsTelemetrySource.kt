package com.sail.carlauncher.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class TelemetryState(
    val speedKmh: Int = 0,
    val bearingDeg: Float = 0f,
    val altitudeMeters: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val isSpeedLimitExceeded: Boolean = false
)

class GpsTelemetrySource(
    private val context: Context
) {
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var lastValidBearing = 0f

    fun observeTelemetry(speedLimitKmhProvider: () -> Int): Flow<TelemetryState> = callbackFlow {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine) {
            trySend(TelemetryState())
            awaitClose { }
            return@callbackFlow
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val speedKmh = (location.speed * 3.6f).toInt().coerceAtLeast(0)
                if (speedKmh > 4 && location.hasBearing()) {
                    lastValidBearing = location.bearing
                }
                val limit = speedLimitKmhProvider()
                trySend(
                    TelemetryState(
                        speedKmh = speedKmh,
                        bearingDeg = lastValidBearing,
                        altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
                        isSpeedLimitExceeded = limit > 0 && speedKmh > limit
                    )
                )
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        val provider = if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            LocationManager.GPS_PROVIDER
        } else {
            LocationManager.NETWORK_PROVIDER
        }

        locationManager.requestLocationUpdates(
            provider,
            500L,
            0f,
            listener,
            Looper.getMainLooper()
        )

        awaitClose {
            locationManager.removeUpdates(listener)
        }
    }
}
