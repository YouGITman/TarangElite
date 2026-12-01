package com.tarang.elite.ui.weather

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.settings.SettingsRepository
import com.tarang.elite.data.weather.Forecast
import com.tarang.elite.data.weather.HourWeather
import com.tarang.elite.data.weather.Place
import com.tarang.elite.data.weather.WeatherApi
import com.tarang.elite.data.settings.AppSettings
import com.tarang.elite.data.weather.Comfort
import com.tarang.elite.data.weather.OutdoorPrefs
import com.tarang.elite.data.weather.WeatherFactor
import com.tarang.elite.data.weather.bestOutdoorWindow
import com.tarang.elite.data.weather.isDaylight
import com.tarang.elite.data.weather.lastKnownPlace
import com.tarang.elite.data.weather.weatherLook
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.components.rememberFeedback
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class WeatherUi(
    val loading: Boolean = false,
    val forecast: Forecast? = null,
    val error: String? = null,
    val needsPlace: Boolean = false,
)

class WeatherViewModel(private val context: Context, private val settings: SettingsRepository) : ViewModel() {

    val prefs: StateFlow<AppSettings> = settings.settings

    fun toggleFactor(f: WeatherFactor) = settings.update {
        it.copy(outdoorFactors = if (f in it.outdoorFactors) it.outdoorFactors - f else it.outdoorFactors + f)
    }
    fun setComfort(c: Comfort) = settings.update { it.copy(outdoorComfort = c) }
    fun setSessionHours(h: Int) = settings.update { it.copy(outdoorSessionHours = h) }

    private val _state = MutableStateFlow(WeatherUi())
    val state: StateFlow<WeatherUi> = _state.asStateFlow()

    private fun savedPlace(): Place? {
        val s = settings.settings.value
        return if (s.weatherLat != null && s.weatherLon != null) Place(s.weatherPlaceName ?: "Saved place", s.weatherLat, s.weatherLon) else null
    }

    /** Refreshes at most every 30 minutes unless [force]d, to save battery and data. */
    fun refresh(force: Boolean = false) {
        val current = _state.value
        val fresh = current.forecast?.let { System.currentTimeMillis() - it.fetchedAt < 30 * 60_000 } == true
        if (!force && fresh) return
        val place = if (settings.settings.value.weatherUseDevice) lastKnownPlace(context) ?: savedPlace() else savedPlace()
        if (place == null) {
            _state.update { it.copy(needsPlace = true, loading = false) }
            return
        }
        _state.update { it.copy(loading = true, error = null, needsPlace = false) }
        viewModelScope.launch {
            runCatching { WeatherApi.forecast(place) }
                .onSuccess { (hours, sun) -> _state.update { WeatherUi(forecast = Forecast(place, hours, sun, System.currentTimeMillis())) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message ?: "Couldn't load the weather.") } }
        }
    }

    fun useDeviceLocation() {
        settings.update { it.copy(weatherUseDevice = true) }
        if (lastKnownPlace(context) == null) {
            _state.update { it.copy(error = "No location fix yet. Enter a town instead, or try again in a moment.") }
            if (savedPlace() == null) _state.update { it.copy(needsPlace = true) }
        }
        refresh(force = true)
    }

    fun setTown(query: String, onDone: (Boolean) -> Unit) {
        if (query.isBlank()) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val place = runCatching { WeatherApi.geocode(query) }.getOrNull()
            if (place == null) {
                _state.update { it.copy(loading = false, error = "Couldn't find \"$query\". Try a nearby town.") }
                onDone(false)
            } else {
                settings.update {
                    it.copy(weatherUseDevice = false, weatherPlaceName = place.name, weatherLat = place.lat, weatherLon = place.lon)
                }
                onDone(true)
                refresh(force = true)
            }
        }
    }
}

private val hourFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.UK)

