package com.example.islamic

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val cityName: String,
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {

    /**
     * Fetches the device's real GPS / fused location and reverse-geocodes it into a city name.
     * Caller MUST verify ACCESS_COARSE_LOCATION or ACCESS_FINE_LOCATION is granted before invoking.
     */
    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(context: Context): Result<DetectedLocation> = withContext(Dispatchers.IO) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val loc = suspendCancellableCoroutine<android.location.Location?> { cont ->
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            cont.resume(location)
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last -> cont.resume(last) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener {
                        client.lastLocation
                            .addOnSuccessListener { last -> cont.resume(last) }
                            .addOnFailureListener { cont.resume(null) }
                    }
                cont.invokeOnCancellation { cts.cancel() }
            } ?: return@withContext Result.failure(
                IllegalStateException("Location unavailable. Make sure GPS/Location is enabled on your device.")
            )

            val lat = loc.latitude
            val lon = loc.longitude
            val city = reverseGeocodeCity(context, lat, lon)
                ?: String.format(Locale.US, "%.2f°, %.2f°", lat, lon)

            Result.success(DetectedLocation(cityName = city, latitude = lat, longitude = lon))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeCity(context: Context, lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val name = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
                        cont.resume(name)
                    }
                }
            } else {
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
            }
        } catch (_: Exception) {
            null
        }
    }
}
