package com.tarang.elite.ui.mind

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarang.elite.TarangApp
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.ui.components.appViewModel
import com.tarang.elite.ui.theme.Violet
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

class BreathingViewModel(private val tracking: TrackingRepository) : ViewModel() {
    fun saveCycles(cycles: Int) {
        if (cycles <= 0) return
        viewModelScope.launch {
            tracking.addBreathCycles(LocalDate.now().toString(), cycles)
        }
    }
}

private data class BreathStep(val label: String, val seconds: Int, val orb: Float)

/** Each pattern has one job. Orb size: 0.55 = empty lungs, 1.0 = full. */
private enum class BreathPattern(
    val title: String,
    val purpose: String,
    val steps: List<BreathStep>,
    val targetCycles: Int,
) {
    SIGH(
        "Quick reset",
        "Physiological sigh: the fastest way to drop stress. Two inhales, one long exhale. About a minute.",
        listOf(
            BreathStep("Inhale through your nose", 2, 0.85f),
            BreathStep("Top up: one more sip of air", 1, 1f),
            BreathStep("Long, slow exhale through your mouth", 6, 0.55f),
        ),
        6,
    ),
    BOX(
        "Focus",
        "Box breathing: steadies you before a big call, pitch or decision.",
        listOf(
            BreathStep("Inhale", 4, 1f),
            BreathStep("Hold", 4, 1f),
            BreathStep("Exhale", 4, 0.55f),
            BreathStep("Hold empty", 4, 0.55f),
        ),
        6,
    ),
    BALANCE(
        "Balance",
        "Coherent breathing, 5 in and 5 out. Good for HRV and a calm baseline. Try 5 minutes.",
        listOf(
            BreathStep("Inhale", 5, 1f),
            BreathStep("Exhale", 5, 0.55f),
        ),
        30,
    ),
    ENERGISE(
        "Energise",
        "Short, lifting breaths before training. Stop if you feel light-headed.",
        listOf(
            BreathStep("Big inhale", 4, 1f),
            BreathStep("Hold at the top", 2, 1f),
            BreathStep("Sharp exhale", 2, 0.55f),
        ),
        10,
    ),
    RECOVER(
        "Cool down",
        "Longer exhales switch you into recovery after a session.",
        listOf(
            BreathStep("Inhale through your nose", 4, 1f),
            BreathStep("Slow exhale", 6, 0.55f),
        ),
        12,
    ),
    SLEEP(
        "Sleep",
        "4-7-8 for bedtime or a 3am wake-up. Don't check the clock.",
        listOf(
            BreathStep("Inhale through your nose", 4, 1f),
            BreathStep("Hold", 7, 1f),
            BreathStep("Exhale through your mouth", 8, 0.55f),
        ),
        8,
    ),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathingScreen(onBack: () -> Unit) {
    val viewModel = appViewModel { app: TarangApp ->
        BreathingViewModel(app.container.tracking)
    }
    val context = LocalContext.current
    val vibrator = remember { vibratorFor(context) }

    var pattern by remember { mutableStateOf(BreathPattern.SIGH) }
    var running by remember { mutableStateOf(false) }
    var stepLabel by remember { mutableStateOf("Ready when you are") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var cycles by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(0.6f) }

    LaunchedEffect(running, pattern) {
        if (!running) return@LaunchedEffect
        while (isActive) {
            for (step in pattern.steps) {
                stepLabel = step.label
                tick(vibrator)
                launch {
                    scale.animateTo(
                        step.orb,
                        tween(step.seconds * 1_000, easing = if (step.orb > scale.value) LinearOutSlowInEasing else FastOutSlowInEasing),
                    )
                }
                countdown(step.seconds) { secondsLeft = it }
            }
            cycles++
            if (cycles == pattern.targetCycles) {
                // Calm reward: a softer double pulse and a word of praise, then keep going if they want.
                celebrate(vibrator)
                stepLabel = "Set complete. Carry on or finish."
                secondsLeft = 0
                running = false
                break
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                viewModel.saveCycles(cycles)
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Breathing", style = MaterialTheme.typography.titleLarge)
        }

        FlowRow(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BreathPattern.entries.forEach { p ->
                FilterChip(
                    selected = pattern == p,
                    onClick = {
                        if (pattern != p) {
                            viewModel.saveCycles(cycles)
                            running = false
                            cycles = 0
                            secondsLeft = 0
                            stepLabel = "Ready when you are"
                            pattern = p
                        }
                    },
                    label = { Text(p.title) },
                )
            }
        }
        Text(
            pattern.purpose,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(260.dp)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Violet.copy(alpha = 0.85f),
                                    Violet.copy(alpha = 0.35f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                if (running && secondsLeft > 0) {
                    Text("$secondsLeft", style = MaterialTheme.typography.displayLarge)
                } else {
                    Text("🌬️", style = MaterialTheme.typography.displaySmall)
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                stepLabel,
                style = MaterialTheme.typography.headlineSmall,
                color = Violet,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (cycles == 0) "Aim for ${pattern.targetCycles} rounds. Your phone buzzes at each step."
                else "Round $cycles of ${pattern.targetCycles}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { running = !running },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(if (running) "Pause" else if (cycles > 0) "Resume" else "Begin")
                }
                OutlinedButton(
                    onClick = {
                        running = false
                        viewModel.saveCycles(cycles)
                        onBack()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text("Finish")
                }
            }
            Spacer(Modifier.height(48.dp))
        }
    }
}

private suspend fun countdown(seconds: Int, onTick: (Int) -> Unit) {
    for (s in seconds downTo 1) {
        onTick(s)
        delay(1_000)
    }
}

private fun tick(vibrator: Vibrator?) {
    try {
        vibrator?.vibrate(VibrationEffect.createOneShot(45, 120))
    } catch (_: Exception) {
    }
}

private fun celebrate(vibrator: Vibrator?) {
    try {
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 60, 120, 90), intArrayOf(0, 90, 0, 140), -1))
    } catch (_: Exception) {
    }
}

private fun vibratorFor(context: Context): Vibrator? = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
} catch (_: Exception) {
    null
}
