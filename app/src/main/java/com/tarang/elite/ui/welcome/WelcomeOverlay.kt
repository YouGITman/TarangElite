package com.tarang.elite.ui.welcome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarang.elite.TarangApp
import com.tarang.elite.ui.navigation.QuickAction
import com.tarang.elite.ui.navigation.QuickActions
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.GymBlue
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.Violet
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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

private data class Shortcut(val action: QuickAction, val label: String, val icon: ImageVector, val tint: Color)

@Composable
private fun shortcuts() = listOf(
    Shortcut(QuickAction.ADD_FOOD, "Add food", Icons.Rounded.Restaurant, MaterialTheme.colorScheme.primary),
    Shortcut(QuickAction.SPEAK_MEAL, "Speak a meal", Icons.Rounded.Mic, Emerald),
    Shortcut(QuickAction.WATER, "+250 ml water", Icons.Rounded.WaterDrop, Cyan),
    Shortcut(QuickAction.TRAIN, "Train", Icons.Rounded.FitnessCenter, GymBlue),
    Shortcut(QuickAction.BREATHE, "Breathe", Icons.Rounded.SelfImprovement, Violet),
    Shortcut(QuickAction.COACH, "Ask coach", Icons.Rounded.AutoAwesome, Rose),
)

/**
 * Calm welcome on a cold start. Unfolds in stages (orb, greeting, message, shortcuts),
 * then waits a generous while before easing away to Today. A shortcut jumps straight in.
 */
@Composable
fun WelcomeOverlay(
    autoContinueMillis: Int = 9_000,
) {
    var visible by rememberSaveable { mutableStateOf(true) }
    if (!visible) return

    val context = LocalContext.current
    val view = LocalView.current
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
    val dateLine = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)) }
    val message = remember { messages[LocalDate.now().dayOfYear % messages.size] }

    // Staged reveal: each value runs 0 → 1.
    val orb = remember { Animatable(0f) }
    val greet = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    val tiles = remember { Animatable(0f) }
    val countdown = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        orb.animateTo(1f, tween(1_400, easing = LinearOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(900); greet.animateTo(1f, tween(1_000, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(1_700); words.animateTo(1f, tween(1_300, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(3_000); tiles.animateTo(1f, tween(1_100, easing = FastOutSlowInEasing))
        countdown.animateTo(1f, tween(autoContinueMillis - 4_100, easing = LinearEasing))
        leaving = true
    }

    // Once the fade-out has played, drop the overlay entirely (and keep it gone on rotation).
    LaunchedEffect(leaving) {
        if (leaving) { delay(1_200); visible = false }
    }

    fun go(action: QuickAction?) {
        if (leaving) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        action?.let(QuickActions::fire)
        leaving = true
    }

    // Slow, breath-paced glow: 4 s in, 4 s out.
    val glow = rememberInfiniteTransition(label = "welcomeGlow")
    val breath by glow.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(4_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    val drift by glow.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "drift",
    )

    AnimatedVisibility(
        visible = !leaving,
        enter = fadeIn(tween(0)),
        exit = fadeOut(tween(1_100, easing = FastOutSlowInEasing)) + scaleOut(tween(1_100), targetScale = 1.05f),
    ) {
        val bg = MaterialTheme.colorScheme.background
        val primary = MaterialTheme.colorScheme.primary
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(bg, MaterialTheme.colorScheme.surface, bg)))
                // Swallow touches so nothing behind reacts; no accidental skip.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            // Soft secondary glow drifting behind everything.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp)
                    .size(340.dp)
                    .graphicsLayer {
                        translationX = drift * 60f
                        alpha = orb.value * 0.7f
                    }
                    .background(Brush.radialGradient(listOf(Violet.copy(alpha = 0.18f), Color.Transparent)), CircleShape),
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(0.9f))

                // Breathing orb: core plus halo.
                Box(
                    Modifier
                        .size(170.dp)
                        .graphicsLayer {
                            val s = breath * (0.6f + 0.4f * orb.value)
                            scaleX = s; scaleY = s; alpha = orb.value
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape).background(
                            Brush.radialGradient(
                                listOf(primary.copy(alpha = 0.40f), primary.copy(alpha = 0.10f), Color.Transparent),
                            ),
                        ),
                    )
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(
                            Brush.radialGradient(listOf(primary.copy(alpha = 0.95f), primary.copy(alpha = 0.35f))),
                        ),
                    )
                }

                Spacer(Modifier.height(30.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = greet.value
                        translationY = (1f - greet.value) * 24f
                    },
                ) {
                    Text(
                        dateLine.uppercase(Locale.UK),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (name.isNotBlank()) "$greeting, $name" else greeting,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = primary,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .graphicsLayer {
                            alpha = words.value
                            translationY = (1f - words.value) * 32f
                        },
                )

                Spacer(Modifier.weight(1f))

                // Shortcut tiles: 3 × 2, staggered in.
                val items = shortcuts()
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items.chunked(3).forEachIndexed { row, rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowItems.forEachIndexed { col, s ->
                                val index = row * 3 + col
                                val start = index * 0.08f
                                val p = ((tiles.value - start) / (1f - 0.4f)).coerceIn(0f, 1f)
                                ShortcutTile(
                                    s,
                                    onClick = { if (p > 0.5f) go(s.action) }, // ignore taps before a tile is visible
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            alpha = p
                                            translationY = (1f - p) * 40f
                                        },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { alpha = tiles.value },
                ) {
                    TextButton(onClick = { go(null) }) {
                        Text("Go to Today", style = MaterialTheme.typography.labelLarge)
                    }
                    LinearProgressIndicator(
                        progress = { countdown.value },
                        color = primary.copy(alpha = 0.6f),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                        modifier = Modifier.size(width = 72.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)),
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun ShortcutTile(s: Shortcut, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
