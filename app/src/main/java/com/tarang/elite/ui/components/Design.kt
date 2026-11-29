package com.tarang.elite.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.Place
import com.tarang.elite.ui.theme.GymBlue
import com.tarang.elite.ui.theme.HomeGreen
import com.tarang.elite.ui.theme.Violet

/* ---------------------------------------------------------------------- */
/* Screen structure                                                        */
/* ---------------------------------------------------------------------- */

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        action?.invoke()
    }
}

/** Small uppercase label that introduces a group of cards. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/* ---------------------------------------------------------------------- */
/* Place / kind visuals                                                    */
/* ---------------------------------------------------------------------- */

fun placeColor(place: Place): Color = when (place) {
    Place.HOME -> HomeGreen
    Place.GYM -> GymBlue
}

fun placeIcon(place: Place): ImageVector = when (place) {
    Place.HOME -> Icons.Rounded.Home
    Place.GYM -> Icons.Rounded.FitnessCenter
}

fun kindIcon(kind: DayKind): ImageVector = when (kind) {
    DayKind.WORKOUT -> Icons.Rounded.FitnessCenter
    DayKind.CLASS -> Icons.Rounded.Groups
    DayKind.REST -> Icons.Rounded.Bedtime
}

@Composable
fun kindColor(kind: DayKind): Color = when (kind) {
    DayKind.WORKOUT -> MaterialTheme.colorScheme.primary
    DayKind.CLASS -> GymBlue
    DayKind.REST -> Violet
}

@Composable
fun PlaceBadge(place: Place, modifier: Modifier = Modifier) {
    val colour = placeColor(place)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = colour.copy(alpha = 0.14f),
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(placeIcon(place), contentDescription = null, tint = colour, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(place.label, style = MaterialTheme.typography.labelSmall, color = colour)
        }
    }
}

/** Rounded icon tile used at the start of list rows. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Int = 42) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = tint.copy(alpha = 0.15f),
        modifier = modifier.size(size.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size * 0.5f).dp))
        }
    }
}

/* ---------------------------------------------------------------------- */
/* Inputs                                                                  */
/* ---------------------------------------------------------------------- */

data class PickerOption<T>(val value: T, val label: String, val supporting: String? = null)

/** Field-style dropdown that avoids the experimental ExposedDropdownMenu APIs. */
@Composable
fun <T> PickerField(
    label: String,
    selectedLabel: String,
    options: List<PickerOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        Surface(
            onClick = { open = true },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        selectedLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(Icons.Rounded.ExpandMore, contentDescription = null)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(option.label)
                            if (option.supporting != null) {
                                Text(
                                    option.supporting,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    onClick = {
                        open = false
                        onSelect(option.value)
                    },
                )
            }
        }
    }
}
