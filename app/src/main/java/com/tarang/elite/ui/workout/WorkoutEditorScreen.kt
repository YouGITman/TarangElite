package com.tarang.elite.ui.workout

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.content.Place
import com.tarang.elite.data.db.ExerciseEntity
import com.tarang.elite.data.db.WorkoutEntity
import com.tarang.elite.data.db.orderedExercises
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.ui.components.BrandToggle
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.components.appViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseDraft(
    val id: String,
    val name: String = "",
    val sets: String = "3",
    val reps: String = "10",
    val equipment: String = "",
    val notes: String = "",
    val altName: String = "",
    val altReps: String = "",
    val altNotes: String = "",
    val howTo: String = "",
)

data class WorkoutDraft(
    val id: String,
    val isNew: Boolean,
    val name: String = "",
    val place: Place = Place.HOME,
    val duration: String = "30 mins",
    val intensity: String = "Moderate",
    val goal: String = "",
    val sortOrder: Int = 0,
    val exercises: List<ExerciseDraft> = emptyList(),
)

data class EditorState(
    val loaded: Boolean = false,
    val draft: WorkoutDraft? = null,
    val dirty: Boolean = false,
    val saved: Boolean = false,
    val deleted: Boolean = false,
)

class WorkoutEditorViewModel(
    private val programme: ProgrammeRepository,
    workoutId: String?,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = workoutId?.let { programme.workoutOnce(it) }
            val draft = if (existing == null) {
                WorkoutDraft(
                    id = ProgrammeRepository.newId(),
                    isNew = true,
                    sortOrder = programme.nextSortOrder(),
                    exercises = listOf(ExerciseDraft(ProgrammeRepository.newId())),
                )
            } else {
                val w = existing.workout
                WorkoutDraft(
                    id = w.id,
                    isNew = false,
                    name = w.name,
                    place = Place.of(w.place),
                    duration = w.duration,
                    intensity = w.intensity,
                    goal = w.goal,
                    sortOrder = w.sortOrder,
                    exercises = existing.orderedExercises().map {
                        ExerciseDraft(
                            id = it.id, name = it.name, sets = it.sets.toString(), reps = it.reps,
                            equipment = it.equipment, notes = it.notes, altName = it.altName,
                            altReps = it.altReps, altNotes = it.altNotes, howTo = it.howTo,
                        )
                    },
                )
            }
            _state.value = EditorState(loaded = true, draft = draft)
        }
    }

    fun edit(transform: (WorkoutDraft) -> WorkoutDraft) {
        _state.update { s -> s.draft?.let { s.copy(draft = transform(it), dirty = true) } ?: s }
    }

    fun editExercise(id: String, transform: (ExerciseDraft) -> ExerciseDraft) = edit { d ->
        d.copy(exercises = d.exercises.map { if (it.id == id) transform(it) else it })
    }

    fun addExercise(): String {
        val id = ProgrammeRepository.newId()
        edit { it.copy(exercises = it.exercises + ExerciseDraft(id)) }
        return id
    }

    fun removeExercise(id: String) = edit { d -> d.copy(exercises = d.exercises.filterNot { it.id == id }) }

    fun move(id: String, delta: Int) = edit { d ->
        val list = d.exercises.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in list.indices) return@edit d
        list.add(to, list.removeAt(from))
        d.copy(exercises = list)
    }

    fun canSave(): Boolean {
        val d = _state.value.draft ?: return false
        return d.name.isNotBlank()
    }

    fun save() {
        val d = _state.value.draft ?: return
        if (d.name.isBlank()) return
        viewModelScope.launch {
            val workout = WorkoutEntity(
                id = d.id,
                name = d.name.trim(),
                place = d.place.name,
                duration = d.duration.trim(),
                intensity = d.intensity.trim(),
                goal = d.goal.trim(),
                sortOrder = d.sortOrder,
                updatedAt = System.currentTimeMillis(),
            )
            val exercises = d.exercises
                .filter { it.name.isNotBlank() }
                .mapIndexed { i, e ->
                    ExerciseEntity(
                        id = e.id,
                        workoutId = d.id,
                        position = i,
                        name = e.name.trim(),
                        sets = e.sets.trim().toIntOrNull()?.coerceIn(1, 20) ?: 3,
                        reps = e.reps.trim(),
                        equipment = e.equipment.trim(),
                        notes = e.notes.trim(),
                        altName = e.altName.trim(),
                        altReps = e.altReps.trim(),
                        altNotes = e.altNotes.trim(),
                        howTo = e.howTo.trim(),
                    )
                }
            programme.saveWorkout(workout, exercises)
            _state.update { it.copy(dirty = false, saved = true) }
        }
    }

    fun delete() {
        val d = _state.value.draft ?: return
        viewModelScope.launch {
            if (!d.isNew) programme.deleteWorkout(d.id)
            _state.update { it.copy(dirty = false, deleted = true) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutEditorScreen(
    workoutId: String?,
    onDone: () -> Unit,
) {
    val viewModel = appViewModel(key = "edit_${workoutId ?: "new"}") { app: TarangApp ->
        WorkoutEditorViewModel(app.container.programme, workoutId)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.saved, state.deleted) {
        if (state.saved || state.deleted) onDone()
    }

    fun attemptExit() {
        if (state.dirty) confirmDiscard = true else onDone()
    }
    BackHandler { attemptExit() }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("You've edited this workout without saving.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onDone()
                }) { Text("Discard") }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep editing") } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this workout?") },
            text = { Text("Any days using it will lose this option. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }

    val draft = state.draft

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (draft?.isNew == true) "New workout" else "Edit workout") },
                navigationIcon = {
                    IconButton(onClick = { attemptExit() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::save, enabled = draft?.name?.isNotBlank() == true) {
                        Text("Save")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (draft == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Loading…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { v -> viewModel.edit { it.copy(name = v) } },
                    label = { Text("Workout name") },
                    singleLine = true,
                    isError = draft.name.isBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                BrandToggle(
                    options = Place.entries.map { it.label },
                    selectedIndex = Place.entries.indexOf(draft.place),
                    onSelect = { i -> viewModel.edit { it.copy(place = Place.entries[i]) } },
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draft.duration,
                        onValueChange = { v -> viewModel.edit { it.copy(duration = v) } },
                        label = { Text("Duration") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draft.intensity,
                        onValueChange = { v -> viewModel.edit { it.copy(intensity = v) } },
                        label = { Text("Intensity") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = draft.goal,
                    onValueChange = { v -> viewModel.edit { it.copy(goal = v) } },
                    label = { Text("Goal (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { SectionLabel("Exercises · ${draft.exercises.size}") }

            itemsIndexed(draft.exercises, key = { _, e -> e.id }) { index, exercise ->
                ExerciseEditorCard(
                    index = index,
                    count = draft.exercises.size,
                    exercise = exercise,
                    expanded = expandedId == exercise.id || exercise.name.isBlank(),
                    onToggleExpand = { expandedId = if (expandedId == exercise.id) null else exercise.id },
                    onChange = { transform -> viewModel.editExercise(exercise.id, transform) },
                    onMoveUp = { viewModel.move(exercise.id, -1) },
                    onMoveDown = { viewModel.move(exercise.id, 1) },
                    onDelete = { viewModel.removeExercise(exercise.id) },
                )
            }

            item {
                OutlinedButton(
                    onClick = { expandedId = viewModel.addExercise() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add exercise")
                }
            }
            item {
                Button(
                    onClick = viewModel::save,
                    enabled = draft.name.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("Save workout") }
            }
            if (!draft.isNew) {
                item {
                    TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete workout", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseEditorCard(
    index: Int,
    count: Int,
    exercise: ExerciseDraft,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onChange: ((ExerciseDraft) -> ExerciseDraft) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(22.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        exercise.name.ifBlank { "New exercise" },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                    Text(
                        "${exercise.sets} × ${exercise.reps}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onMoveUp, enabled = index > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(onClick = onMoveDown, enabled = index < count - 1) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                }
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Edit details",
                    )
                }
            }
            if (expanded) {
                Column(
                    Modifier.padding(end = 10.dp, top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = exercise.name,
                        onValueChange = { v -> onChange { it.copy(name = v) } },
                        label = { Text("Exercise") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = exercise.sets,
                            onValueChange = { v -> onChange { it.copy(sets = v.filter(Char::isDigit).take(2)) } },
                            label = { Text("Sets") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.35f),
                        )
                        OutlinedTextField(
                            value = exercise.reps,
                            onValueChange = { v -> onChange { it.copy(reps = v) } },
                            label = { Text("Reps / time") },
                            singleLine = true,
                            modifier = Modifier.weight(0.65f),
                        )
                    }
                    OutlinedTextField(
                        value = exercise.equipment,
                        onValueChange = { v -> onChange { it.copy(equipment = v) } },
                        label = { Text("Equipment") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = exercise.notes,
                        onValueChange = { v -> onChange { it.copy(notes = v) } },
                        label = { Text("Coaching cue") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Easier option",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = exercise.altName,
                            onValueChange = { v -> onChange { it.copy(altName = v) } },
                            label = { Text("Exercise") },
                            singleLine = true,
                            modifier = Modifier.weight(0.62f),
                        )
                        OutlinedTextField(
                            value = exercise.altReps,
                            onValueChange = { v -> onChange { it.copy(altReps = v) } },
                            label = { Text("Reps") },
                            singleLine = true,
                            modifier = Modifier.weight(0.38f),
                        )
                    }
                    OutlinedTextField(
                        value = exercise.howTo,
                        onValueChange = { v -> onChange { it.copy(howTo = v) } },
                        label = { Text("How to") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove exercise", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
