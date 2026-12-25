package com.tarang.elite.ui.today

import com.tarang.elite.ui.components.QuickTilesGrid
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.tarang.elite.domain.StreakInfo
import com.tarang.elite.domain.WaterTarget
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.data.db.NiggleEntity
import androidx.compose.ui.platform.LocalContext
import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.Place
import com.tarang.elite.data.content.dayKind
import com.tarang.elite.data.content.place
import com.tarang.elite.data.db.SyncedActivityEntity
import com.tarang.elite.data.db.WorkoutWithExercises
import com.tarang.elite.data.db.orderedExercises
import com.tarang.elite.data.health.HcStatus
import com.tarang.elite.ui.components.BrandToggle
import com.tarang.elite.ui.health.Metric
import com.tarang.elite.ui.health.MetricDetailSheet
import com.tarang.elite.ui.health.WorkoutDetailSheet
import com.tarang.elite.ui.components.IconTile
import com.tarang.elite.ui.components.ProgressRing
import com.tarang.elite.R
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.components.StatChip
import com.tarang.elite.ui.components.Praise
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.weather.WeatherCard
import com.tarang.elite.ui.components.rememberFeedback
import com.tarang.elite.ui.components.kindColor
import com.tarang.elite.ui.components.kindIcon
import com.tarang.elite.ui.components.placeColor
import com.tarang.elite.ui.components.pulse
import com.tarang.elite.ui.components.scoreColor
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.Violet
import com.tarang.elite.ui.theme.Fern
import com.tarang.elite.ui.theme.Gold
import com.tarang.elite.ui.theme.Ink
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    onOpenWorkout: (String) -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel = appViewModel { app: TarangApp ->
        TodayViewModel(
            app.container.tracking,
            app.container.healthRepo,
            app.container.programme,
            app.container.profile,
            app.container.settings,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hcState by viewModel.hcState.collectAsStateWithLifecycle()
    var showCheckIn by remember { mutableStateOf(false) }
    val feedback = rememberFeedback()
    var metricSheet by remember { mutableStateOf<Metric?>(null) }
    var workoutSheet by remember { mutableStateOf<SyncedActivityEntity?>(null) }
    metricSheet?.let { MetricDetailSheet(it, onDismiss = { metricSheet = null }) }
    workoutSheet?.let { WorkoutDetailSheet(it.uid, it.title, onDismiss = { workoutSheet = null }) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) { viewModel.onHcPermissionResult() }

    if (showCheckIn) {
        CheckInSheet(
            onDismiss = { showCheckIn = false },
            onSave = { mood, energy, stress, note ->
                viewModel.saveCheckIn(mood, energy, stress, note)
                feedback.success(Praise.checkIn.random())
            },
        )
    }

    val suggestedGear = suggestGear(state.recovery?.score)
    var gearOverride by rememberSaveable { mutableStateOf<String?>(null) }
    val gear = gearOverride?.let { runCatching { Gear.valueOf(it) }.getOrNull() } ?: suggestedGear

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Header(state, onOpenReminders, onOpenSettings) }
        item { GearSection(state, gear) { gearOverride = it.name } }
        item { com.tarang.elite.ui.components.GearHero(gear.name.lowercase()) }
        item { DayArc(state) }
        item { com.tarang.elite.ui.components.DoorwayTilesGrid() }
        if (state.loaded && !state.profile.isComplete) {
            item {
                Surface(
                    onClick = onOpenProfile,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Set up your profile", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "Date of birth, height and weight calibrate your calories, protein and goals. Takes a minute.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { RecoveryCard(state, onCheckIn = { showCheckIn = true }, onOpenMetric = { metricSheet = it }) }
        item {
            SessionCard(
                state = state,
                onOpenWorkout = onOpenWorkout,
                onMarkAttended = {
                    state.session?.day?.let(viewModel::markClassAttended)
                    feedback.success(Praise.classDone.random())
                },
                onOpenPlan = onOpenPlan,
                onOpenActivity = { workoutSheet = it },
            )
        }
        item {
            GarminSection(
                state = state,
                hcState = hcState,
                onConnect = { permissionLauncher.launch(viewModel.permissionsToRequest()) },
                onSync = viewModel::syncNow,
                onOpenMetric = { metricSheet = it },
            )
        }
        item { SectionLabel("Daily habits") }
        item { WeatherCard() }
        item {
            WaterCard(state.waterMl, state.waterTarget, onAdd = { amount ->
                viewModel.addWater(amount)
                val before = state.waterMl
                when {
                    amount < 0 -> feedback.tap()
                    before < state.waterTarget.ml && before + amount >= state.waterTarget.ml ->
                        feedback.milestone(Praise.waterGoal.random())
                    else -> feedback.success(Praise.water.random())
                }
            })
        }
        item {
            MeditationRow(
                morningDone = state.meditation?.morning == true,
                eveningDone = state.meditation?.evening == true,
                onMorning = {
                    val wasDone = state.meditation?.morning == true
                    viewModel.toggleMorningMeditation(wasDone)
                    if (!wasDone) feedback.success(Praise.meditation.random()) else feedback.tap()
                },
                onEvening = {
                    val wasDone = state.meditation?.evening == true
                    viewModel.toggleEveningMeditation(wasDone)
                    if (!wasDone) feedback.success(Praise.meditation.random()) else feedback.tap()
                },
                onBreathe = onOpenBreathing,
            )
        }
        if (state.fireMessage.isNotBlank()) {
            item { FireCard(state.fireMessage) }
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun Header(state: TodayUiState, onOpenReminders: () -> Unit, onOpenSettings: () -> Unit) {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    var showStreak by remember { mutableStateOf(false) }
    if (showStreak) StreakDialog(state.streak, onDismiss = { showStreak = false })

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                state.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)).uppercase(Locale.UK),
                style = MaterialTheme.typography.labelMedium,
                color = Gold,
                letterSpacing = 1.5.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                state.profile.firstName.ifBlank { null }?.let { "$greeting, $it" } ?: greeting,
                style = MaterialTheme.typography.headlineLarge,
            )
        }
        IconButton(onClick = onOpenReminders) {
            Icon(
                Icons.Rounded.NotificationsNone,
                contentDescription = "Reminders",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            onClick = { showStreak = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(20.dp)
                        .then(if (state.streak.activeToday) Modifier else Modifier.pulse()),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "${state.streak.count}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { contentDescription = "${state.streak.count} day streak. Tap for details." },
                )
            }
        }
    }
}

