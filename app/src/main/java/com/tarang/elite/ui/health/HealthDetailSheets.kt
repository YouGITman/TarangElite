package com.tarang.elite.ui.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.data.db.DailyHealthEntity
import com.tarang.elite.data.health.HrSample
import com.tarang.elite.data.health.SleepDetail
import com.tarang.elite.data.health.SleepStage
import com.tarang.elite.data.health.WorkoutDetail
import com.tarang.elite.data.health.sourceName
import com.tarang.elite.ui.components.BarChart
import com.tarang.elite.ui.components.shortDate
import com.tarang.elite.ui.components.dayAxisLabels
import com.tarang.elite.ui.components.Hypnogram
import com.tarang.elite.ui.components.LineChart
import com.tarang.elite.ui.components.stageColor
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.ScoreMid
import com.tarang.elite.ui.theme.Violet
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class Metric { STEPS, SLEEP, HEART }

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.UK)
private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)
private fun Instant.local() = atZone(ZoneId.systemDefault())
private fun hm(minutes: Long) = "${minutes / 60}h ${minutes % 60}m"

/* ---------------------------------------------------------------------- */
/* Steps / sleep / heart                                                   */
/* ---------------------------------------------------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricDetailSheet(metric: Metric, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as TarangApp
    val details = app.container.healthDetails
    val history by app.container.healthRepo.lastDays(14).collectAsStateWithLifecycle(emptyList())
    var date by remember { mutableStateOf(LocalDate.now()) }
    var reload by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        reload++
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (metric) { Metric.STEPS -> "Steps"; Metric.SLEEP -> "Sleep"; Metric.HEART -> "Heart & HRV" },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { date = date.minusDays(1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                }
                Text(if (date == LocalDate.now()) "Today" else date.format(dayFmt), style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = { date = date.plusDays(1) }, enabled = date < LocalDate.now()) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                }
            }
            val ordered = history.sortedBy { it.date }
            when (metric) {
                Metric.STEPS -> {
                    val hourly by produceState<List<Long>?>(null, date, reload) { value = details.hourlySteps(date) }
                    StepsContent(hourly, ordered, date)
                }
                Metric.SLEEP -> {
                    val sleep by produceState<Result<SleepDetail?>?>(null, date, reload) { value = Result.success(details.sleep(date)) }
                    SleepContent(sleep, ordered)
                }
                Metric.HEART -> {
                    val hr by produceState<List<HrSample>?>(null, date, reload) { value = details.heartRateForDay(date) }
                    val hrv by produceState<List<Pair<Instant, Double>>?>(null, date, reload) { value = details.hrvNight(date) }
                    HeartContent(hr, hrv, ordered, date) {
                        permissionLauncher.launch(app.container.healthConnect.permissionsToRequest)
                    }
                }
            }
            Text(
                "Read live from Health Connect (synced by Garmin Connect).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun BigStat(value: String, label: String, colour: Color) {
    Column {
        Text(value, style = MaterialTheme.typography.displaySmall, color = colour)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Caption(text: String) {
    Text(text.uppercase(Locale.UK), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StepsContent(hourly: List<Long>?, history: List<DailyHealthEntity>, date: LocalDate) {
    if (hourly == null) return Loading()
    val total = hourly.sum()
    BigStat(String.format(Locale.UK, "%,d", total), "steps", Emerald)
    Caption("By hour")
    BarChart(
        values = hourly.map { it.toFloat() },
        color = Emerald,
        axisLabels = (0 until 24).map { if (it % 6 == 0) String.format(Locale.UK, "%02d", it) else "" },
        yUnit = "Steps per hour",
    )
    if (total > 0) {
        val peak = hourly.indices.maxBy { hourly[it] }
        val activeHours = hourly.count { it >= 250 }
        val walkedFrom = hourly.indexOfFirst { it > 0 }
        val walkedTo = hourly.indexOfLast { it > 0 }
        Text(
            "Busiest hour ${String.format(Locale.UK, "%02d:00", peak)} (${String.format(Locale.UK, "%,d", hourly[peak])} steps). " +
                "$activeHours active hours (250+ steps). Moving from ${String.format(Locale.UK, "%02d:00", walkedFrom)} " +
                "to ${String.format(Locale.UK, "%02d:59", walkedTo)}.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    val days = history.filter { !LocalDate.parse(it.date).isAfter(date) }.takeLast(14)
    if (days.size >= 2) {
        Caption("Last ${days.size} days · line = 10,000")
        BarChart(
            values = days.map { (it.steps ?: 0L).toFloat() },
            color = Emerald,
            highlightIndex = days.indexOfFirst { it.date == date.toString() }.takeIf { it >= 0 },
            targetLine = 10_000f,
            axisLabels = dayAxisLabels(days.map { it.date }),
            yUnit = "Steps per day",
        )
        val avg = days.mapNotNull { it.steps }.average()
        if (!avg.isNaN()) Text(String.format(Locale.UK, "Average %,d a day", avg.roundToInt()), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SleepContent(result: Result<SleepDetail?>?, history: List<DailyHealthEntity>) {
    if (result == null) return Loading()
    val sleep = result.getOrNull()
    if (sleep == null) {
        Text("No sleep recorded for this night.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        val asleep = sleep.totalMinutes - sleep.minutesIn(SleepStage.AWAKE)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            BigStat(hm(asleep), "asleep", Violet)
            Column {
                Text("${sleep.start.local().format(timeFmt)} → ${sleep.end.local().format(timeFmt)}", style = MaterialTheme.typography.titleMedium)
                Text("${hm(sleep.totalMinutes)} in bed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (sleep.stages.isNotEmpty()) {
            Caption("Stages through the night")
            Hypnogram(sleep.stages, sleep.start, sleep.end)
            listOf(SleepStage.DEEP, SleepStage.REM, SleepStage.LIGHT, SleepStage.AWAKE).forEach { s ->
                val mins = sleep.minutesIn(s)
                val pct = if (sleep.totalMinutes > 0) (mins * 100 / sleep.totalMinutes) else 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = stageColor(s), modifier = Modifier.size(10.dp)) {}
                    Spacer(Modifier.width(8.dp))
                    Text(s.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("${hm(mins)} · $pct%", style = MaterialTheme.typography.bodyMedium)
                }
            }
            val restorative = sleep.minutesIn(SleepStage.DEEP) + sleep.minutesIn(SleepStage.REM)
            Text(
                "Deep + REM: ${hm(restorative)}. Adults typically get roughly 13–23% deep and 20–25% REM.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text("Garmin didn't share sleep stages for this night.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Source: ${sourceName(sleep.source)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val nights = history.filter { it.sleepMinutes != null }.takeLast(14)
    if (nights.size >= 2) {
        Caption("Last ${nights.size} nights · line = 8 h")
        BarChart(
            values = nights.map { (it.sleepMinutes ?: 0) / 60f },
            color = Violet,
            targetLine = 8f,
            axisLabels = dayAxisLabels(nights.map { it.date }),
            yUnit = "Hours asleep",
        )
    }
}

@Composable
private fun HeartContent(
    hr: List<HrSample>?,
    hrv: List<Pair<Instant, Double>>?,
    history: List<DailyHealthEntity>,
    date: LocalDate,
    onGrant: () -> Unit,
) {
    val day = history.firstOrNull { it.date == date.toString() }
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        BigStat(day?.restingHr?.toString() ?: "—", "resting bpm", Rose)
        val avgHrv = hrv?.takeIf { it.isNotEmpty() }?.map { it.second }?.average()
        BigStat(avgHrv?.roundToInt()?.toString() ?: "—", "HRV overnight (ms)", Cyan)
    }
    Caption("Heart rate through the day")
    when {
        hr == null -> Loading()
        hr.isEmpty() -> {
            Text(
                "No heart-rate samples. If you haven't allowed heart-rate access, grant it here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onGrant) { Text("Allow heart-rate detail") }
        }
        else -> {
            val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val dayMs = 24 * 3600_000f
            LineChart(
                hr.map { ((it.time.toEpochMilli() - start) / dayMs) to it.bpm.toFloat() },
                Rose,
                xLabels = listOf("00:00", "06:00", "12:00", "18:00", "24:00"),
                yUnit = "Heart rate (bpm)",
            )
            Text(
                "Lowest ${hr.minOf { it.bpm }} · highest ${hr.maxOf { it.bpm }} bpm · ${hr.size} readings",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    val rhr = history.filter { it.restingHr != null }.takeLast(14)
    if (rhr.size >= 2) {
        Caption("Resting heart rate · last ${rhr.size} days")
        LineChart(
            rhr.mapIndexed { i, d -> (i / (rhr.size - 1f)) to d.restingHr!!.toFloat() },
            Rose,
            xLabels = listOf(shortDate(rhr.first().date), shortDate(rhr.last().date)),
            yUnit = "Resting HR (bpm)",
        )
        Text("Lower is generally better; a rise of 5+ bpm can mean you're under-recovered or getting ill.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val hrvDays = history.filter { it.hrvMs != null }.takeLast(14)
    if (hrvDays.size >= 2) {
        Caption("HRV · last ${hrvDays.size} days")
        LineChart(
            hrvDays.mapIndexed { i, d -> (i / (hrvDays.size - 1f)) to d.hrvMs!!.toFloat() },
            Cyan,
            xLabels = listOf(shortDate(hrvDays.first().date), shortDate(hrvDays.last().date)),
            yUnit = "HRV (ms)",
        )
        Text("Compare with your own baseline, not other people's. A sustained drop is a recovery warning.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else if (hrv != null && hrv.isEmpty()) {
        Text(
            "No HRV in Health Connect. Garmin may not share HRV with Health Connect from your watch; it stays in Garmin Connect.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/* ---------------------------------------------------------------------- */
