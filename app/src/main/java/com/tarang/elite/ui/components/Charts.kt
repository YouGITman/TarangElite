package com.tarang.elite.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarang.elite.data.health.SleepStage
import com.tarang.elite.data.health.StageSpan
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Violet
import java.time.Instant

/** Compact number for axis ticks: 12500 -> "13k", 1500 -> "1.5k", 66.5 -> "66.5", 60 -> "60". */
fun axisNumber(v: Float): String = when {
    v >= 10_000f -> String.format(java.util.Locale.UK, "%.0fk", v / 1000f)
    v >= 1_000f -> String.format(java.util.Locale.UK, "%.1fk", v / 1000f).replace(".0k", "k")
    v == v.toInt().toFloat() -> v.toInt().toString()
    else -> String.format(java.util.Locale.UK, "%.1f", v)
}

private val ChartHeight = 120.dp
private val YAxisWidth = 38.dp

/** Y-axis tick labels (top, middle, bottom) aligned to a chart of [ChartHeight]. */
@Composable
private fun YAxis(top: String, mid: String, bottom: String, inset: androidx.compose.ui.unit.Dp = 0.dp) {
    Column(
        Modifier.width(YAxisWidth).height(ChartHeight).padding(vertical = inset),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
    ) {
        listOf(top, mid, bottom).forEach {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}

@Composable
private fun UnitTitle(unit: String?) {
    if (unit != null) {
        Text(
            unit,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

/**
 * Vertical bars with a value scale on the left and labels under each bar.
 * [axisLabels] should have one entry per bar (blank strings to skip).
 */
@Composable
fun BarChart(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    highlightIndex: Int? = null,
    axisLabels: List<String> = emptyList(),
    targetLine: Float? = null,
    yUnit: String? = null,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val outline = MaterialTheme.colorScheme.outline
    val max = maxOf(values.maxOrNull() ?: 0f, targetLine ?: 0f).takeIf { it > 0f } ?: 1f
    Column(modifier) {
        UnitTitle(yUnit)
        Row {
            YAxis(axisNumber(max), axisNumber(max / 2f), "0")
            Column(Modifier.weight(1f)) {
                Canvas(Modifier.fillMaxWidth().height(ChartHeight)) {
                    if (values.isEmpty()) return@Canvas
                    val slot = size.width / values.size
                    val barW = slot * 0.62f
                    values.forEachIndexed { i, v ->
                        val h = (v / max) * size.height
                        val x = i * slot + (slot - barW) / 2
                        drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(4.dp.toPx()))
                        if (h > 0f) {
                            drawRoundRect(
                                color = if (highlightIndex == null || highlightIndex == i) color else color.copy(alpha = 0.55f),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(4.dp.toPx()),
                            )
                        }
                    }
                    targetLine?.let { t ->
                        val y = size.height - (t / max) * size.height
                        drawLine(outline, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                }
                if (axisLabels.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        axisLabels.forEach {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Line through (x, y) points; x in 0..1 across the width. Value scale on the left,
 * [xLabels] spread edge to edge underneath.
 */
@Composable
fun LineChart(
    points: List<Pair<Float, Float>>,
    color: Color,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    yUnit: String? = null,
) {
    val grid = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val minY = points.minOfOrNull { it.second } ?: 0f
    val maxY = points.maxOfOrNull { it.second } ?: 1f
    val range = (maxY - minY).takeIf { it > 0f } ?: 1f
    Column(modifier) {
        UnitTitle(yUnit)
        Row {
            // Canvas pads 8% top and bottom, so nudge labels to sit on the plotted extremes.
            YAxis(axisNumber(maxY), axisNumber(minY + range / 2f), axisNumber(minY), inset = 2.dp)
            Column(Modifier.weight(1f)) {
                Canvas(Modifier.fillMaxWidth().height(ChartHeight)) {
                    if (points.size < 2) return@Canvas
                    val pad = size.height * 0.08f
                    fun y(v: Float) = pad + (1f - (v - minY) / range) * (size.height - 2 * pad)
                    listOf(maxY, minY + range / 2f, minY).forEach { g ->
                        drawLine(grid, Offset(0f, y(g)), Offset(size.width, y(g)), strokeWidth = 1f)
                    }
                    val path = Path()
                    points.forEachIndexed { i, (px, py) ->
                        val x = px * size.width
                        if (i == 0) path.moveTo(x, y(py)) else path.lineTo(x, y(py))
                    }
                    drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                if (xLabels.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        xLabels.forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** "18" style day labels for a run of ISO dates, every [step]th plus the last; blanks elsewhere. */
fun dayAxisLabels(isoDates: List<String>, step: Int = 3): List<String> = isoDates.mapIndexed { i, d ->
    if (i % step == 0 || i == isoDates.lastIndex) {
        runCatching { java.time.LocalDate.parse(d).dayOfMonth.toString() }.getOrDefault("")
    } else ""
}

/** "18 Nov" style label for an ISO date. */
fun shortDate(iso: String): String = runCatching {
    java.time.LocalDate.parse(iso).format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.UK))
}.getOrDefault(iso)

fun stageColor(stage: SleepStage): Color = when (stage) {
    SleepStage.DEEP -> Color(0xFF5B6CFF)
    SleepStage.REM -> Violet
    SleepStage.LIGHT -> Cyan
    SleepStage.ASLEEP -> Cyan.copy(alpha = 0.6f)
    SleepStage.AWAKE -> Color(0xFFFB7185)
}

/** Sleep-stage timeline: awake at top, deep at the bottom, with stage names and clock times. */
@Composable
fun Hypnogram(stages: List<StageSpan>, start: Instant, end: Instant, modifier: Modifier = Modifier) {
    val rows = listOf(SleepStage.AWAKE, SleepStage.REM, SleepStage.LIGHT, SleepStage.DEEP)
    val zone = java.time.ZoneId.systemDefault()
    val fmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.UK)
    val mid = Instant.ofEpochMilli((start.toEpochMilli() + end.toEpochMilli()) / 2)
    Column(modifier) {
        Row {
            Column(
                Modifier.width(YAxisWidth + 8.dp).height(110.dp),
                verticalArrangement = Arrangement.SpaceAround,
                horizontalAlignment = Alignment.End,
            ) {
                rows.forEach {
                    Text(
                        it.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val total = (end.toEpochMilli() - start.toEpochMilli()).toFloat().takeIf { it > 0f } ?: return@Canvas
                    val rowH = size.height / rows.size
                    stages.forEach { s ->
                        val row = rows.indexOf(if (s.stage == SleepStage.ASLEEP) SleepStage.LIGHT else s.stage).coerceAtLeast(0)
                        val x0 = (s.start.toEpochMilli() - start.toEpochMilli()) / total * size.width
                        val x1 = (s.end.toEpochMilli() - start.toEpochMilli()) / total * size.width
                        drawRoundRect(
                            color = stageColor(s.stage),
                            topLeft = Offset(x0, row * rowH + rowH * 0.15f),
                            size = Size((x1 - x0).coerceAtLeast(1f), rowH * 0.7f),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(start, mid, end).forEach {
                        Text(
                            it.atZone(zone).format(fmt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
