package com.tarang.elite.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarang.elite.ui.navigation.QuickAction
import com.tarang.elite.ui.navigation.QuickActions
import com.tarang.elite.ui.theme.Bone

private class Doorway(
    val action: QuickAction,
    val title: String,
    val sub: String,
    val footer: Color,
    val draw: DrawScope.() -> Unit,
)

/** Painted "doorway" tiles for Today — illustrated metaphors, same navigation as the quick tiles. */
@Composable
fun DoorwayTilesGrid(modifier: Modifier = Modifier) {
    val feedback = rememberFeedback()
    val tiles = doorways()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { d ->
                    DoorwayTile(d, Modifier.weight(1f)) {
                        feedback.tap()
                        QuickActions.fire(d.action)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DoorwayTile(d: Doorway, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = d.footer,
        modifier = modifier,
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(94.dp)) {
                Canvas(Modifier.fillMaxSize()) { d.draw(this) }
            }
            Column(Modifier.padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 13.dp)) {
                Text(
                    d.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    color = Bone,
                )
                Text(
                    d.sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = Bone.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun doorways(): List<Doorway> = listOf(
    Doorway(QuickAction.TRAIN, "Train", "Today's session", Color(0xFF1D3A63)) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2B4A77), Color(0xFF16294A))))
        drawCircle(Color(0xFFE7C98A).copy(alpha = 0.8f), h * 0.28f, Offset(w * 0.76f, h * 0.34f))
        val p = Path().apply {
            moveTo(0f, h); lineTo(w * 0.30f, h * 0.42f); lineTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.74f, h * 0.40f); lineTo(w, h * 0.70f); lineTo(w, h); close()
        }
        drawPath(p, Color(0xFF13243F))
        val cap = Path().apply {
            moveTo(w * 0.30f, h * 0.42f); lineTo(w * 0.37f, h * 0.56f); lineTo(w * 0.22f, h * 0.56f); close()
        }
        drawPath(cap, Color(0xFFF0E4D0).copy(alpha = 0.85f))
    },
    Doorway(QuickAction.ADD_FOOD, "Fuel", "Log your plate", Color(0xFF7C3330)) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF2B98D), Color(0xFFE79A6B))))
        drawCircle(Color(0xFFF8DEAE).copy(alpha = 0.9f), h * 0.3f, Offset(w * 0.3f, h * 0.3f))
        drawArc(Color(0xFFECE2D0), 0f, 180f, true, Offset(w * 0.26f, h * 0.40f), Size(w * 0.48f, h * 0.6f))
        drawOval(Color(0xFF6E9A54), Offset(w * 0.28f, h * 0.44f), Size(w * 0.44f, h * 0.22f))
        drawCircle(Color(0xFFC0453A), h * 0.07f, Offset(w * 0.6f, h * 0.56f))
    },
    Doorway(QuickAction.SPEAK_MEAL, "Speak a meal", "Just say it", Color(0xFF3A6B5E)) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF5E8A66), Color(0xFF3A6B50))))
        val bars = listOf(0.35f, 0.6f, 0.85f, 0.5f, 0.7f, 0.4f)
        bars.forEachIndexed { i, v ->
            val x = w * 0.22f + i * (w * 0.11f)
            drawLine(
                Color(0xFFF5F1E8).copy(alpha = 0.85f),
                Offset(x, h * 0.5f - h * v * 0.3f),
                Offset(x, h * 0.5f + h * v * 0.3f),
                4f, StrokeCap.Round,
            )
        }
    },
    Doorway(QuickAction.WATER, "Hydration", "+250 ml", Color(0xFF2B4A6B)) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF5E86A8), Color(0xFF3C6388))))
        val p = Path().apply {
            moveTo(0f, h * 0.55f)
            quadraticBezierTo(w * 0.25f, h * 0.45f, w * 0.5f, h * 0.55f)
            quadraticBezierTo(w * 0.75f, h * 0.65f, w, h * 0.55f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(p, Color(0xFF497AA0))
        drawCircle(Color(0xFFDCE9F2), h * 0.14f, Offset(w * 0.5f, h * 0.30f))
    },
    Doorway(QuickAction.BREATHE, "Steady me", "Three-minute breath", Color(0xFF1C5057)) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3AA0A2), Color(0xFF1C5057))))
        drawOval(Color.White.copy(alpha = 0.30f), Offset(w * 0.18f, h * 0.46f), Size(w * 0.64f, h * 0.34f), style = Stroke(2f))
        drawOval(Color.White.copy(alpha = 0.45f), Offset(w * 0.30f, h * 0.50f), Size(w * 0.40f, h * 0.22f), style = Stroke(2f))
        drawCircle(Color(0xFFF5F1E8), h * 0.15f, Offset(w * 0.5f, h * 0.40f))
    },
    Doorway(QuickAction.COACH, "Your coach", "A word for today", Color(0xFF4A3A63)) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF6E5A86), Color(0xFF4A3A63))))
        val beam = Path().apply { moveTo(w * 0.5f, h * 0.28f); lineTo(w * 0.1f, h); lineTo(w * 0.9f, h); close() }
        drawPath(beam, Color(0xFFD4A547).copy(alpha = 0.25f))
        drawRect(Color(0xFFF0E8DA), Offset(w * 0.44f, h * 0.30f), Size(w * 0.12f, h * 0.70f))
        drawRect(Color(0xFFC2544A), Offset(w * 0.44f, h * 0.46f), Size(w * 0.12f, h * 0.12f))
        drawCircle(Color(0xFFD4A547), h * 0.09f, Offset(w * 0.5f, h * 0.28f))
    },
)
