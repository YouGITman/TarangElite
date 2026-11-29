package com.tarang.elite.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Vertical bars with optional axis labels under evenly spaced positions. */
@Composable
fun BarChart(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    highlightIndex: Int? = null,
    axisLabels: List<String> = emptyList(),
    targetLine: Float? = null,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val outline = MaterialTheme.colorScheme.outline
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            if (values.isEmpty()) return@Canvas
            val max = maxOf(values.maxOrNull() ?: 0f, targetLine ?: 0f).takeIf { it > 0f } ?: 1f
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
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Line through (x, y) points; x in 0..1 across the width. */
@Composable
fun LineChart(
    points: List<Pair<Float, Float>>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.fillMaxWidth().height(120.dp)) {
        if (points.size < 2) return@Canvas
        val minY = points.minOf { it.second }
        val maxY = points.maxOf { it.second }
        val range = (maxY - minY).takeIf { it > 0f } ?: 1f
        val pad = size.height * 0.08f
        fun y(v: Float) = pad + (1f - (v - minY) / range) * (size.height - 2 * pad)
        val path = Path()
        points.forEachIndexed { i, (px, py) ->
            val x = px * size.width
            if (i == 0) path.moveTo(x, y(py)) else path.lineTo(x, y(py))
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

fun stageColor(stage: SleepStage): Color = when (stage) {
    SleepStage.DEEP -> Color(0xFF5B6CFF)
    SleepStage.REM -> Violet
    SleepStage.LIGHT -> Cyan
    SleepStage.ASLEEP -> Cyan.copy(alpha = 0.6f)
    SleepStage.AWAKE -> Color(0xFFFB7185)
}

/** Sleep-stage timeline: awake at top, deep at the bottom. */
@Composable
fun Hypnogram(stages: List<StageSpan>, start: Instant, end: Instant, modifier: Modifier = Modifier) {
    val rows = listOf(SleepStage.AWAKE, SleepStage.REM, SleepStage.LIGHT, SleepStage.DEEP)
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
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
}
