package com.tarang.elite.data.weather

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.util.Locale

data class Place(val name: String, val lat: Double, val lon: Double)

data class HourWeather(
    val time: LocalDateTime,
    val tempC: Double,
    val feelsC: Double,
    val rainPct: Int,
    val rainMm: Double,
    val windKph: Double,
    val code: Int,
    val uv: Double,
    val isDay: Boolean,
)

data class Forecast(val place: Place, val hours: List<HourWeather>, val fetchedAt: Long)

/** WMO weather code to a short label and emoji. */
fun weatherLook(code: Int, isDay: Boolean = true): Pair<String, String> = when (code) {
    0 -> (if (isDay) "☀️" else "🌙") to "Clear"
    1, 2 -> (if (isDay) "🌤️" else "🌙") to "Partly cloudy"
    3 -> "☁️" to "Cloudy"
    45, 48 -> "🌫️" to "Fog"
    51, 53, 55, 56, 57 -> "🌦️" to "Drizzle"
    61, 63, 66, 80, 81 -> "🌧️" to "Rain"
    65, 67, 82 -> "🌧️" to "Heavy rain"
    71, 73, 75, 77, 85, 86 -> "🌨️" to "Snow"
    95, 96, 99 -> "⛈️" to "Thunder"
    else -> "🌡️" to "—"
}

/** Open-Meteo: free, no API key. */
object WeatherApi {

    suspend fun forecast(place: Place): List<HourWeather> = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${"%.4f".format(Locale.UK, place.lat)}&longitude=${"%.4f".format(Locale.UK, place.lon)}" +
            "&hourly=temperature_2m,apparent_temperature,precipitation_probability,precipitation,wind_speed_10m,weather_code,uv_index,is_day" +
            "&forecast_days=2&timezone=auto&wind_speed_unit=kmh"
        val json = JSONObject(get(url))
        val h = json.getJSONObject("hourly")
        val times = h.getJSONArray("time")
        fun d(key: String, i: Int) = h.optJSONArray(key)?.optDouble(i, 0.0)?.takeUnless { it.isNaN() } ?: 0.0
        (0 until times.length()).map { i ->
            HourWeather(
                time = LocalDateTime.parse(times.getString(i)),
                tempC = d("temperature_2m", i),
                feelsC = d("apparent_temperature", i),
                rainPct = d("precipitation_probability", i).toInt(),
                rainMm = d("precipitation", i),
                windKph = d("wind_speed_10m", i),
                code = d("weather_code", i).toInt(),
                uv = d("uv_index", i),
                isDay = d("is_day", i) >= 1.0,
            )
        }
    }

    suspend fun geocode(query: String): Place? = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val json = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=en&format=json"))
        val r = json.optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
        val label = listOfNotNull(r.optString("name").takeIf { it.isNotBlank() }, r.optString("admin1").takeIf { it.isNotBlank() })
            .distinct().joinToString(", ")
        Place(label, r.getDouble("latitude"), r.getDouble("longitude"))
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        return try {
            if (conn.responseCode !in 200..299) error("Weather service returned ${conn.responseCode}")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

/** Last known coarse location without Play services. Null if no permission or no fix yet. */
@SuppressLint("MissingPermission")
fun lastKnownPlace(context: Context): Place? {
    val granted = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    if (!granted) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val loc = lm.getProviders(true)
        .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time } ?: return null
    return Place("Your location", loc.latitude, loc.longitude)
}

/**
 * Picks the best single hour for outdoor exercise in the next ~16 hours of daylight-ish time
 * (06:00–21:00). Lower rain chance, comfortable feel (8–20 °C ideal), lighter wind.
 */
fun bestOutdoorHour(hours: List<HourWeather>, now: LocalDateTime = LocalDateTime.now()): HourWeather? =
    hours.asSequence()
        .filter { !it.time.isBefore(now.withMinute(0).withSecond(0).withNano(0)) && it.time.isBefore(now.plusHours(16)) }
        .filter { it.time.hour in 6..21 }
        .minByOrNull { h ->
            val comfort = when {
                h.feelsC < 8 -> (8 - h.feelsC) * 2
                h.feelsC > 20 -> (h.feelsC - 20) * 2
                else -> 0.0
            }
            h.rainPct * 0.6 + comfort + h.windKph * 0.3 + if (h.code >= 95) 100.0 else 0.0
        }
