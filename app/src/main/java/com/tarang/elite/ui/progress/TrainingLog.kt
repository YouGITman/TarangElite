package com.tarang.elite.ui.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarang.elite.data.db.SyncedActivityEntity
import com.tarang.elite.data.db.WorkoutLogEntity
import com.tarang.elite.ui.components.IconTile
import com.tarang.elite.ui.components.SectionCard
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** One row in the training log: a session you logged, a Garmin recording, or both merged. */
data class TrainingEntry(
    val date: LocalDate,
    val sortKey: Long,
    val title: String,
    val completed: Int?,
    val total: Int?,
    val garmin: SyncedActivityEntity?,
)

object TrainingLog {

    /**
     * Merges app-logged sessions with Garmin sessions so the same workout never appears twice.
     * On each day, every logged session claims the Garmin recording that finished closest to
     * when it was logged; any Garmin sessions left over appear on their own.
     */
    fun build(logs: List<WorkoutLogEntity>, activities: List<SyncedActivityEntity>): List<TrainingEntry> {
        val zone = ZoneId.systemDefault()
        val uniqueLogs = logs
            .groupBy { it.date to it.workoutName }
            .map { (_, group) -> group.maxBy { it.timestamp } }
        val logsByDate = uniqueLogs.groupBy { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        val actsByDate = activities.groupBy { Instant.ofEpochMilli(it.startMillis).atZone(zone).toLocalDate() }

        val dates = (logsByDate.keys.filterNotNull() + actsByDate.keys).toSet()
        val entries = mutableListOf<TrainingEntry>()
        for (date in dates) {
            val pool = actsByDate[date].orEmpty().toMutableList()
            logsByDate[date].orEmpty().sortedBy { it.timestamp }.forEach { log ->
                val match = pool.minByOrNull { abs(it.endMillis - log.timestamp) }
                if (match != null) pool.remove(match)
                entries += TrainingEntry(date, log.timestamp, log.workoutName, log.completed, log.total, match)
            }
            pool.forEach { a ->
                entries += TrainingEntry(date, a.startMillis, a.title, null, null, a)
            }
        }
        return entries.sortedByDescending { it.sortKey }
    }
}

@Composable
fun TrainingLogCard(entries: List<TrainingEntry>, onOpenGarmin: (SyncedActivityEntity) -> Unit) {
    val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)
    SectionCard {
        entries.forEachIndexed { index, e ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            val g = e.garmin
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(if (g != null) Modifier.clickable { onOpenGarmin(g) } else Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val loggedInApp = e.completed != null
                IconTile(
                    if (loggedInApp) Icons.Rounded.FitnessCenter else Icons.Rounded.Watch,
                    if (loggedInApp) Emerald else Cyan,
                    size = 36,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        e.date.format(dateFmt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (e.completed != null && e.total != null && e.total > 1) {
                        Text("${e.completed}/${e.total}", style = MaterialTheme.typography.titleSmall, color = Emerald)
                    } else if (e.completed != null) {
                        Text("Done", style = MaterialTheme.typography.titleSmall, color = Emerald)
                    }
                    e.garmin?.let { gm ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Watch, contentDescription = "Garmin", tint = Cyan, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("${gm.durationMinutes} min ›", style = MaterialTheme.typography.labelSmall, color = Cyan)
                        }
                    }
                }
            }
        }
    }
}
