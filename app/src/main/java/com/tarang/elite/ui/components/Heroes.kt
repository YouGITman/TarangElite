package com.tarang.elite.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.tarang.elite.ui.theme.Bone
import com.tarang.elite.ui.theme.Gold

/** Illustrated hero band with a caption, in the iSHKiY painted style. */
@Composable
private fun HeroBand(kicker: String, title: String, draw: DrawScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            draw()
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xE60B1222)),
                    startY = size.height * 0.4f,
                ),
            )
        }
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                kicker.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Gold,
                letterSpacing = 1.5.sp,
            )
            Text(title, style = MaterialTheme.typography.titleLarge, color = Bone)
        }
    }
}

@Composable
fun TrainHero(kicker: String = "Train", title: String = "Strength, earned daily") {
    HeroBand(kicker, title) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF3B468), Color(0xFFC4694F), Color(0xFF2C1F44))))
        drawCircle(Color(0xFFFBE4B0).copy(alpha = 0.9f), h * 0.30f, Offset(w * 0.80f, h * 0.30f))
        val m = Path().apply {
            moveTo(0f, h * 0.84f); lineTo(w * 0.22f, h * 0.50f); lineTo(w * 0.40f, h * 0.80f)
            lineTo(w * 0.62f, h * 0.48f); lineTo(w * 0.82f, h * 0.82f); lineTo(w, h * 0.60f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(m, Color(0xFF352646))
        val cap = Path().apply {
            moveTo(w * 0.22f, h * 0.50f); lineTo(w * 0.30f, h * 0.64f); lineTo(w * 0.14f, h * 0.64f); close()
        }
        drawPath(cap, Color(0xFFF0E4D0).copy(alpha = 0.85f))
        // Athlete pressing, on the left ridge.
        val ax = w * 0.15f; val ay = h * 0.72f; val u = h * 0.012f
        val fig = Color(0xFF15122B)
        drawCircle(fig, u * 2.4f, Offset(ax, ay - u * 8))
        drawLine(fig, Offset(ax, ay - u * 6), Offset(ax, ay - u * 1), u * 2.4f, StrokeCap.Round)
        drawLine(fig, Offset(ax, ay - u * 5.5f), Offset(ax - u * 3.2f, ay - u * 9.5f), u * 1.6f, StrokeCap.Round)
        drawLine(fig, Offset(ax, ay - u * 5.5f), Offset(ax + u * 3.2f, ay - u * 9.5f), u * 1.6f, StrokeCap.Round)
        drawLine(fig, Offset(ax - u * 4.2f, ay - u * 10f), Offset(ax + u * 4.2f, ay - u * 10f), u * 1.7f, StrokeCap.Round)
        drawLine(fig, Offset(ax, ay - u * 1), Offset(ax - u * 2.2f, ay + u * 4.5f), u * 2f, StrokeCap.Round)
        drawLine(fig, Offset(ax, ay - u * 1), Offset(ax + u * 2.2f, ay + u * 4.5f), u * 2f, StrokeCap.Round)
    }
}

@Composable
fun FuelHero(kicker: String = "Fuel", title: String = "Eat for the long game") {
    HeroBand(kicker, title) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF6D29A), Color(0xFFE49E60))))
        drawCircle(Color(0xFFFBE7B4).copy(alpha = 0.9f), h * 0.26f, Offset(w * 0.82f, h * 0.24f))
        drawRect(Color(0xFFBC7E47), topLeft = Offset(0f, h * 0.70f), size = Size(w, h * 0.30f))
        val bx = w * 0.5f
        val bowlTop = h * 0.56f
        val bowlW = w * 0.42f
        val bowlH = h * 0.40f
        // Shadow under the bowl.
        drawOval(Color(0x33402815), topLeft = Offset(bx - bowlW * 0.6f, h * 0.70f), size = Size(bowlW * 1.2f, h * 0.08f))
        // Bowl body (bottom half) + greens.
        drawArc(Color(0xFFECE2D0), 0f, 180f, true, topLeft = Offset(bx - bowlW / 2, bowlTop - bowlH * 0.3f), size = Size(bowlW, bowlH * 1.3f))
        drawOval(Color(0xFF6E9A54), topLeft = Offset(bx - bowlW / 2 + w * 0.01f, bowlTop - bowlH * 0.16f), size = Size(bowlW - w * 0.02f, bowlH * 0.44f))
        drawCircle(Color(0xFFE8B24C), h * 0.05f, Offset(bx - bowlW * 0.2f, bowlTop))
        drawCircle(Color(0xFFC0453A), h * 0.04f, Offset(bx + bowlW * 0.18f, bowlTop + h * 0.02f))
        drawCircle(Color(0xFFD98C3E), h * 0.06f, Offset(w * 0.84f, h * 0.68f))
    }
}

/** Uplifted breathing orb: a glowing core in a ring of light. */
@Composable
fun MindOrb() {
    val t = rememberInfiniteTransition(label = "orb")
    val scale by t.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(tween(5500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale",
    )
    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(230.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            listOf(0.98f, 0.82f, 0.66f).forEach { f ->
                drawCircle(Gold.copy(alpha = 0.22f), r * f, c, style = Stroke(width = 1.2.dp.toPx()))
            }
            val haloR = r * 0.92f * scale
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x66E6AA78), Color(0x22A078B4), Color.Transparent),
                    center = c, radius = haloR,
                ),
                haloR, c,
            )
            val coreR = r * 0.52f * scale
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFF9E4B0), Color(0xCCE5986E), Color.Transparent),
                    center = c, radius = coreR,
                ),
                coreR, c,
            )
        }
        Text(
            "INHALE",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF4A2F52),
            letterSpacing = 3.sp,
        )
    }
}
