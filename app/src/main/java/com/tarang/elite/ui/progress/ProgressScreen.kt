package com.tarang.elite.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tarang.elite.ui.theme.Fern
import com.tarang.elite.ui.theme.Gold
import com.tarang.elite.ui.theme.Clay
import kotlin.math.cos
import kotlin.math.sin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.db.BodyMetricEntity
import com.tarang.elite.data.db.CheckInEntity
import com.tarang.elite.data.db.DailyHealthEntity
import com.tarang.elite.data.db.SyncedActivityEntity
import com.tarang.elite.data.db.WorkoutLogEntity
import com.tarang.elite.data.repo.HealthRepository
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.R
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.LineChart
import com.tarang.elite.ui.components.Sparkline
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.components.scoreColor
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.Violet
import com.tarang.elite.data.content.dayName
import com.tarang.elite.data.db.ScheduleDayEntity
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.ui.components.ScreenHeader
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.health.WorkoutDetailSheet
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Timeline
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ProgressUiState(
    val metrics: List<BodyMetricEntity> = emptyList(),
    val workoutLogs: List<WorkoutLogEntity> = emptyList(),
    val healthDays: List<DailyHealthEntity> = emptyList(),
    val activities: List<SyncedActivityEntity> = emptyList(),
    val checkIns: List<CheckInEntity> = emptyList(),
    val trainingLog: List<TrainingEntry> = emptyList(),
    val priorityDay: ScheduleDayEntity? = null,
)

