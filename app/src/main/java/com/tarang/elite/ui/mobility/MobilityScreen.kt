package com.tarang.elite.ui.mobility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.data.db.NiggleEntity
import com.tarang.elite.ui.components.ExpandableCard
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.theme.Clay
import com.tarang.elite.ui.theme.Fern
import com.tarang.elite.ui.theme.Gold
import kotlinx.coroutines.launch

private val AREAS = listOf(
    "Neck", "Right shoulder", "Left shoulder", "Upper back",
    "Lower back", "Hips", "Right knee", "Left knee", "Hamstrings", "Ankles",
)
private val SEVERITY = listOf("Niggle", "Sore", "Injury")

private fun severityColor(s: Int): Color = when (s) {
    3 -> Clay
    2 -> Gold
    else -> Fern
}

private data class Routine(val title: String, val forAreas: List<String>, val steps: List<String>)

private val ROUTINES = listOf(
    Routine(
        "Shoulders & upper back", listOf("Right shoulder", "Left shoulder", "Upper back", "Neck"),
        listOf(
            "Cross-body shoulder stretch — 30s each side",
            "Doorway pec stretch — 30s",
            "Band pull-aparts — 2 × 15",
            "Thread-the-needle — 5 each side",
            "Slow neck half-circles — 1 min",
        ),
    ),
    Routine(
        "Hips & lower back", listOf("Lower back", "Hips", "Hamstrings"),
        listOf(
            "90/90 hip switches — 8 each side",
            "Cat–cow — 1 min",
            "Half-kneeling hip-flexor stretch — 30s each",
            "Seated hamstring stretch — 30s each",
            "Glute bridge — 2 × 12",
        ),
    ),
    Routine(
        "Full reset", listOf("Right knee", "Left knee", "Ankles"),
        listOf(
            "World's greatest stretch — 5 each side",
            "Ankle rocks — 10 each side",
            "Deep squat hold — 1 min",
            "Standing quad stretch — 30s each",
            "Box breathing to finish — 2 min",
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MobilityScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as TarangApp
    val repo = app.container.niggles
    val scope = rememberCoroutineScope()
    val niggles by repo.all().collectAsStateWithLifecycle(initialValue = emptyList())
    val active = niggles.filter { it.active }
    val activeAreas = active.map { it.area }.toSet()

    var adding by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Mobility & niggles") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionLabel("What's bothering you") }

            if (active.isEmpty() && !adding) {
                item {
                    SectionCard {
                        Text("Nothing flagged", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "When something feels off — a tight shoulder, a sore back — log it here. Your coach will work around it and point you to the right mobility work.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { adding = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log a niggle")
                        }
                    }
                }
            } else {
                items(active, key = { it.id }) { n ->
                    NiggleRow(
                        n = n,
                        onResolve = { scope.launch { repo.setActive(n.id, false) } },
                        onDelete = { scope.launch { repo.delete(n.id) } },
                    )
                }
                if (!adding) {
                    item {
                        TextButton(onClick = { adding = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log another")
                        }
                    }
                }
            }

            if (adding) {
                item {
                    AddNiggleCard(
                        onCancel = { adding = false },
                        onSave = { area, severity, note ->
                            scope.launch { repo.add(area, severity, note) }
                            adding = false
                        },
                    )
                }
            }

            item { SectionLabel("Mobility routines", modifier = Modifier.padding(top = 10.dp)) }
            ROUTINES.forEach { r ->
                item {
                    val recommended = r.forAreas.any { it in activeAreas }
                    ExpandableCard(
                        title = r.title,
                        subtitle = if (recommended) "Recommended for what you've flagged" else "${r.steps.size} moves",
                        accent = if (recommended) Fern else MaterialTheme.colorScheme.primary,
                        initiallyExpanded = recommended,
                    ) {
                        r.steps.forEach { step ->
                            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                                Text("•  ", color = Fern)
                                Text(step, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Resolved history, if any.
            val resolved = niggles.filterNot { it.active }
            if (resolved.isNotEmpty()) {
                item { SectionLabel("Cleared", modifier = Modifier.padding(top = 10.dp)) }
                item {
                    SectionCard {
                        resolved.take(8).forEach { n ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Fern, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(n.area, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { scope.launch { repo.setActive(n.id, true) } }) { Text("Reopen") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NiggleRow(n: NiggleEntity, onResolve: () -> Unit, onDelete: () -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(8.dp), color = severityColor(n.severity).copy(alpha = 0.18f)) {
                Text(
                    SEVERITY.getOrElse(n.severity - 1) { "Niggle" },
                    style = MaterialTheme.typography.labelMedium,
                    color = severityColor(n.severity),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(n.area, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (n.note.isNotBlank()) {
            Text(
                n.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = onResolve, modifier = Modifier.fillMaxWidth().height(46.dp)) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Mark cleared")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddNiggleCard(onCancel: () -> Unit, onSave: (String, Int, String) -> Unit) {
    var area by remember { mutableStateOf("") }
    var custom by remember { mutableStateOf("") }
    var severity by remember { mutableIntStateOf(1) }
    var note by remember { mutableStateOf("") }
    val chosenArea = area.ifBlank { custom.trim() }

    SectionCard(title = "Log a niggle") {
        Text("Where?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
            AREAS.forEach { a ->
                FilterChip(selected = area == a, onClick = { area = if (area == a) "" else a; custom = "" }, label = { Text(a) })
            }
        }
        OutlinedTextField(
            value = custom,
            onValueChange = { custom = it; area = "" },
            label = { Text("Or type somewhere else") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )

        Spacer(Modifier.height(10.dp))
        Text("How bad?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SEVERITY.forEachIndexed { i, label ->
                FilterChip(selected = severity == i + 1, onClick = { severity = i + 1 }, label = { Text(label) })
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional) — e.g. worse overhead") },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(
                onClick = { if (chosenArea.isNotBlank()) onSave(chosenArea, severity, note.trim()) },
                enabled = chosenArea.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) { Text("Save") }
        }
    }
}
