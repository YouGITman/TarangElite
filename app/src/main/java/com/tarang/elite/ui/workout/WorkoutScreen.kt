package com.tarang.elite.ui.workout

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.content.MindContent
import com.tarang.elite.data.content.dayName
import com.tarang.elite.data.content.placeEnum
import com.tarang.elite.data.db.ExerciseEntity
import com.tarang.elite.data.db.WorkoutWithExercises
import com.tarang.elite.data.db.orderedExercises
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.ui.components.AnimatedCheckCircle
import com.tarang.elite.ui.components.ConfettiOverlay
import com.tarang.elite.ui.components.PlaceBadge
import com.tarang.elite.ui.components.Praise
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.components.rememberFeedback
import com.tarang.elite.ui.components.rememberConfettiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class WorkoutViewModel(
    private val tracking: TrackingRepository,
    programme: ProgrammeRepository,
    workoutId: String,
) : ViewModel() {

    private val todayIso = LocalDate.now().toString()

    val workout: StateFlow<WorkoutWithExercises?> = programme.workout(workoutId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Exercise ids ticked today — survives leaving and returning. */
    val doneIds: StateFlow<Set<String>> = tracking.ticks(todayIso)
        .map { list -> list.filter { it.done }.map { it.exerciseId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggle(exerciseId: String, currentlyDone: Boolean) {
        viewModelScope.launch { tracking.setTick(todayIso, exerciseId, !currentlyDone) }
    }

    fun complete(name: String, completed: Int, total: Int) {
        viewModelScope.launch {
            tracking.logWorkout(
                date = todayIso,
                dayLabel = dayName(LocalDate.now().dayOfWeek.value),
                name = name,
                completed = completed,
                total = total,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    workoutId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val viewModel = appViewModel(key = "workout_$workoutId") { app: TarangApp ->
        WorkoutViewModel(app.container.tracking, app.container.programme, workoutId)
    }
    val feedback = rememberFeedback()
    val workout by viewModel.workout.collectAsStateWithLifecycle()
    val doneIds by viewModel.doneIds.collectAsStateWithLifecycle()
    val confetti = rememberConfettiState()
    var celebration by remember { mutableStateOf<String?>(null) }

    val w = workout
    val exercises = w?.orderedExercises().orEmpty()
    val completedCount = exercises.count { it.id in doneIds }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(w?.workout?.name ?: "", style = MaterialTheme.typography.titleMedium)
                            if (w != null) {
                                Text(
                                    "${w.workout.duration} · ${w.workout.intensity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onEdit(workoutId) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit workout")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            },
            bottomBar = {
                if (exercises.isNotEmpty()) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        Button(
                            onClick = {
                                w?.let { viewModel.complete(it.workout.name, completedCount, exercises.size) }
                                confetti.burst()
                                feedback.milestone("Session complete. Another one banked.")
                                celebration = MindContent.trainerCompleted.random()
                            },
                            enabled = completedCount > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .height(54.dp),
                        ) {
                            Text(
                                if (completedCount == 0) "Tick an exercise to finish"
                                else "Finish workout · $completedCount/${exercises.size}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            if (w == null) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Loading…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Column {
                            PlaceBadge(w.workout.placeEnum)
                            if (w.workout.goal.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    w.workout.goal,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { if (exercises.isEmpty()) 0f else completedCount.toFloat() / exercises.size },
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                            )
                        }
                    }
                    if (exercises.isEmpty()) {
                        item {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                                Text("No exercises yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { onEdit(workoutId) }) { Text("Add some") }
                            }
                        }
                    }
                    itemsIndexed(exercises, key = { _, e -> e.id }) { index, exercise ->
                        ExerciseCard(
                            index = index + 1,
                            exercise = exercise,
                            done = exercise.id in doneIds,
                            onToggle = {
                                val wasDone = exercise.id in doneIds
                                viewModel.toggle(exercise.id, wasDone)
                                if (!wasDone) feedback.success(Praise.exercise.random()) else feedback.tap()
                            },
                        )
                    }
                }
            }
        }

        ConfettiOverlay(confetti, Modifier.fillMaxSize())

        celebration?.let { message ->
            Dialog(onDismissRequest = {
                celebration = null
                onBack()
            }) {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Session logged", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text(message, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                celebration = null
                                onBack()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Done") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    index: Int,
    exercise: ExerciseEntity,
    done: Boolean,
    onToggle: () -> Unit,
) {
    var showAlt by rememberSaveable(exercise.id) { mutableStateOf(false) }
    var showHowTo by rememberSaveable(exercise.id + "_how") { mutableStateOf(false) }
    val hasAlt = exercise.altName.isNotBlank()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (done) MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.size(26.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("$index", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (showAlt && hasAlt) exercise.altName else exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val reps = if (showAlt && hasAlt) exercise.altReps.ifBlank { exercise.reps } else exercise.reps
                    Text(
                        "${exercise.sets} × $reps" + if (exercise.equipment.isNotBlank()) " · ${exercise.equipment}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                AnimatedCheckCircle(done = done, onToggle = onToggle)
            }
            val notes = if (showAlt && hasAlt) exercise.altNotes else exercise.notes
            if (notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                if (hasAlt) {
                    TextButton(onClick = { showAlt = !showAlt }) {
                        Text(if (showAlt) "Back to main exercise" else "Easier option", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (exercise.howTo.isNotBlank()) {
                    TextButton(onClick = { showHowTo = !showHowTo }) {
                        Text(if (showHowTo) "Hide how-to" else "How to", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (showHowTo) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(exercise.howTo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}
