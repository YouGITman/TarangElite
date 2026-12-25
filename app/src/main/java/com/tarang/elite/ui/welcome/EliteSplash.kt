package com.tarang.elite.ui.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarang.elite.ui.theme.Bone
import com.tarang.elite.ui.theme.Gold
import com.tarang.elite.ui.theme.Ink
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cold-start brand moment: six gold "pillar" nodes converge into the Elıte
 * wordmark (with its gold tittle) over a breathing glow, then eases away to
 * reveal the welcome / Today beneath. Self-contained; removes itself when done.
 */
@Composable
fun EliteSplash() {
    var visible by rememberSaveable { mutableStateOf(true) }
    if (!visible) return

    val converge = remember { Animatable(0f) } // 0 = spread out, 1 = gathered to centre
    val mark = remember { Animatable(0f) }
    val tag = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(Unit) { converge.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
    LaunchedEffect(Unit) { delay(1000); mark.animateTo(1f, tween(900, easing = LinearOutSlowInEasing)) }
    LaunchedEffect(Unit) { delay(1550); tag.animateTo(1f, tween(800)) }
    LaunchedEffect(Unit) {
        delay(2450)
        fade.animateTo(0f, tween(650))
        visible = false
    }

    val gold = Gold
    val node = Color(0xFFE7C98A)

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(Brush.radialGradient(colors = listOf(Color(0xFF28385F), Ink), radius = 1500f)),
        contentAlignment = Alignment.Center,
    ) {
        // Converging pillar nodes + spokes.
        Canvas(Modifier.size(240.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val spread = (size.minDimension / 2f) * 0.86f
            val t = converge.value
            val r = spread * (1f - t)
            val a = (1f - t).coerceIn(0f, 1f)
            for (i in 0 until 6) {
                val ang = Math.toRadians((i * 60 - 90).toDouble())
                val x = cx + (r * cos(ang)).toFloat()
                val y = cy + (r * sin(ang)).toFloat()
                drawLine(
                    color = gold.copy(alpha = 0.35f * a),
                    start = Offset(cx, cy),
                    end = Offset(x, y),
                    strokeWidth = 2f,
                )
                drawCircle(color = node.copy(alpha = a), radius = 7f, center = Offset(x, y))
            }
        }

        // Warm halo blooming behind the wordmark.
        Box(
            Modifier
                .size(230.dp)
                .graphicsLayer { alpha = mark.value * 0.9f }
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(gold.copy(alpha = 0.22f), Color.Transparent))),
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 46.sp,
                color = Bone,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.graphicsLayer {
                    alpha = mark.value
                    val s = 0.96f + 0.04f * mark.value
                    scaleX = s; scaleY = s
                    translationY = (1f - mark.value) * 14f
                },
            ) {
                Text("El", style = style)
                Box(contentAlignment = Alignment.TopCenter) {
                    Text("ı", style = style)
                    Box(
                        Modifier
                            .offset(y = 6.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(gold),
                    )
                }
                Text("te", style = style)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "EVERYTHING IN YOU, ELEVATED",
                style = MaterialTheme.typography.labelSmall,
                color = Bone.copy(alpha = 0.62f),
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = tag.value },
            )
        }
    }
}
