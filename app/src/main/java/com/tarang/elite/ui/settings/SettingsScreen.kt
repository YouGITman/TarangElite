package com.tarang.elite.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.data.settings.WaterMode
import com.tarang.elite.ui.components.IconTile
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.components.SectionLabel
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.Violet
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenTour: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as TarangApp
    val repo = app.container.settings
    val settings by repo.settings.collectAsStateWithLifecycle()
    val maskedKey by app.container.keyVault.masked.collectAsStateWithLifecycle()
    val version = remember(app) {
        runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrNull() ?: "—"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionLabel("You") }
            item {
                NavRow(Icons.Rounded.Tune, Emerald, "Your setup",
                    "Switch app modules on or off. The app adapts to what you turn on.", onOpenSetup)
            }
            item {
                NavRow(Icons.Rounded.Person, MaterialTheme.colorScheme.primary, "Profile",
                    "Age, height, weight and goal. These drive your calorie and protein targets.", onOpenProfile)
            }
            item {
                NavRow(Icons.Rounded.NotificationsNone, Violet, "Reminders",
                    "Workout, meditation and check-in nudges", onOpenReminders)
            }
            item {
                NavRow(Icons.Rounded.AutoAwesome, Emerald, "AI coach",
                    if (maskedKey != null) "Key saved ($maskedKey). Tap the key icon in the coach to change it or the model."
                    else "No API key yet. Open the coach and tap the key icon to add one.",
                    onOpenCoach)
            }

            item {
                val cloud by app.container.cloudSession.account.collectAsStateWithLifecycle()
                NavRow(Icons.Rounded.CloudSync, Cyan, "Cloud backup & portal",
                    cloud?.let { "On · ${it.email}" } ?: "Off. Back up automatically and view your data online.",
                    onOpenCloud)
            }

            item { SectionLabel("Water target", modifier = Modifier.padding(top = 10.dp)) }
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.WaterDrop, Cyan, size = 36)
                        Spacer(Modifier.width(12.dp))
                        Text("Daily target", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WaterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.waterMode == mode,
                                onClick = { repo.update { it.copy(waterMode = mode) } },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                    if (settings.waterMode == WaterMode.SMART) {
                        Text(
                            "Set from your body weight, 2.0 to 2.5 L of drinks, plus 0.5 L once you train or Garmin logs a session. Food provides the rest of your water.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    } else {
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2000, 2500, 3000, 3500).forEach { ml ->
                                FilterChip(
                                    selected = settings.fixedWaterMl == ml,
                                    onClick = { repo.update { it.copy(fixedWaterMl = ml) } },
                                    label = { Text(String.format(Locale.UK, "%.1f L", ml / 1000f)) },
                                )
                            }
                        }
                    }
                }
            }

            item { SectionLabel("Help & updates", modifier = Modifier.padding(top = 10.dp)) }
            item {
                NavRow(Icons.Rounded.NewReleases, MaterialTheme.colorScheme.primary, "What's new",
                    "You're on v$version. See what changed in each update.", onOpenWhatsNew)
            }
            item {
                NavRow(Icons.Rounded.Slideshow, Cyan, "Welcome tour",
                    "The six-screen introduction to the app", onOpenTour)
            }
            item {
                NavRow(Icons.AutoMirrored.Rounded.MenuBook, Emerald, "How to use",
                    "Step-by-step instructions for every part of the app", onOpenGuide)
            }

            item { SectionLabel("How things work", modifier = Modifier.padding(top = 10.dp)) }
            item {
                InfoCard(Icons.Rounded.LocalFireDepartment, MaterialTheme.colorScheme.primary, "Streak",
                    "A day counts when you check in, log a workout, or Garmin records a session. One missed day is forgiven; two in a row resets it.")
            }
            item {
                InfoCard(Icons.Rounded.Shield, Emerald, "Your data",
                    "Everything is stored on this phone. Only the summaries you send to the AI coach leave it, and your API key is encrypted in the phone's secure hardware.")
            }

            item {
                Text(
                    "Elite $version",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint, size = 36)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoCard(icon: ImageVector, tint: androidx.compose.ui.graphics.Color, title: String, body: String) {
    SectionCard {
        Row(verticalAlignment = Alignment.Top) {
            IconTile(icon, tint, size = 36)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
