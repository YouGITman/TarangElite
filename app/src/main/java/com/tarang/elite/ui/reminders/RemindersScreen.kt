package com.tarang.elite.ui.reminders

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.db.ReminderEntity
import com.tarang.elite.data.reminders.ReminderDays
import com.tarang.elite.data.reminders.ReminderNotifications
import com.tarang.elite.data.reminders.ReminderScheduler
import com.tarang.elite.ui.components.IconTile
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.Violet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val presets = listOf(
    "Blood pressure reading",
    "Morning check-in",
    "Take supplements",
    "Take iron (away from magnesium)",
    "Drink water",
    "Evening meditation",
    "Wind down for bed",
)

class RemindersViewModel(private val scheduler: ReminderScheduler) : ViewModel() {

    val reminders: StateFlow<List<ReminderEntity>> = scheduler.reminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(reminder: ReminderEntity) {
        viewModelScope.launch { scheduler.save(reminder) }
    }

    fun setEnabled(reminder: ReminderEntity, enabled: Boolean) {
        // Re-enabling a finished 7-day reminder starts a fresh 7 days.
        val expired = reminder.endDate?.let { runCatching { LocalDate.parse(it).isBefore(LocalDate.now()) }.getOrDefault(true) } == true
        save(
            reminder.copy(
                enabled = enabled,
                endDate = if (enabled && expired) LocalDate.now().plusDays(7).toString() else reminder.endDate,
            ),
        )
    }

    fun delete(id: Long) {
        viewModelScope.launch { scheduler.delete(id) }
    }

    /** Two gentle reminders, morning and evening, for seven days. */
    fun addBloodPressureWeek() {
        val end = LocalDate.now().plusDays(7).toString()
        viewModelScope.launch {
            scheduler.save(ReminderEntity(0, "Blood pressure — morning reading", 7, 30, ReminderDays.EVERY_DAY, true, true, end))
            scheduler.save(ReminderEntity(0, "Blood pressure — evening reading", 18, 30, ReminderDays.EVERY_DAY, true, true, end))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(onBack: () -> Unit) {
    val viewModel = appViewModel { app: TarangApp -> RemindersViewModel(app.container.reminders) }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }

    // Re-check notification permission whenever the screen resumes (e.g. back from Settings).
    var canPost by remember { mutableStateOf(ReminderNotifications.canPost(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            canPost = ReminderNotifications.canPost(context)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canPost = it
    }
    fun askPermissionIfNeeded() {
        if (!canPost && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    editing?.let { r ->
        ReminderEditorSheet(
            initial = r,
            onDismiss = { editing = null },
            onSave = {
                viewModel.save(it)
                editing = null
                askPermissionIfNeeded()
            },
            onDelete = if (r.id != 0L) {
                {
                    viewModel.delete(r.id)
                    editing = null
                }
            } else null,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reminders") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { editing = newReminder() }) { Icon(Icons.Rounded.Add, contentDescription = "Add reminder") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!canPost) {
                item {
                    SectionCard(title = "Notifications are off", icon = Icons.Rounded.NotificationsOff, accent = Rose) {
                        Text(
                            "Reminders can't appear until you allow notifications for Tarang Elite.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { askPermissionIfNeeded() }) { Text("Allow") }
                            OutlinedButton(onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                )
                            }) { Text("Open settings") }
                        }
                    }
                }
            }

            if (reminders.none { it.title.startsWith("Blood pressure") && it.enabled }) {
                item {
                    Surface(
                        onClick = {
                            viewModel.addBloodPressureWeek()
                            askPermissionIfNeeded()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = Rose.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconTile(Icons.Rounded.MonitorHeart, Rose)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Blood pressure week", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Silent reminders at 07:30 and 18:30 for 7 days, then they switch off",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Rounded.Add, contentDescription = "Add", tint = Rose)
                        }
                    }
                }
            }

            item { SectionLabel("Your reminders") }

            if (reminders.isEmpty()) {
                item {
                    Text(
                        "None yet. Tap + to add one with your own title and time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
            items(reminders, key = { it.id }) { r ->
                ReminderRow(r, onClick = { editing = r }, onToggle = { viewModel.setEnabled(r, it) })
            }
            item {
                OutlinedButton(onClick = { editing = newReminder() }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("New reminder")
                }
            }
        }
    }
}

private fun newReminder() = ReminderEntity(
    id = 0, title = "", hour = 8, minute = 0, daysMask = ReminderDays.EVERY_DAY,
    enabled = true, gentle = true, endDate = null,
)

private fun timeText(hour: Int, minute: Int) = String.format(Locale.UK, "%02d:%02d", hour, minute)

@Composable
private fun ReminderRow(r: ReminderEntity, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val next = if (r.enabled) ReminderScheduler.nextTrigger(r, LocalDateTime.now()) else null
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    timeText(r.hour, r.minute),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (r.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(r.title, style = MaterialTheme.typography.titleSmall)
                val bits = buildList {
                    add(ReminderDays.describe(r.daysMask))
                    if (r.gentle) add("Silent")
                    r.endDate?.let {
                        add("until " + LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)))
                    }
                    if (r.enabled && next == null) add("Finished")
                }
                Text(
                    bits.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = r.enabled && next != null, onCheckedChange = onToggle)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderEditorSheet(
    initial: ReminderEntity,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var mask by rememberSaveable { mutableIntStateOf(initial.daysMask) }
    var gentle by rememberSaveable { mutableStateOf(initial.gentle) }
    var limited by rememberSaveable { mutableStateOf(initial.endDate != null) }
    val time = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)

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
            Text(if (initial.id == 0L) "New reminder" else "Edit reminder", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                placeholder = { Text("Anything you like") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { p ->
                    FilterChip(selected = title == p, onClick = { title = p }, label = { Text(p) })
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                TimeInput(state = time)
            }

            Column {
                Text("Days", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    (1..7).forEach { d ->
                        val on = ReminderDays.has(mask, d)
                        Surface(
                            onClick = { mask = ReminderDays.toggle(mask, d) },
                            shape = MaterialTheme.shapes.small,
                            color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).height(40.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "MTWTFSS"[d - 1].toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            ToggleRow("Silent", "Shows quietly in the notification shade, no sound or pop-up", gentle) { gentle = it }
            ToggleRow("Only for the next 7 days", "Handy for a one-week check, then it switches itself off", limited) { limited = it }

            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim().ifBlank { "Reminder" },
                            hour = time.hour,
                            minute = time.minute,
                            daysMask = mask,
                            enabled = true,
                            gentle = gentle,
                            endDate = if (limited) (initial.endDate ?: LocalDate.now().plusDays(7).toString()) else null,
                        ),
                    )
                },
                enabled = mask != 0,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save reminder") }

            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete reminder", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange, colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = Violet))
    }
}
