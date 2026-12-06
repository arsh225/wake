package com.arsh.wake.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

data class Weather(val tempC: Int, val code: Int, val city: String, val at: Long)

object WeatherRepo {
    private const val FILE = "wake_store"
    private const val KEY = "weather_v1"

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun cached(context: Context): Weather? {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return null
        return runCatching {
            val o = JSONObject(raw)
            Weather(o.getInt("temp"), o.getInt("code"), o.getString("city"), o.getLong("at"))
        }.getOrNull()
    }

    /** Last known location + current temperature; null when unavailable (offline, no fix). */
    suspend fun refresh(context: Context): Weather? = withContext(Dispatchers.IO) {
        if (!hasPermission(context)) return@withContext null
        val (lat, lon) = lastLocation(context) ?: return@withContext null
        val body = http(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&timezone=auto"
        ) ?: return@withContext null
        val current = JSONObject(body).getJSONObject("current")
        val weather = Weather(
            tempC = current.getDouble("temperature_2m").roundToInt(),
            code = current.getInt("weather_code"),
            city = reverseGeocode(context, lat, lon),
            at = System.currentTimeMillis(),
        )
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(
                KEY,
                JSONObject().apply {
                    put("temp", weather.tempC)
                    put("code", weather.code)
                    put("city", weather.city)
                    put("at", weather.at)
                }.toString(),
            )
            .apply()
        weather
    }

    private fun lastLocation(context: Context): Pair<Double, Double>? {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        return runCatching {
            manager.allProviders
                .mapNotNull { provider -> manager.getLastKnownLocation(provider) }
                .maxByOrNull { it.time }
                ?.let { it.latitude to it.longitude }
        }.getOrNull()
    }

    private fun reverseGeocode(context: Context, lat: Double, lon: Double): String {
        if (!Geocoder.isPresent()) return "Local"
        return runCatching {
            @Suppress("DEPRECATION")
            Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)
                ?.firstOrNull()?.locality
                ?: "Local"
        }.getOrDefault("Local")
    }

    private fun http(url: String): String? = runCatching {
        (URL(url).openConnection() as HttpURLConnection).run {
            connectTimeout = 8_000
            readTimeout = 8_000
            try {
                if (responseCode == 200) inputStream.bufferedReader().use { it.readText() } else null
            } finally {
                disconnect()
            }
        }
    }.getOrNull()
}
