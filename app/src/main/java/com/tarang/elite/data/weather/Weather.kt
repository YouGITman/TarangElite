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

data class SunTimes(val sunrise: LocalDateTime, val sunset: LocalDateTime)

data class Forecast(val place: Place, val hours: List<HourWeather>, val sun: List<SunTimes>, val fetchedAt: Long)

/** What the user cares about when choosing a time to train outside. */
enum class WeatherFactor(val label: String) {
    RAIN("Rain"), TEMP("Temperature"), WIND("Wind"), UV("UV"), DAYLIGHT("Daylight only"),
}

enum class Comfort(val label: String, val minC: Double, val maxC: Double) {
    COOL("Cool 5–15°", 5.0, 15.0),
    MILD("Mild 8–20°", 8.0, 20.0),
    WARM("Warm 15–25°", 15.0, 25.0),
}

data class OutdoorPrefs(
    val factors: Set<WeatherFactor> = WeatherFactor.entries.toSet(),
    val comfort: Comfort = Comfort.MILD,
    val sessionHours: Int = 1,
)

data class OutdoorWindow(
    val start: LocalDateTime,
    val end: LocalDateTime,
    val hours: List<HourWeather>,
    val reasons: List<String>,
)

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

    suspend fun forecast(place: Place): Pair<List<HourWeather>, List<SunTimes>> = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${"%.4f".format(Locale.UK, place.lat)}&longitude=${"%.4f".format(Locale.UK, place.lon)}" +
            "&hourly=temperature_2m,apparent_temperature,precipitation_probability,precipitation,wind_speed_10m,weather_code,uv_index,is_day" +
            "&daily=sunrise,sunset&forecast_days=2&timezone=auto&wind_speed_unit=kmh"
        val json = JSONObject(get(url))
        val h = json.getJSONObject("hourly")
        val times = h.getJSONArray("time")
        fun d(key: String, i: Int) = h.optJSONArray(key)?.optDouble(i, 0.0)?.takeUnless { it.isNaN() } ?: 0.0
        val hours = (0 until times.length()).map { i ->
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
        val daily = json.optJSONObject("daily")
        val rise = daily?.optJSONArray("sunrise")
        val set = daily?.optJSONArray("sunset")
        val sun = if (rise != null && set != null) {
            (0 until minOf(rise.length(), set.length())).mapNotNull { i ->
                runCatching { SunTimes(LocalDateTime.parse(rise.getString(i)), LocalDateTime.parse(set.getString(i))) }.getOrNull()
            }
        } else emptyList()
        hours to sun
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

fun isDaylight(t: LocalDateTime, sun: List<SunTimes>): Boolean {
    val day = sun.firstOrNull { it.sunrise.toLocalDate() == t.toLocalDate() } ?: return t.hour in 7..17
    // An hour slot counts if it starts after sunrise and ends by sunset.
    return !t.isBefore(day.sunrise.withMinute(0)) && !t.plusHours(1).isAfter(day.sunset)
}

/** Lower is better. Only the factors the user switched on count. */
private fun penalty(h: HourWeather, prefs: OutdoorPrefs): Double {
    var p = 0.0
    if (WeatherFactor.RAIN in prefs.factors) p += h.rainPct * 0.6 + h.rainMm * 15
    if (WeatherFactor.TEMP in prefs.factors) p += when {
        h.feelsC < prefs.comfort.minC -> (prefs.comfort.minC - h.feelsC) * 2.5
        h.feelsC > prefs.comfort.maxC -> (h.feelsC - prefs.comfort.maxC) * 2.5
        else -> 0.0
    }
    if (WeatherFactor.WIND in prefs.factors) p += (h.windKph - 12).coerceAtLeast(0.0) * 0.8
    if (WeatherFactor.UV in prefs.factors) p += (h.uv - 3).coerceAtLeast(0.0) * 6
    if (h.code >= 95) p += 200 // thunder is never a good window
    return p
}

private fun reasonsFor(hours: List<HourWeather>, prefs: OutdoorPrefs, sun: List<SunTimes>): List<String> = buildList {
    val rain = hours.maxOf { it.rainPct }
    val feels = hours.map { it.feelsC }.average()
    val wind = hours.maxOf { it.windKph }
    val uv = hours.maxOf { it.uv }
    if (WeatherFactor.RAIN in prefs.factors) add(if (rain <= 15) "dry" else "$rain% rain")
    if (WeatherFactor.TEMP in prefs.factors) add("feels ${Math.round(feels)}°")
    if (WeatherFactor.WIND in prefs.factors) add(
        when {
            wind < 12 -> "light wind"
            wind < 25 -> "breezy (${Math.round(wind)} km/h)"
            else -> "windy (${Math.round(wind)} km/h)"
        },
    )
    if (WeatherFactor.UV in prefs.factors) add(if (uv >= 6) "high UV, cover up" else if (uv >= 3) "moderate UV" else "low UV")
    if (WeatherFactor.DAYLIGHT in prefs.factors && hours.all { isDaylight(it.time, sun) }) add("daylight")
}

/**
 * Best run of [OutdoorPrefs.sessionHours] consecutive hours in the next ~18 hours,
 * scored only on the chosen factors. With DAYLIGHT on, every hour must be between
 * sunrise and sunset; otherwise 06:00–22:00 is allowed.
 */
fun bestOutdoorWindow(
    hours: List<HourWeather>,
    sun: List<SunTimes>,
    prefs: OutdoorPrefs,
    now: LocalDateTime = LocalDateTime.now(),
): OutdoorWindow? {
    val from = now.withMinute(0).withSecond(0).withNano(0)
    val pool = hours.filter { !it.time.isBefore(from) && it.time.isBefore(now.plusHours(18)) }
    val len = prefs.sessionHours.coerceIn(1, 3)
    fun allowed(h: HourWeather) =
        if (WeatherFactor.DAYLIGHT in prefs.factors) isDaylight(h.time, sun) else h.time.hour in 6..21
    val best = pool.indices
        .mapNotNull { i ->
            val run = pool.subList(i, minOf(i + len, pool.size))
            val consecutive = run.size == len && run.zipWithNext().all { (a, b) -> b.time == a.time.plusHours(1) }
            if (consecutive && run.all(::allowed)) run else null
        }
        .minByOrNull { run -> run.sumOf { penalty(it, prefs) } / run.size }
        ?: return null
    return OutdoorWindow(best.first().time, best.last().time.plusHours(1), best, reasonsFor(best, prefs, sun))
}
