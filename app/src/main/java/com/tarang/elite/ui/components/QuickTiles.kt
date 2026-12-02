package com.tarang.elite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarang.elite.ui.navigation.QuickAction
import com.tarang.elite.ui.navigation.QuickActions
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.GymBlue
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.Violet

/** One shortcut: [label] for roomy layouts, [short] for compact rows. */
data class QuickShortcut(
    val action: QuickAction,
    val label: String,
    val short: String,
    val icon: ImageVector,
    val tint: Color,
)

/** The same six shortcuts everywhere (welcome screen and Today). */
@Composable
fun quickShortcuts(): List<QuickShortcut> = listOf(
    QuickShortcut(QuickAction.ADD_FOOD, "Add food", "Add food", Icons.Rounded.Restaurant, MaterialTheme.colorScheme.primary),
    QuickShortcut(QuickAction.SPEAK_MEAL, "Speak a meal", "Speak meal", Icons.Rounded.Mic, Emerald),
    QuickShortcut(QuickAction.WATER, "+250 ml water", "+250 ml", Icons.Rounded.WaterDrop, Cyan),
    QuickShortcut(QuickAction.TRAIN, "Train", "Train", Icons.Rounded.FitnessCenter, GymBlue),
    QuickShortcut(QuickAction.BREATHE, "Breathe", "Breathe", Icons.Rounded.SelfImprovement, Violet),
    QuickShortcut(QuickAction.COACH, "Ask coach", "Coach", Icons.Rounded.AutoAwesome, Rose),
)

/** Compact 3 × 2 grid for the top of Today: icon beside a short label, ~124 dp tall in total. */
@Composable
fun QuickTilesGrid(modifier: Modifier = Modifier) {
    val feedback = rememberFeedback()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        quickShortcuts().chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { s ->
                    Surface(
                        onClick = {
                            feedback.tap()
                            QuickActions.fire(s.action)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, s.tint.copy(alpha = 0.22f)),
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(s.tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(s.icon, contentDescription = null, tint = s.tint, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                s.short,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Roomy tile used on the welcome screen: icon above full label. */
@Composable
fun QuickTileLarge(s: QuickShortcut, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, s.tint.copy(alpha = 0.22f)),
        modifier = modifier.height(96.dp),
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(s.tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(s.icon, contentDescription = null, tint = s.tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                s.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
