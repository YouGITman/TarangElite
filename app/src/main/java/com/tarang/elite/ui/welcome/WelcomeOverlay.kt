package com.tarang.elite.ui.welcome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarang.elite.TarangApp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

private val messages = listOf(
    "Breathe in. You've already shown up.",
    "Small, steady steps build the strongest bodies.",
    "Rest is part of the work, not a break from it.",
    "Today only asks for your next good choice.",
    "Strength is built quietly, one day at a time.",
    "Move well, eat well, sleep well. That's the whole secret.",
    "Your future self is grateful for today's effort.",
    "Calm mind, strong body.",
    "Consistency beats intensity. Just keep turning up.",
    "Every rep, every glass of water, every early night counts.",
    "Be patient with the process. Roots grow before branches.",
    "You don't need a perfect day. Just a good one.",
    "Slow down your breathing and everything else follows.",
    "Look after yourself the way you look after the people you love.",
    "Progress, not perfection.",
)

/**
 * Full-screen calm welcome on a cold start. Sits over the app and fades to reveal Today.
 * Tap anywhere to skip.
 */
@Composable
fun WelcomeOverlay(holdMillis: Long = 2_400) {
    var visible by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current
    val name = remember {
        (context.applicationContext as? TarangApp)?.container?.profile?.profile?.value?.firstName.orEmpty()
    }
    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    // A different line each day, stable within the day.
    val message = remember { messages[LocalDate.now().dayOfYear % messages.size] }

    LaunchedEffect(Unit) {
        if (visible) {
            delay(holdMillis)
            visible = false
        }
    }

    val glow = rememberInfiniteTransition(label = "welcomeGlow")
    val pulse by glow.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1_800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(0)),
        exit = fadeOut(tween(700)) + scaleOut(tween(700), targetScale = 1.04f),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { visible = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 36.dp),
            ) {
                Box(
                    Modifier
                        .size(150.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    if (name.isNotBlank()) "$greeting, $name" else greeting,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
