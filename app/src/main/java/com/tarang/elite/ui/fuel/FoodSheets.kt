package com.tarang.elite.ui.fuel

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarang.elite.data.food.FoodProduct
import com.tarang.elite.data.food.MealSlot
import com.tarang.elite.domain.Nutrient
import com.tarang.elite.ui.components.BrandToggle
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

/** Hosts whichever step of the add-food flow is active. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodSheet(
    flow: AddFlow,
    recent: List<FoodProduct>,
    onSearch: (String) -> Unit,
    onChoose: (FoodProduct) -> Unit,
    onScan: () -> Unit,
    onManual: (String?) -> Unit,
    onSavePortion: (AddFlow.Portion, Double, MealSlot) -> Unit,
    onDismiss: () -> Unit,
    onOpenDescribe: () -> Unit,
    onDescribe: (String) -> Unit,
    onPhoto: () -> Unit,
    onGallery: () -> Unit,
    onChooseCandidate: (AddFlow.AiResults, Int) -> Unit,
) {
    if (flow == AddFlow.Closed) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp),
        ) {
            when (flow) {
                is AddFlow.Searching -> SearchContent(flow, recent, onSearch, onChoose, onScan, onManual, onOpenDescribe, onPhoto)
                is AddFlow.Describe -> DescribeContent(flow, onDescribe, onPhoto, onGallery)
                is AddFlow.Analysing -> Status(flow.message, loading = true)
                is AddFlow.AiResults -> AiResultsContent(flow, onChooseCandidate, onDismiss)
                is AddFlow.LookingUp -> Status("Looking up ${flow.barcode}…", loading = true)
                is AddFlow.NotFound -> {
                    Status("Barcode ${flow.barcode} isn't in Open Food Facts yet.")
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onManual(flow.barcode) }, modifier = Modifier.fillMaxWidth()) { Text("Enter it from the label") }
                    TextButton(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Scan again") }
                }
                is AddFlow.Error -> {
                    Status(flow.message)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Try scanning again") }
                    OutlinedButton(onClick = { onManual(null) }, modifier = Modifier.fillMaxWidth()) { Text("Add manually instead") }
                }
                is AddFlow.Portion -> PortionContent(flow, onSavePortion)
                is AddFlow.Manual -> ManualContent(flow.barcode) { product -> onChoose(product) }
                AddFlow.Closed -> Unit
            }
        }
    }
}

@Composable
private fun Status(text: String, loading: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(14.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SearchContent(
    flow: AddFlow.Searching,
    recent: List<FoodProduct>,
    onSearch: (String) -> Unit,
    onChoose: (FoodProduct) -> Unit,
    onScan: () -> Unit,
    onManual: (String?) -> Unit,
    onOpenDescribe: () -> Unit,
    onPhoto: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf(flow.query) }
    Text("Add food", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Food name or barcode number") },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = { onSearch(query) }) { Icon(Icons.Rounded.Search, contentDescription = "Search") }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "Scanner won't read it? Type the numbers under the barcode.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onScan, modifier = Modifier.weight(1f)) { Text("Scan barcode") }
        OutlinedButton(onClick = { onManual(null) }, modifier = Modifier.weight(1f)) { Text("Enter manually") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onOpenDescribe, modifier = Modifier.weight(1f)) { Text("Describe meal") }
        OutlinedButton(onClick = onPhoto, modifier = Modifier.weight(1f)) { Text("Photo") }
    }

    val showingResults = flow.query.isNotBlank()
    val list = if (showingResults) flow.results else recent
    when {
        flow.loading -> Status("Searching Open Food Facts…", loading = true)
        flow.message != null -> Text(flow.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
        else -> {
            Text(
                if (showingResults) "RESULTS" else if (recent.isNotEmpty()) "RECENT" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            )
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(list) { p -> ProductRow(p, onClick = { onChoose(p) }) }
            }
        }
    }
}

@Composable
private fun ProductRow(p: FoodProduct, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(
                        p.brand.ifBlank { null } ?: p.source.takeIf { it.startsWith("Home") },
                        p.per100[Nutrient.PROTEIN]?.let { "${fmt1(it)} g protein" },
                    ).joinToString(" · ") + " per 100 g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text("${p.per100[Nutrient.KCAL]?.roundToInt() ?: "–"} kcal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortionContent(flow: AddFlow.Portion, onSave: (AddFlow.Portion, Double, MealSlot) -> Unit) {
    val p = flow.product
    val defaultGrams = flow.grams ?: p.servingGrams ?: 100.0
    var gramsText by rememberSaveable(p.name, flow.editingId) { mutableStateOf(fmt1(defaultGrams)) }
    var meal by rememberSaveable(p.name, flow.editingId) { mutableStateOf(flow.meal ?: MealSlot.forHour(LocalTime.now().hour)) }
    val grams = gramsText.toDoubleOrNull()?.takeIf { it > 0 && it <= 5000 }

    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text(p.name, style = MaterialTheme.typography.headlineSmall)
        Text(
            listOfNotNull(p.brand.ifBlank { null }, p.source).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        p.note?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(14.dp))
        if (p.portions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                p.portions.forEach { (label, g) ->
                    FilterChip(
                        selected = gramsText.toDoubleOrNull() == g,
                        onClick = { gramsText = fmt1(g) },
                        label = { Text("$label · ${fmt1(g)} g") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = gramsText,
                onValueChange = { v -> gramsText = v.filter { it.isDigit() || it == '.' }.take(6) },
                label = { Text("Amount (g / ml)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            if (p.portions.isEmpty()) {
                p.servingGrams?.let { s ->
                    OutlinedButton(onClick = { gramsText = fmt1(s) }) { Text(p.servingLabel?.take(14) ?: "1 serving") }
                }
            }
            OutlinedButton(onClick = { gramsText = "100" }) { Text("100 g") }
        }
        Spacer(Modifier.height(12.dp))
        BrandToggle(
            options = MealSlot.entries.map { it.label },
            selectedIndex = MealSlot.entries.indexOf(meal),
            onSelect = { meal = MealSlot.entries[it] },
        )
        Spacer(Modifier.height(14.dp))

        val factor = (grams ?: 0.0) / 100.0
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("THIS PORTION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                val known = Nutrient.entries.filter { p.per100.containsKey(it) }
                known.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        pair.forEach { n ->
                            Row(Modifier.weight(1f)) {
                                Text(n.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text(formatAmount(n, p.per100.getValue(n) * factor), style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.width(12.dp))
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                val missing = Nutrient.entries.filter { it.micro && !p.per100.containsKey(it) }
                if (missing.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Not on the label/database: " + missing.joinToString { it.label.lowercase(Locale.UK) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { grams?.let { onSave(flow, it, meal) } },
            enabled = grams != null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (flow.editingId != null) "Update" else "Add to ${meal.label.lowercase(Locale.UK)}") }
    }
}

@Composable
private fun DescribeContent(flow: AddFlow.Describe, onDescribe: (String) -> Unit, onPhoto: () -> Unit, onGallery: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(flow.text) }
    var heardByVoice by rememberSaveable { mutableStateOf(false) }
    var voiceUnavailable by rememberSaveable { mutableStateOf(false) }
    var autoListened by rememberSaveable { mutableStateOf(false) }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            ?.replaceFirstChar { it.titlecase(Locale.UK) }
        if (result.resultCode == Activity.RESULT_OK && !heard.isNullOrBlank()) {
            text = if (text.isBlank()) heard else "${text.trimEnd()}, $heard"
            heardByVoice = true
        }
    }
    fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-GB")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "What did you eat?")
            // Meals are often a list; give the speaker room to pause between items.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2_500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2_500L)
        }
        try {
            speech.launch(intent)
        } catch (e: ActivityNotFoundException) {
            voiceUnavailable = true
        }
    }
    LaunchedEffect(flow.listen) {
        if (flow.listen && !autoListened) { autoListened = true; listen() }
    }

    Text("Describe your meal", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Type it or tap the mic and say it, e.g. \"2 rotli with ghee, a bowl of bateta nu shaak and some kadhi\". The AI estimates each item and gives portion options.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text("What did you eat?") },
        minLines = 2,
        trailingIcon = {
            IconButton(onClick = { listen() }) {
                Icon(Icons.Rounded.Mic, contentDescription = "Speak your meal", tint = MaterialTheme.colorScheme.primary)
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    if (heardByVoice) {
        Text(
            "Check any dish names it misheard, then Estimate. Tap the mic again to add more.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    if (voiceUnavailable) {
        Text(
            "Voice input isn't available on this phone. Check the Google app is installed and enabled.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { listen() }, modifier = Modifier.height(50.dp)) {
            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (text.isBlank()) "Speak" else "Add more")
        }
        Button(onClick = { onDescribe(text) }, enabled = text.isNotBlank(), modifier = Modifier.weight(1f).height(50.dp)) { Text("Estimate") }
    }
    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPhoto, modifier = Modifier.weight(1f)) { Text("Take photo") }
        OutlinedButton(onClick = onGallery, modifier = Modifier.weight(1f)) { Text("From gallery") }
    }
}

@Composable
private fun AiResultsContent(flow: AddFlow.AiResults, onChoose: (AddFlow.AiResults, Int) -> Unit, onDone: () -> Unit) {
    Text("Is it this?", style = MaterialTheme.typography.headlineSmall)
    flow.summary?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    Text(
        "Tap each item to confirm the portion and add it. Alternatives for the same item share a number; pick one.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 6.dp),
    )
    LazyColumn(Modifier.heightIn(max = 440.dp)) {
        items(flow.items.size) { i ->
            val p = flow.items[i]
            val added = i in flow.added
            Surface(
                onClick = { if (!added) onChoose(flow, i) },
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOfNotNull(p.note, p.servingGrams?.let { "~${fmt1(it)} g" }).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (added) {
                        Text("Added ✓", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    } else {
                        Text("${p.per100[Nutrient.KCAL]?.let { k -> ((k * (p.servingGrams ?: 100.0)) / 100).roundToInt() } ?: "–"} kcal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        }
    }
    Spacer(Modifier.height(10.dp))
    OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text(if (flow.added.isEmpty()) "Cancel" else "Done") }
    Text("AI estimates for home cooking; real values depend on recipe and portion.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun ManualContent(barcode: String?, onDone: (FoodProduct) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val fields = listOf(Nutrient.KCAL, Nutrient.PROTEIN, Nutrient.CARBS, Nutrient.FAT, Nutrient.SUGARS, Nutrient.SAT_FAT, Nutrient.FIBRE, Nutrient.SALT)
    val values = fields.map { n -> n to rememberSaveable(n.name) { mutableStateOf("") } }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Enter from the label", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Use the per 100 g column. Leave blanks if not listed; you'll choose the amount next.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(name, { name = it }, label = { Text("Food name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        values.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (n, state) ->
                    OutlinedTextField(
                        value = state.value,
                        onValueChange = { v -> state.value = v.filter { it.isDigit() || it == '.' }.take(7) },
                        label = { Text("${n.label} (${n.unit})", maxLines = 1) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        val kcal = values.first().second.value.toDoubleOrNull()
        Button(
            onClick = {
                val per100 = values.mapNotNull { (n, s) -> s.value.toDoubleOrNull()?.let { n to it } }.toMap()
                onDone(FoodProduct(barcode, name.trim(), "", null, null, per100, "Manual"))
            },
            enabled = name.isNotBlank() && kcal != null,
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp),
        ) { Text("Next: choose amount") }
        Box(Modifier.height(4.dp))
    }
}

fun fmt1(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else String.format(Locale.UK, "%.1f", d)

fun formatAmount(n: Nutrient, v: Double): String = when {
    n == Nutrient.KCAL -> "${v.roundToInt()} kcal"
    n.unit == "g" && v < 10 -> "${String.format(Locale.UK, "%.1f", v)} g"
    n.unit == "µg" -> "${String.format(Locale.UK, "%.1f", v)} µg"
    else -> "${v.roundToInt()} ${n.unit}"
}
