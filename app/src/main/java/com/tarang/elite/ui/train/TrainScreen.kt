package com.tarang.elite.ui.train

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.Place
import com.tarang.elite.data.content.dayKind
import com.tarang.elite.data.content.dayName
import com.tarang.elite.data.content.dayShort
import com.tarang.elite.data.content.placeEnum
import com.tarang.elite.data.db.ScheduleDayEntity
import com.tarang.elite.data.db.WorkoutWithExercises
import com.tarang.elite.data.db.orderedExercises
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.ui.components.BrandToggle
import com.tarang.elite.ui.components.IconTile
import com.tarang.elite.ui.components.PlaceBadge
import com.tarang.elite.ui.components.ScreenHeader
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.components.kindColor
import com.tarang.elite.ui.components.kindIcon
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TrainUiState(
    val schedule: List<ScheduleDayEntity> = emptyList(),
    val workouts: List<WorkoutWithExercises> = emptyList(),
)

class TrainViewModel(private val programme: ProgrammeRepository) : ViewModel() {

    val uiState: StateFlow<TrainUiState> = combine(programme.schedule(), programme.workouts()) { s, w ->
        TrainUiState(s, w)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrainUiState())

    fun saveDay(day: ScheduleDayEntity) {
        viewModelScope.launch { programme.saveDay(day) }
    }

    fun duplicate(id: String) {
        viewModelScope.launch { programme.duplicateWorkout(id) }
    }

    fun delete(id: String) {
        viewModelScope.launch { programme.deleteWorkout(id) }
    }
}

@Composable
fun TrainScreen(
    onOpenWorkout: (String) -> Unit,
    onEditWorkout: (String) -> Unit,
    onNewWorkout: () -> Unit,
) {
    val viewModel = appViewModel { app: TarangApp -> TrainViewModel(app.container.programme) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val todayDow = LocalDate.now().dayOfWeek.value

    var editingDay by remember { mutableStateOf<ScheduleDayEntity?>(null) }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 home, 2 gym
    var pendingDelete by remember { mutableStateOf<WorkoutWithExercises?>(null) }

    editingDay?.let { day ->
        DayEditorSheet(
            day = day,
            workouts = state.workouts,
            onDismiss = { editingDay = null },
            onSave = {
                viewModel.saveDay(it)
                editingDay = null
            },
        )
    }

    pendingDelete?.let { w ->
        val usedOn = state.schedule.filter { it.homeWorkoutId == w.workout.id || it.gymWorkoutId == w.workout.id }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${w.workout.name}?") },
            text = {
                Text(
                    if (usedOn.isEmpty()) "This can't be undone."
                    else "It's linked to ${usedOn.joinToString { dayName(it.dayOfWeek) }} — those days will lose this option. This can't be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(w.workout.id)
                    pendingDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }

    val workoutsById = state.workouts.associateBy { it.workout.id }
    val filtered = state.workouts.filter {
        when (filter) {
            1 -> it.workout.placeEnum == Place.HOME
            2 -> it.workout.placeEnum == Place.GYM
            else -> true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScreenHeader("Train", subtitle = "Your week · tap a day to change it") }
        item { com.tarang.elite.ui.components.TrainHero() }
        item {
            com.tarang.elite.ui.components.CompanionCard(
                "Match the session to today's gear. Your right shoulder's still easing, so I've kept the overhead work light and added mobility after — flag it if it bites."
            )
        }

        items(state.schedule, key = { "day-${it.dayOfWeek}" }) { day ->
            DayRow(
                day = day,
                isToday = day.dayOfWeek == todayDow,
                homeName = day.homeWorkoutId?.let { workoutsById[it]?.workout?.name },
                gymName = day.gymWorkoutId?.let { workoutsById[it]?.workout?.name },
                onClick = { editingDay = day },
            )
        }

        item {
            SectionLabel("Workouts") {
                TextButton(onClick = onNewWorkout) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }
        item {
            BrandToggle(
                options = listOf("All", "Home", "Gym"),
                selectedIndex = filter,
                onSelect = { filter = it },
            )
        }
        items(filtered, key = { "w-${it.workout.id}" }) { w ->
            WorkoutCard(
                workout = w,
                onStart = { onOpenWorkout(w.workout.id) },
                onEdit = { onEditWorkout(w.workout.id) },
                onDuplicate = { viewModel.duplicate(w.workout.id) },
                onDelete = { pendingDelete = w },
            )
        }
        if (filtered.isEmpty() && state.workouts.isNotEmpty()) {
            item {
                Text(
                    "No ${if (filter == 1) "home" else "gym"} workouts yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun DayRow(
    day: ScheduleDayEntity,
    isToday: Boolean,
    homeName: String?,
    gymName: String?,
    onClick: () -> Unit,
) {
    val kind = day.dayKind
    val accent = kindColor(kind)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (isToday) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(16.dp), clip = false),
    ) {
        Row(
            Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.width(44.dp)) {
                Text(
                    dayShort(day.dayOfWeek).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isToday) {
                    Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            IconTile(kindIcon(kind), accent, size = 36)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        day.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (day.priority) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.Star, contentDescription = "Priority", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    }
                }
                val detail = when (kind) {
                    DayKind.WORKOUT -> listOfNotNull(homeName?.let { "Home: $it" }, gymName?.let { "Gym: $it" })
                        .joinToString(" · ").ifBlank { "No workout linked" }
                    DayKind.CLASS -> "${day.duration} · ${day.intensity}"
                    DayKind.REST -> "Recovery"
                }
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WorkoutCard(
    workout: WorkoutWithExercises,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val w = workout.workout
    val exercises = workout.orderedExercises()
    var menu by remember { mutableStateOf(false) }
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
        modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(16.dp), clip = false),
    ) {
        Column(
            Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ),
                )
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    PlaceBadge(w.placeEnum)
                    Spacer(Modifier.height(6.dp))
                    Text(w.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${w.duration} · ${w.intensity} · ${exercises.size} exercises",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = { menu = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = { menu = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
            if (exercises.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    exercises.joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(end = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
                Button(onClick = onStart, enabled = exercises.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start")
                }
            }
        }
    }
}