/* Workout                                                                 */
/* ---------------------------------------------------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailSheet(uid: String, fallbackTitle: String, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as TarangApp
    val profile by app.container.profile.profile.collectAsStateWithLifecycle()
    var reload by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        reload++
    }
    val detail by produceState<Result<WorkoutDetail?>?>(null, uid, reload) {
        value = Result.success(app.container.healthDetails.workout(uid))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val r = detail
            if (r == null) {
                Text(fallbackTitle, style = MaterialTheme.typography.headlineSmall)
                Loading()
                return@Column
            }
            val w = r.getOrNull()
            if (w == null) {
                Text(fallbackTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "This session isn't in Health Connect any more (it may have been edited or removed in Garmin Connect).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            val minutes = Duration.between(w.start, w.end).toMinutes()
            Text(w.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${w.start.local().format(DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.UK))}–${w.end.local().format(timeFmt)} · ${sourceName(w.source)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val stats = buildList {
                add("Duration" to hm(minutes))
                w.avgHr?.let { add("Avg HR" to "$it bpm") }
                w.maxHr?.let { add("Max HR" to "$it bpm") }
                w.kcal?.let { add("Calories" to "${it.roundToInt()} kcal") }
                w.distanceKm?.let { add("Distance" to String.format(Locale.UK, "%.2f km", it)) }
                w.steps?.takeIf { it > 0 }?.let { add("Steps" to String.format(Locale.UK, "%,d", it)) }
                if (w.laps > 0) add("Laps" to "${w.laps}")
            }
            stats.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, value) ->
                        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text(value, style = MaterialTheme.typography.titleSmall)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (w.heartRate.size >= 2) {
                Caption("Heart rate")
                val start = w.start.toEpochMilli()
                val span = (w.end.toEpochMilli() - start).toFloat().coerceAtLeast(1f)
                val mins = (span / 60_000f).roundToInt()
                LineChart(
                    w.heartRate.map { ((it.time.toEpochMilli() - start) / span) to it.bpm.toFloat() },
                    Rose,
                    xLabels = listOf("0 min", "${mins / 2} min", "$mins min"),
                    yUnit = "Heart rate (bpm)",
                )
                HeartZones(w.heartRate, w.end, profile.age())
            } else if (!w.hrPermission) {
                OutlinedButton(onClick = { permissionLauncher.launch(app.container.healthConnect.permissionsToRequest) }) {
                    Text("Allow heart-rate detail")
                }
            } else {
                Text("No heart-rate samples recorded for this session.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            w.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/** Time in zones using % of estimated max HR (220 − age). */
