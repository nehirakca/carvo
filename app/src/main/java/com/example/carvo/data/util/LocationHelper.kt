package com.example.carvo.data.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class GeoLocationResult(
    val latitude: Double,
    val longitude: Double,
    val city: String,
    val district: String,
    val addressText: String
)

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): GeoLocationResult? {
        if (!hasLocationPermission(context)) return null

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val location = getBestLocation(context, locationManager) ?: return null

        return withContext(Dispatchers.IO) {
            reverseGeocode(context, location.latitude, location.longitude)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestLocation(context: Context, lm: LocationManager): Location? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val activeProvider = when {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (activeProvider != null) {
                val fresh = withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        try {
                            lm.getCurrentLocation(
                                activeProvider,
                                null,
                                ContextCompat.getMainExecutor(context)
                            ) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return fresh
            }
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            try {
                val candidate = lm.getLastKnownLocation(provider)
                if (candidate != null && (best == null || candidate.accuracy < best.accuracy)) {
                    best = candidate
                }
            } catch (_: Exception) {
            }
        }
        return best
    }

    private fun reverseGeocode(context: Context, lat: Double, lng: Double): GeoLocationResult {
        var city = "İstanbul"
        var district = "Maslak"
        var addressText = "Lat: ${String.format(Locale.US, "%.4f", lat)}, Lng: ${String.format(Locale.US, "%.4f", lng)}"

        try {
            val geocoder = Geocoder(context, Locale("tr", "TR"))
            @Suppress("DEPRECATION")
            val addresses: List<Address>? = geocoder.getFromLocation(lat, lng, 1)
            val addr = addresses?.firstOrNull()
            if (addr != null) {
                city = addr.adminArea?.takeIf { it.isNotBlank() } ?: addr.locality ?: city
                district = addr.subAdminArea?.takeIf { it.isNotBlank() }
                    ?: addr.subLocality?.takeIf { it.isNotBlank() }
                    ?: addr.locality
                    ?: district
                val line = addr.getAddressLine(0)
                if (!line.isNullOrBlank()) {
                    addressText = line
                } else {
                    addressText = "$district, $city"
                }
            }
        } catch (_: Exception) {
            // Geocoder offline fallback keeps coordinates
        }

        return GeoLocationResult(
            latitude = lat,
            longitude = lng,
            city = city,
            district = district,
            addressText = addressText
        )
    }
}