@Composable
private fun StreakDialog(streak: StreakInfo, onDismiss: () -> Unit) {
    val days = "${streak.count} day${if (streak.count == 1) "" else "s"}"
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("$days active streak") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (streak.activeToday) "Today already counts. Nice work."
                    else "Today doesn't count yet. Any one of the below keeps the streak going.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (streak.activeToday) Emerald else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "A day counts when you do any of these:\n• a morning check-in\n• log a workout in the app\n• Garmin records a session",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Rest days are built in: one missed day is forgiven. Two missed days in a row resets it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } },
    )
}

/* ---------------------------------------------------------------------- */

@Composable
private fun RecoveryCard(state: TodayUiState, onCheckIn: () -> Unit, onOpenMetric: (Metric) -> Unit) {
    SectionCard(art = R.drawable.motif_recovery) {
        val recovery = state.recovery
        if (recovery == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(progress = 0f, modifier = Modifier.size(104.dp), stroke = 10.dp) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Recovery score", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "A ten-second check-in tells you how hard to push today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onCheckIn) { Text("Check in") }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(progress = recovery.score / 100f, modifier = Modifier.size(116.dp), stroke = 11.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${recovery.score}",
                            style = MaterialTheme.typography.displaySmall,
                            color = scoreColor(recovery.score / 100f),
                        )
                        Text(
                            recovery.label.uppercase(Locale.UK),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Recovery score", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        recovery.advice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recovery.components.forEach { c ->
                    Surface(
                        onClick = {
                            if (c.name != "How you feel") onOpenMetric(if (c.name == "Sleep") Metric.SLEEP else Metric.HEART)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${c.score}", style = MaterialTheme.typography.titleSmall, color = scoreColor(c.score / 100f))
                            Text(
                                c.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            val debt = state.sleepDebtMin
            if (debt != null && debt > 30) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Sleep debt this week: ${debt / 60}h ${debt % 60}m. An earlier night repays it fastest.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Violet,
                )
            }
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun SessionCard(
    state: TodayUiState,
    onOpenWorkout: (String) -> Unit,
    onMarkAttended: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenActivity: (SyncedActivityEntity) -> Unit,
) {
    val session = state.session
    if (session == null) {
        if (state.loaded) {
            SectionCard(title = "Today's session", art = R.drawable.motif_session) {
                Text("Setting up your plan…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    val day = session.day
    val kind = day.dayKind
    val accent = kindColor(kind)

    SectionCard(art = R.drawable.motif_session) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(kindIcon(kind), accent)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "TODAY · ${kind.label.uppercase(Locale.UK)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                Text(day.title, style = MaterialTheme.typography.titleLarge)
                if (kind != DayKind.REST) {
                    Text(
                        "${day.duration} · ${day.intensity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (day.priority) {
                Icon(Icons.Rounded.Star, contentDescription = "Priority", tint = MaterialTheme.colorScheme.primary)
            }
        }

        when (kind) {
            DayKind.WORKOUT -> WorkoutChoice(session, state.loggedToday, onOpenWorkout, onOpenPlan)
            DayKind.CLASS -> {
                Spacer(Modifier.height(14.dp))
                if (day.title in state.loggedToday) {
                    DoneLine("Attended. Consistency compounds.")
                } else {
                    Button(onClick = onMarkAttended, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Text(if (state.garminToday.isNotEmpty()) "Garmin saw it — mark attended" else "Mark attended")
                    }
                }
            }
            DayKind.REST -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Recovery is where growth happens. Walk, stretch, hydrate and get to bed on time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.garminToday.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            state.garminToday.forEach { a -> GarminLine(a, onClick = { onOpenActivity(a) }) }
        }
    }
}

@Composable
private fun WorkoutChoice(
    session: TodaySession,
    loggedToday: Set<String>,
    onOpenWorkout: (String) -> Unit,
    onOpenPlan: () -> Unit,
) {
    val day = session.day
    val available = buildList {
        if (session.home != null) add(Place.HOME)
        if (session.gym != null) add(Place.GYM)
    }
    if (available.isEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text(
            "No workout linked to this day yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onOpenPlan) { Text("Choose one in Train") }
        return
    }

    val defaultPlace = if (day.place in available) day.place else available.first()
    var chosen by rememberSaveable(day.dayOfWeek) { mutableStateOf(defaultPlace.name) }
    val place = Place.of(chosen).takeIf { it in available } ?: defaultPlace
    val workout: WorkoutWithExercises = (if (place == Place.HOME) session.home else session.gym)!!

    if (available.size > 1) {
        Spacer(Modifier.height(14.dp))
        BrandToggle(
            options = available.map { it.label },
            selectedIndex = available.indexOf(place),
            onSelect = { chosen = available[it].name },
        )
    }

    Spacer(Modifier.height(12.dp))
    val exercises = workout.orderedExercises()
    Text(workout.workout.name, style = MaterialTheme.typography.titleMedium, color = placeColor(place))
    if (workout.workout.goal.isNotBlank()) {
        Text(
            workout.workout.goal,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "${exercises.size} exercises · " + exercises.take(3).joinToString(", ") { it.name } +
            if (exercises.size > 3) "…" else "",
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(14.dp))
    val done = workout.workout.name in loggedToday
    if (done) DoneLine("Session logged")
    Button(
        onClick = { onOpenWorkout(workout.workout.id) },
        modifier = Modifier.fillMaxWidth().height(50.dp),
    ) {
        Text(if (done) "Open session again" else "Start ${place.label.lowercase(Locale.UK)} session")
        Spacer(Modifier.width(8.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DoneLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, color = Emerald)
    }
}

@Composable
private fun GarminLine(activity: SyncedActivityEntity, onClick: () -> Unit) {
    val time = Instant.ofEpochMilli(activity.startMillis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.UK))
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = Cyan.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Watch, contentDescription = null, tint = Cyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Garmin · ${activity.title}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${activity.durationMinutes} min · $time",
                style = MaterialTheme.typography.labelSmall,
                color = Cyan,
            )
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun GarminSection(
    state: TodayUiState,
    hcState: HcUiState,
    onConnect: () -> Unit,
    onSync: () -> Unit,
    onOpenMetric: (Metric) -> Unit,
) {
    if (hcState.status == HcStatus.AVAILABLE && hcState.hasPermissions) {
        val h = state.todayHealth
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChip(
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    value = h?.steps?.let { String.format(Locale.UK, "%,d", it) } ?: "—",
                    label = "Steps",
                    tint = Emerald,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenMetric(Metric.STEPS) },
                )
                StatChip(
                    icon = Icons.Rounded.Bedtime,
                    value = h?.sleepMinutes?.let { "${it / 60}h ${it % 60}m" } ?: "—",
                    label = "Sleep",
                    tint = Violet,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenMetric(Metric.SLEEP) },
                )
                StatChip(
                    icon = Icons.Rounded.MonitorHeart,
                    value = h?.restingHr?.let { "$it" } ?: "—",
                    label = "Resting HR",
                    tint = Rose,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenMetric(Metric.HEART) },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val synced = h?.syncedAt?.let {
                    "Garmin synced " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.UK))
                } ?: "Garmin via Health Connect"
                Text(
                    synced,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                TextButton(onClick = onSync, enabled = !hcState.syncing) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Cyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (hcState.syncing) "Syncing…" else "Sync", color = Cyan, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    } else if (hcState.checked) {
        SectionCard(art = R.drawable.motif_garmin) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Rounded.Watch, Cyan)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Connect your Garmin", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (hcState.status) {
                            HcStatus.AVAILABLE -> "Steps, sleep, heart rate and workouts sync automatically via Health Connect."
                            HcStatus.NEEDS_UPDATE -> "Update the Health Connect app on this phone, then come back."
                            HcStatus.UNAVAILABLE -> "Health Connect isn't available on this device."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (hcState.status == HcStatus.AVAILABLE) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onConnect, modifier = Modifier.fillMaxWidth()) { Text("Grant access") }
            }
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun WaterCard(waterMl: Int, target: WaterTarget, onAdd: (Int) -> Unit) {
    val progress = waterMl / target.ml.toFloat()
    val done = waterMl >= target.ml
    SectionCard(art = R.drawable.motif_water) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = progress, colour = Cyan, stroke = 8.dp, modifier = Modifier.size(72.dp)) {
                Icon(
                    if (done) Icons.Rounded.CheckCircle else Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = Cyan,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Water", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    String.format(Locale.UK, "%.1f L", waterMl / 1000f),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Cyan,
                )
                Text(
                    buildString {
                        append(String.format(Locale.UK, "of %.1f L", target.ml / 1000f))
                        if (target.trainingBoost) append(" · +0.5 L for training")
                        else if (target.smart) append(" · rest-day target")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(250, 500, 750).forEach { amount ->
                OutlinedButton(
                    onClick = { onAdd(amount) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("+$amount", color = Cyan)
                }
            }
        }
        if (waterMl > 0) {
            TextButton(onClick = { onAdd(-250) }, modifier = Modifier.align(Alignment.End)) {
                Text("Undo 250 ml", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun MeditationRow(
    morningDone: Boolean,
    eveningDone: Boolean,
    onMorning: () -> Unit,
    onEvening: () -> Unit,
    onBreathe: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MeditationTile("Morning meditation", morningDone, onMorning, Modifier.weight(1f))
            MeditationTile("Evening meditation", eveningDone, onEvening, Modifier.weight(1f))
        }
        Surface(
            onClick = onBreathe,
            shape = MaterialTheme.shapes.medium,
            color = Violet.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("4-7-8 breathing", style = MaterialTheme.typography.titleMedium, color = Violet)
                    Text(
                        "Two minutes to a calmer nervous system",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Violet)
            }
        }
    }
}

@Composable
private fun MeditationTile(label: String, done: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onToggle,
        shape = MaterialTheme.shapes.medium,
        color = if (done) Violet.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (done) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Violet, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    if (done) "Done" else "5–10 mins · tap when done",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) Violet else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun FireCard(message: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("TODAY'S FIRE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(message, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/* ---------- Day gears (readiness → Restore / Sustain / Push) ---------- */

private enum class Gear(val label: String, val sub: String) {
    RESTORE("Restore", "Recover"),
    SUSTAIN("Sustain", "Hold steady"),
    PUSH("Push", "Go hard"),
}

private fun suggestGear(score: Int?): Gear = when {
    score == null -> Gear.SUSTAIN
    score >= 70 -> Gear.PUSH
    score >= 55 -> Gear.SUSTAIN
    else -> Gear.RESTORE
}

private fun gearAccent(g: Gear): Color = when (g) {
    Gear.RESTORE -> Violet
    Gear.SUSTAIN -> Fern
    Gear.PUSH -> Gold
}

private fun companionLine(g: Gear, advice: String?): String = when (g) {
    Gear.PUSH -> "Strong readiness today — a day to push. " + (advice ?: "Attack the session, and fuel to match.")
    Gear.SUSTAIN -> "Steady numbers. Hold your rhythm — a solid session, nothing heroic. Showing up is the win."
    Gear.RESTORE -> "Carrying some load today. Protect yourself — gentle movement, a long breath, an early night."
}

@Composable
private fun GearSection(state: TodayUiState, gear: Gear, onSelect: (Gear) -> Unit) {
    val accent = gearAccent(gear)
    val onAccent = Color(0xFF11203B)
    val app = LocalContext.current.applicationContext as TarangApp
    val activeNiggles by app.container.niggles.active().collectAsStateWithLifecycle(initialValue = emptyList())

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "What kind of day is it?",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Gear.entries.forEach { g ->
                val selected = g == gear
                val a = gearAccent(g)
                Surface(
                    onClick = { onSelect(g) },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    shadowElevation = if (selected) 8.dp else 0.dp,
                    border = BorderStroke(
                        1.dp,
                        if (selected) a else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        Modifier
                            .background(
                                if (selected) {
                                    Brush.verticalGradient(listOf(a, a.copy(alpha = 0.82f)))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surface,
                                        ),
                                    )
                                },
                            )
                            .padding(vertical = 16.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GearGlyph(g, tint = if (selected) onAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                g.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) onAccent else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                g.sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) onAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = accent.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(accent))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "YOUR COMPANION",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        letterSpacing = 1.5.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        companionLine(gear, state.recovery?.advice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (activeNiggles.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            niggleCoachLine(activeNiggles),
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/** Companion acknowledgement of anything the user has flagged as sore or injured. */
private fun niggleCoachLine(niggles: List<NiggleEntity>): String {
    val areas = niggles.sortedByDescending { it.severity }.map { it.area.lowercase(Locale.UK) }
    val worst = niggles.maxOf { it.severity }
    val list = when (areas.size) {
        1 -> areas[0]
        2 -> "${areas[0]} and ${areas[1]}"
        else -> "${areas[0]}, ${areas[1]} and more"
    }
    return if (worst >= 3) {
        "Protecting your $list today — I'll work training around it. Mobility's in the tile above."
    } else {
        "Minding your $list today — I'll keep the load sensible, and there's mobility work in the tile above."
    }
}

@Composable
private fun GearGlyph(g: Gear, tint: Color) {
    Canvas(Modifier.size(26.dp)) {
        val w = size.width; val h = size.height
        val sw = 2.2.dp.toPx()
        when (g) {
            Gear.RESTORE -> {
                val inset = sw
                drawArc(
                    color = tint,
                    startAngle = 58f,
                    sweepAngle = 244f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(w - 2 * inset, h - 2 * inset),
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
            }
            Gear.SUSTAIN -> {
                val r = w * 0.40f
                drawCircle(color = tint, radius = r, center = Offset(w / 2, h / 2), style = Stroke(width = sw))
                drawLine(tint, Offset(w / 2 - r * 0.6f, h / 2), Offset(w / 2 + r * 0.6f, h / 2), sw, StrokeCap.Round)
            }
            Gear.PUSH -> {
                val cx = w / 2
                drawLine(tint, Offset(w * 0.28f, h * 0.50f), Offset(cx, h * 0.30f), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx, h * 0.30f), Offset(w * 0.72f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.28f, h * 0.68f), Offset(cx, h * 0.48f), sw, StrokeCap.Round)
                drawLine(tint, Offset(cx, h * 0.48f), Offset(w * 0.72f, h * 0.68f), sw, StrokeCap.Round)
            }
        }
    }
}

/* ---------- Day arc: progress through the day ---------- */

@Composable
private fun DayArc(state: TodayUiState) {
    data class Step(val label: String, val done: Boolean)
    val steps = listOf(
        Step("Check-in", state.checkIn != null),
        Step("Move", state.streak.workoutDoneToday || state.garminToday.isNotEmpty()),
        Step("Hydrate", state.waterTarget.ml > 0 && state.waterMl >= state.waterTarget.ml),
        Step("Breathe", state.meditation?.morning == true || state.meditation?.evening == true),
        Step("Wind-down", state.meditation?.evening == true),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Today's rhythm",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            steps.forEach { s ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (s.done) Brush.verticalGradient(listOf(Gold, Gold.copy(alpha = 0.78f)))
                                else Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.surface,
                                    ),
                                ),
                            )
                            .border(
                                1.5.dp,
                                if (s.done) Gold.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(if (s.done) 8.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (s.done) Ink
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                ),
                        )
                    }
                    Text(
                        s.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (s.done) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
