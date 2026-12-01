package com.tarang.elite.data.settings

import android.content.Context
import com.tarang.elite.data.weather.Comfort
import com.tarang.elite.data.weather.OutdoorPrefs
import com.tarang.elite.data.weather.WeatherFactor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class WaterMode(val label: String) { SMART("Smart"), FIXED("Fixed") }

data class AppSettings(
    val waterMode: WaterMode = WaterMode.SMART,
    /** Used only when [waterMode] is FIXED. */
    val fixedWaterMl: Int = 2500,
    /** Weather: follow the phone's location, or use the saved place below. */
    val weatherUseDevice: Boolean = true,
    val weatherPlaceName: String? = null,
    val weatherLat: Double? = null,
    val weatherLon: Double? = null,
    val outdoorFactors: Set<WeatherFactor> = WeatherFactor.entries.toSet(),
    val outdoorComfort: Comfort = Comfort.MILD,
    val outdoorSessionHours: Int = 1,
) {
    val outdoorPrefs: OutdoorPrefs get() = OutdoorPrefs(outdoorFactors, outdoorComfort, outdoorSessionHours)
}

/** App-wide preferences. Local only, like the profile. */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putString("waterMode", next.waterMode.name)
            .putInt("fixedWaterMl", next.fixedWaterMl)
            .putBoolean("weatherUseDevice", next.weatherUseDevice)
            .putString("weatherPlaceName", next.weatherPlaceName)
            .putString("weatherLat", next.weatherLat?.toString())
            .putString("weatherLon", next.weatherLon?.toString())
            .putString("outdoorFactors", next.outdoorFactors.joinToString(",") { it.name })
            .putString("outdoorComfort", next.outdoorComfort.name)
            .putInt("outdoorSessionHours", next.outdoorSessionHours)
            .apply()
        _settings.value = next
    }

    private fun read() = AppSettings(
        waterMode = prefs.getString("waterMode", null)
            ?.let { s -> WaterMode.entries.firstOrNull { it.name == s } } ?: WaterMode.SMART,
        fixedWaterMl = prefs.getInt("fixedWaterMl", 2500),
        weatherUseDevice = prefs.getBoolean("weatherUseDevice", true),
        weatherPlaceName = prefs.getString("weatherPlaceName", null),
        weatherLat = prefs.getString("weatherLat", null)?.toDoubleOrNull(),
        weatherLon = prefs.getString("weatherLon", null)?.toDoubleOrNull(),
        outdoorFactors = prefs.getString("outdoorFactors", null)
            ?.split(",")?.mapNotNull { n -> WeatherFactor.entries.firstOrNull { it.name == n } }?.toSet()
            ?: WeatherFactor.entries.toSet(),
        outdoorComfort = prefs.getString("outdoorComfort", null)
            ?.let { n -> Comfort.entries.firstOrNull { it.name == n } } ?: Comfort.MILD,
        outdoorSessionHours = prefs.getInt("outdoorSessionHours", 1),
    )
}