class ProgressViewModel(
    private val tracking: TrackingRepository,
    health: HealthRepository,
    programme: ProgrammeRepository,
    private val profile: com.tarang.elite.data.profile.ProfileRepository,
) : ViewModel() {

    val uiState: StateFlow<ProgressUiState> = combine(
        tracking.bodyMetrics(),
        tracking.workoutLogs(),
        health.lastDays(14),
        health.recentActivities(),
        combine(tracking.recentCheckIns(14), programme.schedule()) { c, s -> c to s },
    ) { metrics, logs, days, activities, (checkIns, schedule) ->
        ProgressUiState(
            metrics = metrics,
            workoutLogs = logs,
            healthDays = days,
            activities = activities,
            checkIns = checkIns,
            trainingLog = TrainingLog.build(logs, activities),
            priorityDay = schedule.firstOrNull { it.priority },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    fun addMetric(weightKg: Double, bodyFatPct: Double, muscleKg: Double) {
        viewModelScope.launch { tracking.addBodyMetric(weightKg, bodyFatPct, muscleKg) }
        profile.save(profile.profile.value.copy(weightKg = weightKg, weightUpdatedAt = System.currentTimeMillis()))
    }
}

@Composable
fun ProgressScreen() {
    val viewModel = appViewModel { app: TarangApp ->
        ProgressViewModel(app.container.tracking, app.container.healthRepo, app.container.programme, app.container.profile)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }
    var workoutSheet by remember { mutableStateOf<SyncedActivityEntity?>(null) }
    workoutSheet?.let { WorkoutDetailSheet(it.uid, it.title, onDismiss = { workoutSheet = null }) }

    if (showEdit) {
        BodyMetricDialog(
            latest = state.metrics.lastOrNull(),
            onDismiss = { showEdit = false },
            onSave = { w, bf, m ->
                viewModel.addMetric(w, bf, m)
                showEdit = false
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("Progress", subtitle = "Body, mind and every session in one place") }
        item {
            com.tarang.elite.ui.components.CompanionCard(
                "Three strong weeks of recomposition — you're trending ahead of your 12-week goal. Protect the fourth session each week and it keeps climbing."
            )
        }

        item { ElevationCard(state) }

        item {
            BodyCompositionCard(
                metrics = state.metrics,
                onEdit = { showEdit = true },
            )
        }

        if (state.metrics.size >= 2) {
            item {
                SectionCard(title = "Weight trend", icon = Icons.Rounded.Timeline, art = R.drawable.motif_progress) {
                    val m = state.metrics
                    val t0 = m.first().timestamp
                    val span = (m.last().timestamp - t0).toFloat().coerceAtLeast(1f)
                    val dayFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.UK)
                    fun label(ts: Long) = java.time.Instant.ofEpochMilli(ts)
                        .atZone(java.time.ZoneId.systemDefault()).format(dayFmt)
                    LineChart(
                        points = m.map { ((it.timestamp - t0) / span) to it.weightKg.toFloat() },
                        color = MaterialTheme.colorScheme.primary,
                        xLabels = listOf(label(t0), label(m.last().timestamp)),
                        yUnit = "Weight (kg)",
                    )
                }
            }
        }

        if (state.checkIns.isNotEmpty()) {
            item { MoodStrip(state.checkIns) }
        }

        item { CoachAssessment(state) }

        if (state.trainingLog.isNotEmpty()) {
            item { SectionLabel("Training log · tap a Garmin session for detail") }
            item { TrainingLogCard(state.trainingLog.take(20), onOpenGarmin = { workoutSheet = it }) }
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun BodyCompositionCard(
    metrics: List<BodyMetricEntity>,
    onEdit: () -> Unit,
) {
    // Repo returns ascending by time: first = baseline, last = latest.
    val first = metrics.firstOrNull()
    val latest = metrics.lastOrNull()

    SectionCard(title = "Body composition", icon = Icons.Rounded.MonitorWeight, art = R.drawable.motif_body) {
        if (latest == null) {
            Text(
                "Log your first reading — weight, body fat % and muscle mass from your scales.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(Modifier.fillMaxWidth()) {
                MetricColumn(
                    value = String.format(Locale.UK, "%.1f", latest.weightKg),
                    label = "Weight (kg)",
                    delta = first?.let { latest.weightKg - it.weightKg },
                    goodWhenDown = false,
                    modifier = Modifier.weight(1f),
                )
                MetricColumn(
                    value = String.format(Locale.UK, "%.1f%%", latest.bodyFatPct),
                    label = "Body fat",
                    delta = first?.let { latest.bodyFatPct - it.bodyFatPct },
                    goodWhenDown = true,
                    modifier = Modifier.weight(1f),
                )
                MetricColumn(
                    value = String.format(Locale.UK, "%.1f", latest.muscleKg),
                    label = "Muscle (kg)",
                    delta = first?.let { latest.muscleKg - it.muscleKg },
                    goodWhenDown = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text(if (latest == null) "Log first reading" else "Log new reading")
        }
    }
}

@Composable
private fun MetricColumn(
    value: String,
    label: String,
    delta: Double?,
    goodWhenDown: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (delta != null && kotlin.math.abs(delta) >= 0.05) {
            val improving = if (goodWhenDown) delta < 0 else delta > 0
            Text(
                String.format(Locale.UK, "%s%.1f", if (delta > 0) "↑ +" else "↓ ", delta),
                style = MaterialTheme.typography.labelSmall,
                color = if (improving) Emerald else MaterialTheme.colorScheme.error,
            )
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun MoodStrip(checkIns: List<CheckInEntity>) {
    SectionCard(title = "Mood · last 14 days", icon = Icons.Rounded.Mood, accent = Violet, art = R.drawable.motif_mood) {
        // recent first from the DAO → reverse for left-to-right time.
        val ordered = checkIns.reversed()
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            ordered.forEach { c ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val colour = scoreColor((c.mood - 1) / 4f)
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = colour,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((14 + c.mood * 7).dp),
                    ) {}
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val avgMood = checkIns.map { it.mood }.average()
        val avgStress = checkIns.map { it.stress }.average()
        Text(
            String.format(
                Locale.UK,
                "Average mood %.1f/5 • average stress %.1f/10",
                avgMood,
                avgStress,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun CoachAssessment(state: ProgressUiState) {
    val first = state.metrics.firstOrNull()
    val latest = state.metrics.lastOrNull()
    // Distinct training days in the last fortnight — logged sessions and Garmin-only days alike.
    val cutoff = LocalDate.now().minusDays(14)
    val workoutsLast14 = state.trainingLog.map { it.date }.distinct().count { it.isAfter(cutoff) }
    val avgSleep = state.healthDays.mapNotNull { it.sleepMinutes }.takeIf { it.isNotEmpty() }?.average()

    SectionCard(title = "Coach's assessment", icon = Icons.Rounded.Insights, art = R.drawable.motif_coach) {
        AssessmentBlock(
            heading = "What's working",
            body = buildString {
                if (first != null && latest != null && first !== latest) {
                    val fatDelta = latest.bodyFatPct - first.bodyFatPct
                    val muscleDelta = latest.muscleKg - first.muscleKg
                    if (fatDelta < 0 || muscleDelta > 0) {
                        append(
                            String.format(
                                Locale.UK,
                                "Body fat %s%.1f%% and muscle %s%.1f kg since your first log. The recomposition is happening — keep this trajectory.",
                                if (fatDelta <= 0) "down " else "up +",
                                kotlin.math.abs(fatDelta),
                                if (muscleDelta >= 0) "up +" else "down ",
                                kotlin.math.abs(muscleDelta),
                            ),
                        )
                    } else {
                        append("You're logging consistently — that honesty is the foundation everything else builds on.")
                    }
                } else {
                    append("You've started. Most people never do. Log workouts and readings and this section sharpens up.")
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        AssessmentBlock(
            heading = "Focus areas",
            body = buildString {
                state.priorityDay?.let {
                    append("${dayName(it.dayOfWeek)} ${it.title.lowercase(Locale.UK)} stays the priority — protect it. ")
                }
                append(
                    if (workoutsLast14 >= 8) "Training is consistent: $workoutsLast14 active days in the last 14."
                    else "Aim for at least 4 sessions a week ($workoutsLast14 active days in the last 14).",
                )
                if (avgSleep != null && avgSleep < 420) {
                    append(
                        String.format(
                            Locale.UK,
                            " Sleep is averaging %.1f h — muscle is built in bed, so protect it.",
                            avgSleep / 60,
                        ),
                    )
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        AssessmentBlock(
            heading = "12-week projection",
            body = "At this rate: visible arm definition, stronger legs, flatter stomach. " +
                "Hit 130 g protein minimum daily and the mirror does the talking. Stay consistent.",
        )
    }
}

@Composable
private fun AssessmentBlock(heading: String, body: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                heading,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun BodyMetricDialog(
    latest: BodyMetricEntity?,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Double) -> Unit,
) {
    var weight by rememberSaveable {
        mutableStateOf(latest?.weightKg?.toString() ?: "")
    }
    var bodyFat by rememberSaveable {
        mutableStateOf(latest?.bodyFatPct?.toString() ?: "")
    }
    var muscle by rememberSaveable {
        mutableStateOf(latest?.muscleKg?.toString() ?: "")
    }
    val valid = weight.toDoubleOrNull() != null &&
        bodyFat.toDoubleOrNull() != null &&
        muscle.toDoubleOrNull() != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log body reading") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = bodyFat,
                    onValueChange = { bodyFat = it },
                    label = { Text("Body fat (%)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = muscle,
                    onValueChange = { muscle = it },
                    label = { Text("Muscle mass (kg)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    onSave(
                        weight.toDouble(),
                        bodyFat.toDouble(),
                        muscle.toDouble(),
                    )
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/* ---------------------------------------------------------------------- */

/* ---------- Elevation: six pillars, one figure ---------- */

private fun pctOf(v: Double, max: Double): Int = (v / max * 100.0).coerceIn(0.0, 100.0).toInt()

private fun pillarScores(state: ProgressUiState): List<Pair<String, Int>> {
    val days = state.healthDays
    val steps = days.mapNotNull { it.steps }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
    val sleep = days.mapNotNull { it.sleepMinutes }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
    val mood = state.checkIns.map { it.mood }.takeIf { it.isNotEmpty() }?.average() ?: 3.0
    val energy = state.checkIns.map { it.energy }.takeIf { it.isNotEmpty() }?.average() ?: 5.0
    val stress = state.checkIns.map { it.stress }.takeIf { it.isNotEmpty() }?.average() ?: 5.0
    val train = pctOf(state.trainingLog.size.toDouble(), 12.0)
    val move = pctOf(steps, 11000.0)
    val sleepS = pctOf(sleep, 450.0)
    val mind = pctOf(mood - 1.0, 4.0)
    val recover = pctOf((energy + (10.0 - stress)) / 2.0, 10.0)
    // Fuel isn't tracked on Progress yet — a conservative stand-in from the measured pillars.
    val fuel = listOf(move, sleepS, train).average().toInt()
    return listOf(
        "Train" to train, "Fuel" to fuel, "Mind" to mind,
        "Recover" to recover, "Sleep" to sleepS, "Move" to move,
    )
}

private fun bandColor(v: Int): Color = when {
    v >= 80 -> Fern
    v >= 65 -> Gold
    else -> Clay
}

@Composable
private fun ElevationCard(state: ProgressUiState) {
    val pillars = pillarScores(state)
    val elevation = if (pillars.isNotEmpty()) pillars.map { it.second }.average().toInt() else 0
    SectionCard(title = "Everything, elevated", icon = Icons.Rounded.Insights) {
        Text(
            "Six pillars, one you — where you're strong, and where to lean in.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = (size.minDimension / 2f) * 0.84f
                val minR = maxR * 0.16f
                val n = pillars.size
                for (i in 0 until n) {
                    val ang = Math.toRadians(-90.0 + i * 360.0 / n)
                    drawLine(
                        Color.White.copy(alpha = 0.10f),
                        Offset(cx, cy),
                        Offset(cx + (maxR * cos(ang)).toFloat(), cy + (maxR * sin(ang)).toFloat()),
                        1.5f,
                    )
                }
                val pts = pillars.mapIndexed { i, p ->
                    val ang = Math.toRadians(-90.0 + i * 360.0 / n)
                    val r = minR + (p.second / 100f) * (maxR - minR)
                    Offset(cx + (r * cos(ang)).toFloat(), cy + (r * sin(ang)).toFloat())
                }
                val path = Path()
                pts.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
                path.close()
                drawPath(path, Gold.copy(alpha = 0.20f))
                drawPath(path, Gold, style = Stroke(width = 2.dp.toPx()))
                pts.forEachIndexed { i, o -> drawCircle(bandColor(pillars[i].second), 3.5.dp.toPx(), o) }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$elevation",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "ELEVATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.5.sp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        pillars.sortedByDescending { it.second }.forEach { (label, v) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(72.dp),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(v / 100f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(bandColor(v)),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "$v",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
