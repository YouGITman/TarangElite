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
import androidx.compose.material3.AlertDialog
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
import com.tarang.elite.data.weather.bestOutdoorHour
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
                .onSuccess { hours -> _state.update { WeatherUi(forecast = Forecast(place, hours, System.currentTimeMillis())) } }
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
    val feedback = rememberFeedback()
    var showPlace by remember { mutableStateOf(false) }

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
            else -> ForecastBody(forecast)
        }
    }
}

@Composable
private fun ForecastBody(forecast: Forecast) {
    val now = LocalDateTime.now()
    val upcoming = forecast.hours.filter { !it.time.isBefore(now.withMinute(0).withSecond(0).withNano(0)) }.take(24)
    val current = upcoming.firstOrNull() ?: return
    val best = bestOutdoorHour(forecast.hours, now)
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
                "$label · feels ${current.feelsC.roundToInt()}° · ${current.rainPct}% rain · ${current.windKph.roundToInt()} km/h",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (best != null) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = Emerald.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        ) {
            Text(
                "Best window outdoors: ${best.time.format(hourFmt)}–${best.time.plusHours(1).format(hourFmt)} · " +
                    "${best.feelsC.roundToInt()}° feels, ${best.rainPct}% rain" +
                    if (best.uv >= 6) " · high UV" else "",
                style = MaterialTheme.typography.labelLarge,
                color = Emerald,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }

    LazyRow(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(upcoming, key = { it.time.toString() }) { h ->
            HourCell(h, isBest = h.time == best?.time)
        }
    }
    Text(
        "Bars show chance of rain. Forecast by Open-Meteo.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun HourCell(h: HourWeather, isBest: Boolean) {
    val (emoji, _) = weatherLook(h.code, h.isDay)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (isBest) BorderStroke(1.5.dp, Emerald) else null,
    ) {
        Column(
            Modifier.width(58.dp).padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(h.time.format(hourFmt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(emoji, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 2.dp))
            Text("${h.tempC.roundToInt()}°", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            // Rain chance bar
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
            Text("${h.windKph.roundToInt()} km/h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
