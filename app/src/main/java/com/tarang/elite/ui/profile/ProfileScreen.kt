package com.tarang.elite.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.data.profile.ActivityLevel
import com.tarang.elite.data.profile.BodyGoal
import com.tarang.elite.data.profile.Profile
import com.tarang.elite.data.profile.Sex
import com.tarang.elite.domain.Nutrient
import com.tarang.elite.domain.NutritionGoals
import com.tarang.elite.ui.components.SectionCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val dobFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.UK)

private fun parseDob(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim(), dobFormat) }
    .getOrNull()
    ?.takeIf { it.isBefore(LocalDate.now().minusYears(10)) && it.isAfter(LocalDate.now().minusYears(110)) }

/**
 * A short questionnaire, one question per step, ending with the goals it produces.
 * Also used to edit the profile later (same flow, prefilled).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onDone: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as TarangApp
    val repo = app.container.profile
    val saved by repo.profile.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(saved.name) }
    var dob by rememberSaveable { mutableStateOf(saved.dateOfBirth?.format(dobFormat).orEmpty()) }
    var sex by rememberSaveable { mutableStateOf(saved.sex) }
    var height by rememberSaveable { mutableStateOf(saved.heightCm?.let { fmt(it) }.orEmpty()) }
    var weight by rememberSaveable { mutableStateOf(saved.weightKg?.let { fmt(it) }.orEmpty()) }
    var activity by rememberSaveable { mutableStateOf(saved.activity) }
    var goal by rememberSaveable { mutableStateOf(saved.goal) }

    val draft = Profile(
        name = name.trim(),
        dateOfBirth = parseDob(dob),
        sex = sex,
        heightCm = height.toDoubleOrNull()?.takeIf { it in 120.0..230.0 },
        weightKg = weight.toDoubleOrNull()?.takeIf { it in 35.0..250.0 },
        weightUpdatedAt = if (weight.toDoubleOrNull() != saved.weightKg) System.currentTimeMillis() else saved.weightUpdatedAt,
        activity = activity,
        goal = goal,
    )

    val steps = 7
    val stepValid = when (step) {
        1 -> draft.dateOfBirth != null
        3 -> draft.heightCm != null
        4 -> draft.weightKg != null
        else -> true
    }
    fun back() {
        if (step > 0) step -= 1 else onDone()
    }
    BackHandler { back() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your profile") },
                navigationIcon = {
                    IconButton(onClick = { back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp),
        ) {
            LinearProgressIndicator(
                progress = { (step + 1f) / (steps + 1) },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().height(4.dp),
            )
            Spacer(Modifier.height(24.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                AnimatedContent(targetState = step, label = "step") { s ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (s) {
                            0 -> Question("What should we call you?") {
                                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                            1 -> Question("Your date of birth", "Your age is worked out from this, so it's always right.") {
                                OutlinedTextField(
                                    dob, { dob = it.filter { c -> c.isDigit() || c == '/' }.take(10) },
                                    label = { Text("DD/MM/YYYY") }, singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    isError = dob.length == 10 && draft.dateOfBirth == null,
                                    supportingText = { draft.age()?.let { Text("Age $it") } },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            2 -> Question("Sex", "Used for calorie and nutrient reference values.") {
                                Choice(Sex.entries.map { it.label to null }, Sex.entries.indexOf(sex)) { sex = Sex.entries[it] }
                            }
                            3 -> Question("Height") {
                                NumberField(height, { height = it }, "Height (cm)")
                            }
                            4 -> Question("Current weight", "Logging a new body reading on Progress keeps this up to date.") {
                                NumberField(weight, { weight = it }, "Weight (kg)")
                            }
                            5 -> Question("How active are you?") {
                                Choice(ActivityLevel.entries.map { it.label to it.detail }, ActivityLevel.entries.indexOf(activity)) {
                                    activity = ActivityLevel.entries[it]
                                }
                            }
                            6 -> Question("Main goal right now?") {
                                Choice(
                                    BodyGoal.entries.map {
                                        it.label to when (it) {
                                            BodyGoal.LOSE_FAT -> "Steady fat loss, protein high to keep muscle"
                                            BodyGoal.RECOMP -> "Slight deficit: lose fat, build muscle"
                                            BodyGoal.BUILD -> "Small surplus for muscle gain"
                                        }
                                    },
                                    BodyGoal.entries.indexOf(goal),
                                ) { goal = BodyGoal.entries[it] }
                            }
                            else -> Summary(draft)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (step < steps) {
                        step++
                    } else {
                        repo.save(draft)
                        onDone()
                    }
                },
                enabled = stepValid,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (step < steps) "Next" else "Save profile") }
            if (step in 1 until steps && !stepValid) {
                OutlinedButton(onClick = { step++ }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Skip for now") }
            }
        }
    }
}

private fun fmt(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else d.toString()

@Composable
private fun Question(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    if (subtitle != null) {
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(4.dp))
    content()
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value,
        { v -> onChange(v.filter { it.isDigit() || it == '.' }.take(6)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Choice(options: List<Pair<String, String?>>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, (label, detail) ->
            val on = i == selected
            Surface(
                onClick = { onSelect(i) },
                shape = MaterialTheme.shapes.medium,
                color = if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                border = if (on) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    if (detail != null) {
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun Summary(p: Profile) {
    Text("Your daily goals", style = MaterialTheme.typography.headlineSmall)
    Text(
        if (p.isComplete) "Calibrated to you. They update when your weight or profile changes."
        else "Some answers were skipped, so a few goals use defaults until you fill them in.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val training = NutritionGoals.forDay(p, trainingDay = true).associateBy { it.nutrient }
    val rest = NutritionGoals.forDay(p, trainingDay = false).associateBy { it.nutrient }
    SectionCard {
        Row(Modifier.fillMaxWidth()) {
            Text("", modifier = Modifier.weight(1.4f))
            Text("Training", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            Text("Rest", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
        }
        listOf(Nutrient.KCAL, Nutrient.PROTEIN, Nutrient.CARBS, Nutrient.FAT, Nutrient.SALT, Nutrient.FIBRE).forEach { n ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(n.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
                Text("${training[n]?.amount?.roundToInt()} ${n.unit}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${rest[n]?.amount?.roundToInt()} ${n.unit}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            }
        }
    }
    Text(
        "Salt is capped at 6 g (NHS maximum). While you check your blood pressure, aim under 5 g. " +
            "These are general UK guidelines, not medical advice.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
