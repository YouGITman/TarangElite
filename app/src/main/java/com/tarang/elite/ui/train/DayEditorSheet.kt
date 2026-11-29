package com.tarang.elite.ui.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.Place
import com.tarang.elite.data.content.dayName
import com.tarang.elite.data.content.placeEnum
import com.tarang.elite.data.db.ScheduleDayEntity
import com.tarang.elite.data.db.WorkoutWithExercises
import com.tarang.elite.ui.components.BrandToggle
import com.tarang.elite.ui.components.PickerField
import com.tarang.elite.ui.components.PickerOption

private val intensities = listOf("Low", "Moderate", "High", "Varies")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayEditorSheet(
    day: ScheduleDayEntity,
    workouts: List<WorkoutWithExercises>,
    onDismiss: () -> Unit,
    onSave: (ScheduleDayEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var kind by rememberSaveable { mutableStateOf(DayKind.of(day.kind)) }
    var title by rememberSaveable { mutableStateOf(day.title) }
    var duration by rememberSaveable { mutableStateOf(day.duration) }
    var intensity by rememberSaveable { mutableStateOf(day.intensity) }
    var homeId by rememberSaveable { mutableStateOf(day.homeWorkoutId) }
    var gymId by rememberSaveable { mutableStateOf(day.gymWorkoutId) }
    var preferred by rememberSaveable { mutableStateOf(Place.of(day.preferredPlace)) }
    var priority by rememberSaveable { mutableStateOf(day.priority) }

    val byId = workouts.associateBy { it.workout.id }
    fun options(place: Place): List<PickerOption<String?>> =
        listOf(PickerOption<String?>(null, "None")) +
            workouts.sortedBy { if (it.workout.placeEnum == place) 0 else 1 }.map {
                PickerOption<String?>(it.workout.id, it.workout.name, "${it.workout.placeEnum.label} · ${it.workout.duration}")
            }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(dayName(day.dayOfWeek), style = MaterialTheme.typography.headlineSmall)

            BrandToggle(
                options = DayKind.entries.map { it.label },
                selectedIndex = DayKind.entries.indexOf(kind),
                onSelect = { index ->
                    val next = DayKind.entries[index]
                    if (next != kind && title == defaultTitle(kind)) title = defaultTitle(next)
                    kind = next
                },
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (kind == DayKind.CLASS) "Class name" else "Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (kind == DayKind.WORKOUT) {
                PickerField(
                    label = "Home workout",
                    selectedLabel = homeId?.let { byId[it]?.workout?.name } ?: "None",
                    options = options(Place.HOME),
                    onSelect = { homeId = it },
                )
                PickerField(
                    label = "Gym workout",
                    selectedLabel = gymId?.let { byId[it]?.workout?.name } ?: "None",
                    options = options(Place.GYM),
                    onSelect = { gymId = it },
                )
                if (homeId != null && gymId != null) {
                    Column {
                        Text(
                            "Default on the day",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        BrandToggle(
                            options = Place.entries.map { it.label },
                            selectedIndex = Place.entries.indexOf(preferred),
                            onSelect = { preferred = Place.entries[it] },
                        )
                    }
                }
            }

            if (kind != DayKind.REST) {
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duration") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column {
                    Text(
                        "Intensity",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    BrandToggle(
                        options = intensities,
                        selectedIndex = intensities.indexOf(intensity).coerceAtLeast(0),
                        onSelect = { intensity = intensities[it] },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Priority session", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Starred on Today and in your week",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = priority, onCheckedChange = { priority = it })
                }
            }

            Button(
                onClick = {
                    val finalPreferred = when {
                        homeId != null && gymId == null -> Place.HOME
                        gymId != null && homeId == null -> Place.GYM
                        else -> preferred
                    }
                    onSave(
                        day.copy(
                            kind = kind.name,
                            title = title.trim().ifBlank { defaultTitle(kind) },
                            duration = if (kind == DayKind.REST) "—" else duration.trim().ifBlank { "—" },
                            intensity = if (kind == DayKind.REST) "Low" else intensity,
                            homeWorkoutId = if (kind == DayKind.WORKOUT) homeId else null,
                            gymWorkoutId = if (kind == DayKind.WORKOUT) gymId else null,
                            preferredPlace = finalPreferred.name,
                            priority = kind != DayKind.REST && priority,
                        ),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("Save ${dayName(day.dayOfWeek)}")
            }
        }
    }
}

private fun defaultTitle(kind: DayKind): String = when (kind) {
    DayKind.WORKOUT -> "Workout"
    DayKind.CLASS -> "Class"
    DayKind.REST -> "Rest"
}