@Composable
fun WeatherCard() {
    val viewModel = appViewModel(key = "weather") { app: TarangApp ->
        WeatherViewModel(app.applicationContext, app.container.settings)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appSettings by viewModel.prefs.collectAsStateWithLifecycle()
    val feedback = rememberFeedback()
    var showPlace by remember { mutableStateOf(false) }
    var showFactors by remember { mutableStateOf(false) }

    if (showFactors) {
        FactorsSheet(
            prefs = appSettings.outdoorPrefs,
            onToggle = { feedback.tap(); viewModel.toggleFactor(it) },
            onComfort = { feedback.tap(); viewModel.setComfort(it) },
            onSession = { feedback.tap(); viewModel.setSessionHours(it) },
            onDismiss = { showFactors = false },
        )
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.useDeviceLocation() else showPlace = true
    }

    LaunchedEffect(Unit) { viewModel.refresh() }

    if (showPlace) {
        PlaceDialog(
            onDismiss = { showPlace = false },
            onUseLocation = {
                showPlace = false
                permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            },
            onSearch = { q ->
                viewModel.setTown(q) { ok ->
                    if (ok) {
                        showPlace = false
                        feedback.success("Weather set for ${q.trim()}.")
                    }
                }
            },
            error = state.error,
        )
    }

    SectionCard(
        title = "Outdoor forecast",
        icon = Icons.Rounded.Cloud,
        accent = Cyan,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showPlace = true }) {
                    Text(
                        state.forecast?.place?.name ?: "Set place",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = {
                    feedback.tap()
                    viewModel.refresh(force = true)
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    ) {
        val forecast = state.forecast
        when {
            state.needsPlace && forecast == null -> {
                Text(
                    "Plan outdoor sessions around rain and temperature. Use your location or pick a town.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("My location")
                    }
                    OutlinedButton(onClick = { showPlace = true }) { Text("Enter a town") }
                }
            }
            forecast == null && state.loading -> Text("Checking the sky…", style = MaterialTheme.typography.bodySmall)
            forecast == null -> {
                Text(state.error ?: "No forecast yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { viewModel.refresh(force = true) }) { Text("Try again") }
            }
            else -> ForecastBody(forecast, appSettings.outdoorPrefs, onFactors = { showFactors = true })
        }
    }
}

@Composable
private fun ForecastBody(forecast: Forecast, prefs: OutdoorPrefs, onFactors: () -> Unit) {
    val now = LocalDateTime.now()
    val upcoming = forecast.hours.filter { !it.time.isBefore(now.withMinute(0).withSecond(0).withNano(0)) }.take(24)
    val current = upcoming.firstOrNull() ?: return
    val best = remember(forecast.fetchedAt, prefs) { bestOutdoorWindow(forecast.hours, forecast.sun, prefs, now) }
    val bestTimes = best?.hours?.map { it.time }?.toSet().orEmpty()
    val (emoji, label) = weatherLook(current.code, current.isDay)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${current.tempC.roundToInt()}°",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                "$label · feels ${current.feelsC.roundToInt()}° · ${current.rainPct}% rain",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Wind ${current.windKph.roundToInt()} km/h · UV ${current.uv.roundToInt()} (${uvWord(current.uv)})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // Daylight
    forecast.sun.firstOrNull { it.sunset.isAfter(now) }?.let { sun ->
        val mins = java.time.Duration.between(sun.sunrise, sun.sunset).toMinutes()
        val left = java.time.Duration.between(now, sun.sunset).toMinutes()
        Text(
            buildString {
                append("🌅 ${sun.sunrise.format(hourFmt)}  ·  🌇 ${sun.sunset.format(hourFmt)}  ·  ${mins / 60}h ${mins % 60}m daylight")
                if (now.isAfter(sun.sunrise) && left in 1..180) append("  ·  ${left / 60}h ${left % 60}m left")
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    // Best window + factors
    Surface(
        shape = MaterialTheme.shapes.small,
        color = Emerald.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (best != null) {
                    Text(
                        "Best window: ${best.start.format(hourFmt)}–${best.end.format(hourFmt)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Emerald,
                    )
                    if (best.reasons.isNotEmpty()) {
                        Text(best.reasons.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = Emerald)
                    }
                } else {
                    Text(
                        "No suitable window in the next 18 hours with these factors.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "Using: " + (prefs.factors.sortedBy { it.ordinal }.joinToString(", ") { it.label }.ifBlank { "no factors" }) +
                        " · ${prefs.sessionHours}h session",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            TextButton(onClick = onFactors) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Factors")
            }
        }
    }

    LazyRow(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(upcoming, key = { it.time.toString() }) { h ->
            HourCell(h, isBest = h.time in bestTimes, daylight = isDaylight(h.time, forecast.sun))
        }
    }
    Text(
        "Bars show chance of rain. Night hours are dimmed. Forecast by Open-Meteo.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

private fun uvWord(uv: Double) = when {
    uv < 3 -> "low"
    uv < 6 -> "moderate"
    uv < 8 -> "high"
    else -> "very high"
}

@Composable
private fun HourCell(h: HourWeather, isBest: Boolean, daylight: Boolean) {
    val (emoji, _) = weatherLook(h.code, h.isDay)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (daylight) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = if (isBest) BorderStroke(1.5.dp, Emerald) else null,
        modifier = Modifier.alpha(if (daylight || isBest) 1f else 0.6f),
    ) {
        Column(
            Modifier.width(60.dp).padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(h.time.format(hourFmt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(emoji, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 2.dp))
            Text("${h.tempC.roundToInt()}°", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .width(8.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((28f * h.rainPct.coerceIn(0, 100) / 100f).dp)
                        .background(Cyan),
                )
            }
            Text("${h.rainPct}%", style = MaterialTheme.typography.labelSmall, color = Cyan, modifier = Modifier.padding(top = 2.dp))
            Text("💨 ${h.windKph.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (daylight) {
                Text(
                    "UV ${h.uv.roundToInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (h.uv >= 6) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FactorsSheet(
    prefs: OutdoorPrefs,
    onToggle: (WeatherFactor) -> Unit,
    onComfort: (Comfort) -> Unit,
    onSession: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("What matters for your best window?", style = MaterialTheme.typography.titleLarge)
            Text(
                "Switch factors on or off. The best window updates straight away.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherFactor.entries.forEach { f ->
                    FilterChip(selected = f in prefs.factors, onClick = { onToggle(f) }, label = { Text(f.label) })
                }
            }
            Text("Comfortable temperature (feels like)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Comfort.entries.forEach { c ->
                    FilterChip(selected = prefs.comfort == c, onClick = { onComfort(c) }, label = { Text(c.label) })
                }
            }
            Text("Session length", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "1 hour", 2 to "2 hours", 3 to "3 hours").forEach { (h, l) ->
                    FilterChip(selected = prefs.sessionHours == h, onClick = { onSession(h) }, label = { Text(l) })
                }
            }
            Text(
                "Rain weighs chance and amount. Wind counts above 12 km/h. UV counts from 3 upwards. " +
                    "Daylight only keeps the whole session between sunrise and sunset. Thunder is always avoided.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun PlaceDialog(onDismiss: () -> Unit, onUseLocation: () -> Unit, onSearch: (String) -> Unit, error: String?) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weather location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onUseLocation, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use my location")
                }
                Text("Or enter a town or postcode area", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("e.g. Watford") },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = { onSearch(query) }, enabled = query.isNotBlank()) { Text("Search") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
