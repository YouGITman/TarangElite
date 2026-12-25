package com.tarang.elite.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.R
import com.tarang.elite.TarangApp
import com.tarang.elite.data.settings.Module
import com.tarang.elite.ui.navigation.QuickAction
import com.tarang.elite.ui.navigation.QuickActions
import com.tarang.elite.ui.theme.Bone

private class Doorway(
    val action: QuickAction,
    val title: String,
    val sub: String,
    val footer: Color,
    val art: Int,
    /** When set, the tile only shows if this module is switched on. */
    val module: Module? = null,
)

/** Painted "doorway" tiles for Today — illustrated metaphors, same navigation as the quick tiles. */
@Composable
fun DoorwayTilesGrid(modifier: Modifier = Modifier) {
    val feedback = rememberFeedback()
    val app = LocalContext.current.applicationContext as TarangApp
    val settings by app.container.settings.settings.collectAsStateWithLifecycle()
    val tiles = doorways().filter { it.module == null || settings.isOn(it.module) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = modifier.fillMaxWidth()) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
        modifier = modifier.shadow(10.dp, RoundedCornerShape(20.dp), clip = false),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(104.dp)) {
                Image(
                    painter = painterResource(d.art),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(Modifier.padding(start = 14.dp, end = 12.dp, top = 11.dp, bottom = 14.dp)) {
                Text(
                    d.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                    color = Bone,
                )
                Text(
                    d.sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = Bone.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun doorways(): List<Doorway> = listOf(
    Doorway(QuickAction.TRAIN, "Train", "Today's session", Color(0xFF1D3A63), R.drawable.tile_train),
    Doorway(QuickAction.ADD_FOOD, "Fuel", "Log your plate", Color(0xFF7C3330), R.drawable.tile_fuel),
    Doorway(QuickAction.MOBILITY, "Mobility", "Loosen & protect", Color(0xFF2F4F3A), R.drawable.tile_mobility, Module.MOBILITY),
    Doorway(QuickAction.SPEAK_MEAL, "Speak a meal", "Just say it", Color(0xFF2F5C44), R.drawable.tile_speak, Module.VOICE_MEAL),
    Doorway(QuickAction.WATER, "Hydration", "+250 ml", Color(0xFF2B4A6B), R.drawable.tile_hydrate, Module.HYDRATION),
    Doorway(QuickAction.BREATHE, "Steady me", "Three-minute breath", Color(0xFF17434B), R.drawable.tile_breathe, Module.BREATHE),
    Doorway(QuickAction.COACH, "Your coach", "A word for today", Color(0xFF3A2E52), R.drawable.tile_coach, Module.COACH),
)
