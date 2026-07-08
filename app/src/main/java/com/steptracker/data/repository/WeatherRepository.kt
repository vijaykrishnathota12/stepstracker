package com.steptracker.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

data class WeatherInfo(
    val temperatureC: Double,
    val condition: String,
    val emoji: String,
    val placeName: String
)

/**
 * The app's one and only network-touching feature. Everything else (steps,
 * water, weight, goals, reminders) stays fully on-device — this repository
 * is intentionally kept separate from [FitnessRepository] so that boundary
 * stays obvious in the code, not just in comments.
 */
class WeatherRepository(private val context: Context) {

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun fetchCurrentWeather(): WeatherInfo? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null
        val location = getLocation() ?: return@withContext null
        val (temp, code) = fetchForecast(location.latitude, location.longitude) ?: return@withContext null
        val place = reverseGeocode(location.latitude, location.longitude)
        val (condition, emoji) = describeWeatherCode(code)
        WeatherInfo(temp, condition, emoji, place)
    }

    private suspend fun getLocation(): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        for (provider in lm.getProviders(true)) {
            try {
                lm.getLastKnownLocation(provider)?.let { return it }
            } catch (e: SecurityException) {
                // Coarse-only access can throw for some providers (e.g. GPS) —
                // keep trying the rest instead of giving up on the whole lookup.
            }
        }
        return requestSingleLocationUpdate(lm)
    }

    // requestSingleUpdate is deprecated in favor of getCurrentLocation (API 30+)
    // or the Play-services FusedLocationProviderClient — this app's minSdk is
    // 26 and deliberately avoids adding a Play-services dependency for one
    // best-effort location fetch.
    @Suppress("DEPRECATION")
    private suspend fun requestSingleLocationUpdate(lm: LocationManager): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val provider = when {
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    lm.isProviderEnabled(LocationManager.GPS_PROVIDER)     -> LocationManager.GPS_PROVIDER
                    else -> null
                }
                if (provider == null) {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        lm.removeUpdates(this)
                        if (cont.isActive) cont.resume(location)
                    }
                }
                // Explicit main looper — requestSingleUpdate's null-looper overload
                // requires the calling thread to already have one prepared, which a
                // coroutine dispatcher thread (Dispatchers.IO) does not.
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
            } catch (e: SecurityException) {
                cont.resume(null)
            }
        }

    private fun fetchForecast(lat: Double, lon: Double): Pair<Double, Int>? = try {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val current = JSONObject(body).getJSONObject("current")
        current.getDouble("temperature_2m") to current.getInt("weather_code")
    } catch (e: Exception) {
        null
    }

    private fun reverseGeocode(lat: Double, lon: Double): String = try {
        @Suppress("DEPRECATION")
        val addresses = Geocoder(context).getFromLocation(lat, lon, 1)
        addresses?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea } ?: "Current location"
    } catch (e: Exception) {
        "Current location"
    }

    // WMO weather codes, as returned by Open-Meteo.
    private fun describeWeatherCode(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear sky" to "☀️"
        1, 2, 3 -> "Partly cloudy" to "⛅"
        45, 48 -> "Fog" to "🌫️"
        51, 53, 55, 56, 57 -> "Drizzle" to "🌦️"
        61, 63, 65, 66, 67 -> "Rain" to "🌧️"
        71, 73, 75, 77 -> "Snow" to "❄️"
        80, 81, 82 -> "Rain showers" to "🌧️"
        85, 86 -> "Snow showers" to "🌨️"
        95, 96, 99 -> "Thunderstorm" to "⛈️"
        else -> "Cloudy" to "☁️"
    }
}
