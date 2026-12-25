package com.tarang.elite.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarang.elite.R
import com.tarang.elite.ui.theme.Bone
import com.tarang.elite.ui.theme.Gold

/** Illustrated hero band with a caption, painted art rendered as an image with a legibility scrim. */
@Composable
private fun HeroBand(art: Int, kicker: String, title: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), clip = false)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        Image(
            painter = painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xE60B1222)),
                            startY = size.height * 0.42f,
                        ),
                    )
                },
        )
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
fun TrainHero(kicker: String = "Train", title: String = "Strength, earned daily") =
    HeroBand(R.drawable.hero_train, kicker, title)

@Composable
fun FuelHero(kicker: String = "Fuel", title: String = "Eat for the long game") =
    HeroBand(R.drawable.hero_fuel, kicker, title)

/** Uplifted breathing orb: a glowing core in a ring of light (animated for life). */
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

/** Gear-dependent painted hero for Today: the scene changes with the day's gear. */
@Composable
fun GearHero(gear: String) {
    when (gear) {
        "push" -> HeroBand(R.drawable.hero_push, "Push day", "One session, full tilt")
        "sustain" -> HeroBand(R.drawable.hero_sustain, "Sustain", "Hold your rhythm")
        else -> HeroBand(R.drawable.hero_restore, "Restore", "Let today be gentle")
    }
}
