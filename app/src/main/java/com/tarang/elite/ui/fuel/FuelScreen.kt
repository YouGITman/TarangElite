package com.tarang.elite.ui.fuel

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.runtime.LaunchedEffect
import com.tarang.elite.ui.navigation.QuickAction
import com.tarang.elite.ui.navigation.QuickActions
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.tarang.elite.TarangApp
import com.tarang.elite.data.content.NutritionLibrary
import com.tarang.elite.data.db.BadFoodEntity
import com.tarang.elite.data.db.FoodEntryEntity
import com.tarang.elite.data.db.SupplementEntity
import com.tarang.elite.data.food.MealSlot
import com.tarang.elite.domain.Goal
import com.tarang.elite.domain.GoalKind
import com.tarang.elite.domain.Nutrient
import com.tarang.elite.domain.portion
import com.tarang.elite.ui.components.ExpandableCard
import com.tarang.elite.ui.components.ScreenHeader
import com.tarang.elite.R
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.components.Praise
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.components.rememberFeedback
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.ScoreMid
import com.tarang.elite.ui.theme.Violet
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FuelScreen(onOpenProfile: () -> Unit) {
    val viewModel = appViewModel { app: TarangApp ->
        FuelViewModel(
            app.container.nutrition, app.container.programme, app.container.profile, app.container.tracking,
            app.container.foodEstimator, app.container.claude,
        )
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback = rememberFeedback()
    val flow by viewModel.addFlow.collectAsStateWithLifecycle()
    val recent by viewModel.recentFoods.collectAsStateWithLifecycle()
    val badFoods by viewModel.badFoods.collectAsStateWithLifecycle()
    val allSupps by viewModel.allSupplements.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var managingSupps by remember { mutableStateOf(false) }

    fun scan() {
        // All formats and no auto-zoom: auto-zoom can over-zoom and blur the code so it never locks on.
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { code ->
                val digits = code.rawValue?.filter { it.isDigit() }.orEmpty()
                if (digits.isNotEmpty()) viewModel.lookup(digits) else viewModel.showError("That code didn't contain a product barcode. Try typing the numbers instead.")
            }
            .addOnFailureListener { viewModel.showError("The scanner couldn't start (${it.message ?: "Google Play services"}). Try search instead.") }
    }

    val scope = rememberCoroutineScope()
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    fun sendPhoto(uri: Uri) {
        scope.launch {
            val b64 = withContext(Dispatchers.Default) { encodeJpegForAi(context, uri) }
            if (b64 != null) viewModel.photo(b64) else viewModel.showError("Couldn't read that photo.")
        }
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = photoUri
        if (ok && u != null) sendPhoto(u)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) sendPhoto(uri)
    }
    fun takePhoto() {
        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
        val file = File(dir, "meal_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        photoUri = uri
        takePicture.launch(uri)
    }
    fun pickFromGallery() {
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    AddFoodSheet(
        flow = flow,
        recent = recent,
        onSearch = viewModel::search,
        onChoose = viewModel::choose,
        onScan = { viewModel.close(); scan() },
        onManual = viewModel::openManual,
        onSavePortion = { portion, grams, meal ->
            viewModel.savePortion(portion, grams, meal)
            feedback.success(Praise.food.random())
        },
        onDismiss = viewModel::close,
        onOpenDescribe = viewModel::openDescribe,
        onDescribe = viewModel::describe,
        onPhoto = { takePhoto() },
        onGallery = { pickFromGallery() },
        onChooseCandidate = viewModel::chooseCandidate,
    )
    if (managingSupps) {
        SupplementManager(
            supplements = allSupps,
            onSave = viewModel::saveSupplement,
            onDelete = viewModel::deleteSupplement,
            onDismiss = { managingSupps = false },
        )
    }

    // Welcome-screen shortcuts land here.
    val pendingAction by QuickActions.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingAction) {
        when (pendingAction) {
            QuickAction.ADD_FOOD -> { viewModel.openSearch(); QuickActions.consume(QuickAction.ADD_FOOD) }
            QuickAction.SPEAK_MEAL -> { viewModel.openVoice(); QuickActions.consume(QuickAction.SPEAK_MEAL) }
            else -> Unit
        }
    }

    val goals = state.goals.associateBy { it.nutrient }
    val isToday = state.date == LocalDate.now()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                "Fuel",
                subtitle = (if (state.trainingDay) "Training day" else "Rest day") +
                    if (isToday) "" else " · " + state.date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)),
                action = {
                    Row {
                        IconButton(onClick = { viewModel.shiftDate(-1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                        }
                        IconButton(onClick = { viewModel.shiftDate(1) }, enabled = !isToday) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                        }
                    }
                },
            )
        }
        item { com.tarang.elite.ui.components.FuelHero() }
        item {
            com.tarang.elite.ui.components.CompanionCard(
                "On a training day I nudge your carbs up to fuel the session — protein stays the anchor. Logging's one tap: barcode, photo, voice or type."
            )
        }

        if (!state.profileComplete) {
            item {
                Surface(
                    onClick = onOpenProfile,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Goals are using defaults. Complete your profile to calibrate them to you →",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item { IntakeCard(state.totals.totals, goals) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scan() }, modifier = Modifier.weight(1f).height(50.dp)) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan")
                }
                FilledTonalButton(onClick = viewModel::openSearch, modifier = Modifier.weight(1f).height(50.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Search")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = viewModel::openDescribe, modifier = Modifier.weight(1f).height(50.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Describe", maxLines = 1)
                }
                FilledTonalButton(onClick = viewModel::openVoice, modifier = Modifier.weight(1f).height(50.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Speak", maxLines = 1)
                }
                FilledTonalButton(onClick = { takePhoto() }, modifier = Modifier.weight(1f).height(50.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo", maxLines = 1)
                }
            }
        }

        item {
            NutrientGroupCard(
                title = "Heart health",
                icon = Icons.Rounded.Favorite,
                accent = Rose,
                nutrients = listOf(Nutrient.SALT, Nutrient.POTASSIUM, Nutrient.SAT_FAT, Nutrient.FIBRE, Nutrient.SUGARS),
                totals = state.totals.totals,
                known = state.totals.known,
                foodCount = state.totals.foodCount,
                goals = goals,
            )
        }

        item {
            ExpandableCard(title = "Micronutrients", subtitle = "From food only · supplements not included", accent = Violet) {
                NutrientRows(
                    listOf(Nutrient.CALCIUM, Nutrient.IRON, Nutrient.MAGNESIUM, Nutrient.VIT_C, Nutrient.VIT_D),
                    state.totals.totals, state.totals.known, state.totals.foodCount, goals,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Packaged food labels rarely list vitamins and minerals, so these totals undercount. Treat them as a floor.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { SectionLabel("Food diary") }
        item {
            FoodDiary(
                entries = state.entries,
                onEdit = viewModel::editEntry,
                onDelete = viewModel::delete,
                onAdd = viewModel::openSearch,
            )
        }

        item {
            SupplementsCard(
                rows = state.supplements,
                isToday = isToday,
                onToggle = { id, taken ->
                    viewModel.setTaken(id, taken)
                    if (taken) feedback.success(Praise.supplement.random()) else feedback.tap()
                },
                onManage = { managingSupps = true },
            )
        }

        item { SectionLabel("Plan & guide") }
        item { MealPlanCard(state.trainingDay) }
        item { FoodGuideCard() }
        item {
            HonestyLog(badFoods) {
                viewModel.logBadFood(it)
                feedback.success(Praise.honesty.random())
            }
        }
        item {
            Text(
                "Food data: Open Food Facts (openfoodfacts.org), free and open. Goals follow UK guidance and aren't medical advice.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun IntakeCard(totals: Map<Nutrient, Double>, goals: Map<Nutrient, Goal>) {
    val kcal = totals[Nutrient.KCAL] ?: 0.0
    val kcalGoal = goals[Nutrient.KCAL]?.amount ?: 2000.0
    SectionCard(art = R.drawable.motif_fuel) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${kcal.roundToInt()}", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(6.dp))
            Text(
                "/ ${kcalGoal.roundToInt()} kcal",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Spacer(Modifier.weight(1f))
            val left = (kcalGoal - kcal).roundToInt()
            Text(
                if (left >= 0) "$left left" else "${-left} over",
                style = MaterialTheme.typography.titleSmall,
                color = if (left >= 0) Emerald else ScoreMid,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        goals[Nutrient.KCAL]?.let {
            Text(it.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Bar((kcal / kcalGoal).toFloat(), MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Nutrient.PROTEIN to Emerald, Nutrient.CARBS to Cyan, Nutrient.FAT to Rose).forEach { (n, colour) ->
                val v = totals[n] ?: 0.0
                val g = goals[n]?.amount ?: 1.0
                Column(Modifier.weight(1f)) {
                    Text(n.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${v.roundToInt()} / ${g.roundToInt()} g", style = MaterialTheme.typography.titleSmall, color = colour)
                    Spacer(Modifier.height(4.dp))
                    Bar((v / g).toFloat(), colour)
                }
            }
        }
        goals[Nutrient.PROTEIN]?.let {
            Spacer(Modifier.height(8.dp))
            Text("Protein goal: ${it.note}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Bar(fraction: Float, colour: Color) {
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        color = colour,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().height(6.dp),
    )
}

@Composable
private fun NutrientGroupCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    nutrients: List<Nutrient>,
    totals: Map<Nutrient, Double>,
    known: Map<Nutrient, Int>,
    foodCount: Int,
    goals: Map<Nutrient, Goal>,
) {
    SectionCard(title = title, icon = icon, accent = accent, art = R.drawable.motif_fuel) {
        NutrientRows(nutrients, totals, known, foodCount, goals)
    }
}

/** Progress rows. Limits turn amber at 80% and red over 100%; targets fill green. */
@Composable
private fun NutrientRows(
    nutrients: List<Nutrient>,
    totals: Map<Nutrient, Double>,
    known: Map<Nutrient, Int>,
    foodCount: Int,
    goals: Map<Nutrient, Goal>,
) {
    nutrients.forEachIndexed { i, n ->
        val goal = goals[n] ?: return@forEachIndexed
        val v = totals[n] ?: 0.0
        val fraction = (v / goal.amount).toFloat()
        val colour = when (goal.kind) {
            GoalKind.TARGET -> Emerald
            GoalKind.LIMIT -> when {
                fraction > 1f -> Rose
                fraction >= 0.8f -> ScoreMid
                else -> Emerald
            }
        }
        if (i > 0) Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(n.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(
                "${formatAmount(n, v)} ${if (goal.kind == GoalKind.LIMIT) "of max" else "of"} ${formatAmount(n, goal.amount)}",
                style = MaterialTheme.typography.labelMedium,
                color = colour,
            )
        }
        Spacer(Modifier.height(4.dp))
        Bar(fraction, colour)
        val k = known[n] ?: 0
        val coverage = if (foodCount > 0 && k < foodCount) " · known for $k of $foodCount foods" else ""
        Text(
            goal.note + coverage,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun FoodDiary(
    entries: List<FoodEntryEntity>,
    onEdit: (FoodEntryEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    SectionCard {
        if (entries.isEmpty()) {
            Text(
                "Nothing logged yet. Scan a barcode or search to add food.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MealSlot.entries.forEach { slot ->
            val items = entries.filter { MealSlot.of(it.meal) == slot }
            if (items.isEmpty()) return@forEach
            val kcal = items.sumOf { it.portion()[Nutrient.KCAL] ?: 0.0 }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp)) {
                Text(slot.label.uppercase(Locale.UK), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Text("${kcal.roundToInt()} kcal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items.forEach { e ->
                val p = e.portion()
                Surface(onClick = { onEdit(e) }, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${fmt1(e.grams)} g · ${(p[Nutrient.PROTEIN] ?: 0.0).roundToInt()} g protein" +
                                    (p[Nutrient.SALT]?.let { " · ${String.format(Locale.UK, "%.1f", it)} g salt" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("${(p[Nutrient.KCAL] ?: 0.0).roundToInt()}", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { onDelete(e.id) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        TextButton(onClick = onAdd) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add food")
        }
    }
}

/* ---------------------------------------------------------------------- */

@Composable
private fun SupplementsCard(
    rows: List<SupplementRow>,
    isToday: Boolean,
    onToggle: (Long, Boolean) -> Unit,
    onManage: () -> Unit,
) {
    SectionCard(
        title = if (isToday) "Supplements today" else "Supplements",
        icon = Icons.Rounded.Medication,
        accent = Violet,
        trailing = { TextButton(onClick = onManage) { Text("Manage") } },
    ) {
        if (rows.isEmpty()) {
            Text("No supplements yet. Tap Manage to add what you take.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        rows.forEach { r ->
            val s = r.supplement
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = r.takenToday, onCheckedChange = { onToggle(s.id, it) })
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOf(s.dose, s.timing).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (s.notes.isNotBlank()) {
                        Text(s.notes, style = MaterialTheme.typography.labelSmall, color = Violet)
                    }
                }
                Text("${r.takenLast7}/7", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (rows.isNotEmpty()) {
            Text(
                "Right-hand number: days taken in the last week.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun SupplementManager(
    supplements: List<SupplementEntity>,
    onSave: (SupplementEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf<SupplementEntity?>(null) }
    val current = editing
    if (current != null) {
        var name by rememberSaveable(current.id) { mutableStateOf(current.name) }
        var dose by rememberSaveable(current.id) { mutableStateOf(current.dose) }
        var timing by rememberSaveable(current.id) { mutableStateOf(current.timing) }
        var notes by rememberSaveable(current.id) { mutableStateOf(current.notes) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (current.id == 0L) "Add supplement" else "Edit supplement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(dose, { dose = it }, label = { Text("Dose, e.g. 1 tablet / 1000 IU") }, singleLine = true)
                    OutlinedTextField(timing, { timing = it }, label = { Text("When, e.g. Morning") }, singleLine = true)
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") })
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    onSave(current.copy(name = name.trim(), dose = dose.trim(), timing = timing.trim(), notes = notes.trim()))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (current.id != 0L) {
                        TextButton(onClick = {
                            onDelete(current.id)
                            editing = null
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { editing = null }) { Text("Cancel") }
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your supplements") },
        text = {
            Column {
                supplements.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleSmall, color = if (s.active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (s.active) s.dose else "Paused", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onSave(s.copy(active = !s.active)) }) { Text(if (s.active) "Pause" else "Resume") }
                        TextButton(onClick = { editing = s }) { Text("Edit") }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                editing = SupplementEntity(0, "", "", "", "", true, (supplements.maxOfOrNull { it.sortOrder } ?: 0) + 1)
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

/* ---------------------------------------------------------------------- */

@Composable
private fun MealPlanCard(trainingDay: Boolean) {
    val targets = if (trainingDay) NutritionLibrary.workoutDayTargets else NutritionLibrary.restDayTargets
    val meals = if (trainingDay) NutritionLibrary.workoutDayMeals else NutritionLibrary.restDayMeals
    ExpandableCard(
        title = "${if (trainingDay) "Training" else "Rest"} day meal plan",
        subtitle = "${targets.protein} protein · ${meals.size} meals",
        accent = Emerald,
    ) {
        meals.forEach { meal ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Row {
                    Text(meal.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(meal.protein, style = MaterialTheme.typography.labelMedium, color = Emerald)
                }
                Text(meal.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(meal.items, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun FoodGuideCard() {
    ExpandableCard(title = "Food guide", subtitle = "Eat often · in moderation · limit", accent = Cyan) {
        Text("EAT REGULARLY", style = MaterialTheme.typography.labelMedium, color = Emerald)
        NutritionLibrary.goodFoods.forEach { Text("${it.name} · ${it.portion}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
        Spacer(Modifier.height(8.dp))
        Text("IN MODERATION", style = MaterialTheme.typography.labelMedium, color = ScoreMid)
        NutritionLibrary.okayFoods.forEach { Text("${it.name} · ${it.portion}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
        Spacer(Modifier.height(8.dp))
        Text("LIMIT", style = MaterialTheme.typography.labelMedium, color = Rose)
        NutritionLibrary.avoidFoods.forEach { Text("${it.name}: ${it.reason}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
    }
}

@Composable
private fun HonestyLog(recent: List<BadFoodEntity>, onLog: (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    SectionCard(title = "Honesty log", icon = Icons.Rounded.EditNote, accent = Rose, art = R.drawable.motif_coach) {
        Text("Log slips, no judgement.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("What did you have?") }, singleLine = true)
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onLog(input); input = "" }) { Text("Log") }
        }
        recent.take(5).forEach { e ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(e.food, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text("${e.date} ${e.time}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
