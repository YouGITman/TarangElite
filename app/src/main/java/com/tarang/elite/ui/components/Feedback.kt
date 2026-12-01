package com.tarang.elite.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Calm, rewarding feedback: a soft haptic plus an optional short message that rises
 * above the bottom bar and fades. Messages are picked from small pools so they don't
 * feel robotic (variable reward), but never loud or celebratory for small things.
 */
class Feedback internal constructor(
    private val view: View,
    private val show: (String, Boolean) -> Unit,
) {
    /** Tiny tick for selections and toggles. */
    fun tap() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Something was saved or done. */
    fun success(message: String? = null) {
        val c = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
        else HapticFeedbackConstants.KEYBOARD_TAP
        view.performHapticFeedback(c)
        message?.let { show(it, false) }
    }

    /** A goal reached: slightly richer haptic and a highlighted message. */
    fun milestone(message: String) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        view.postDelayed({ view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }, 140)
        show(message, true)
    }
}

object Praise {
    val water = listOf("Nice. Keep sipping.", "Hydrated and steady.", "Good habit, well kept.", "Every glass counts.", "Body says thanks.")
    val waterGoal = listOf("Water goal reached. Lovely work.", "Fully topped up for today.", "Hydration done. Well looked after.")
    val food = listOf("Logged. Good fuel.", "Nicely tracked.", "Noted. Fuel for the work.", "Logged in seconds. Well done.")
    val supplement = listOf("Taken. Small things add up.", "Ticked off.", "Done. Consistency counts.")
    val meditation = listOf("Mind trained. Nicely done.", "A calmer you, logged.", "Stillness banked.")
    val checkIn = listOf("Checked in. Thanks for being honest with yourself.", "Noted. Knowing how you feel is half the work.")
    val exercise = listOf("One more down.", "Solid.", "Good rep work.", "Steady progress.", "Keep that rhythm.")
    val honesty = listOf("Logged honestly. That's progress.", "Noted, no judgement. Tomorrow's a fresh page.")
    val classDone = listOf("Class logged. Showing up is the hard part.", "Session banked. Well done.")
}

val LocalFeedback = staticCompositionLocalOf<Feedback?> { null }

/** Feedback from the nearest host; falls back to haptics only. */
@Composable
fun rememberFeedback(): Feedback {
    val hosted = LocalFeedback.current
    val view = LocalView.current
    return hosted ?: remember(view) { Feedback(view) { _, _ -> } }
}

/** Wrap the app once; provides [LocalFeedback] and draws the message pill. */
@Composable
fun FeedbackHost(bottomOffset: Int = 96, content: @Composable BoxScope.() -> Unit) {
    val view = LocalView.current
    var message by remember { mutableStateOf<String?>(null) }
    var highlight by remember { mutableStateOf(false) }
    var stamp by remember { mutableIntStateOf(0) }
    val feedback = remember(view) {
        Feedback(view) { text, big ->
            message = text
            highlight = big
            stamp++
        }
    }
    LaunchedEffect(stamp) {
        if (message != null) {
            delay(if (highlight) 2_600 else 1_700)
            message = null
        }
    }
    CompositionLocalProvider(LocalFeedback provides feedback) {
        Box(Modifier.fillMaxSize()) {
            content()
            AnimatedVisibility(
                visible = message != null,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 2 },
                exit = fadeOut(tween(400)) + slideOutVertically(tween(400)) { it / 3 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = bottomOffset.dp),
            ) {
                val text = message.orEmpty()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    tonalElevation = 2.dp,
                    shadowElevation = 6.dp,
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (highlight) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