@Composable
private fun HeartZones(samples: List<HrSample>, end: Instant, age: Int?) {
    val maxHr = 220 - (age ?: 40)
    val bounds = listOf(0.5, 0.6, 0.7, 0.8, 0.9)
    val names = listOf("Z1 Warm-up", "Z2 Easy", "Z3 Aerobic", "Z4 Threshold", "Z5 Max")
    val colours = listOf(Color(0xFF94A3B8), Cyan, Emerald, ScoreMid, Rose)
    val secs = LongArray(5)
    samples.forEachIndexed { i, s ->
        val next = samples.getOrNull(i + 1)?.time ?: end
        val dt = Duration.between(s.time, next).seconds.coerceIn(0, 120)
        val pct = s.bpm.toDouble() / maxHr
        val zone = bounds.indexOfLast { pct >= it }
        if (zone >= 0) secs[zone] += dt
    }
    val total = secs.sum().coerceAtLeast(1)
    Caption("Time in zones · max HR ≈ $maxHr${if (age == null) " (add your date of birth)" else ""}")
    names.indices.reversed().forEach { z ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(names[z], style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(110.dp))
            Box(Modifier.weight(1f).height(10.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = colours[z],
                    modifier = Modifier.fillMaxWidth((secs[z].toFloat() / total).coerceIn(0.01f, 1f)).height(10.dp),
                ) {}
            }
            Text(" ${secs[z] / 60} min", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp))
        }
    }
}
