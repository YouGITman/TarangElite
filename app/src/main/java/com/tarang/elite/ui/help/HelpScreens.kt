package com.tarang.elite.ui.help

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarang.elite.data.content.Release
import com.tarang.elite.data.content.guideTopics
import com.tarang.elite.data.content.releases
import com.tarang.elite.data.settings.AppMeta
import com.tarang.elite.ui.components.ExpandableCard
import com.tarang.elite.ui.theme.Cyan
import com.tarang.elite.ui.theme.Emerald
import com.tarang.elite.ui.theme.GymBlue
import com.tarang.elite.ui.theme.Rose
import com.tarang.elite.ui.theme.Violet
import kotlinx.coroutines.launch

/* ---------------------------------------------------------------------- */
/* Shared chrome                                                           */
/* ---------------------------------------------------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelpScaffold(title: String, onBack: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        content = content,
    )
}

/* ---------------------------------------------------------------------- */
/* What's new                                                              */
/* ---------------------------------------------------------------------- */

@Composable
fun WhatsNewScreen(onBack: () -> Unit) {
    val current = remember { releases.first().version }
    HelpScaffold("What's new", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
        ) {
            itemsIndexed(releases) { i, r ->
                ReleaseRow(r, isLatest = r.version == current, isLast = i == releases.lastIndex)
            }
        }
    }
}

/** Timeline row: dot and connecting line on the left, notes on the right. */
@Composable
private fun ReleaseRow(r: Release, isLatest: Boolean, isLast: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp).fillMaxHeight()) {
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.size(if (isLatest) 14.dp else 10.dp).clip(CircleShape)
                    .background(if (isLatest) primary else MaterialTheme.colorScheme.outline),
            )
            if (!isLast) {
                Box(
                    Modifier.width(2.dp).weight(1f).padding(top = 4.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "v${r.version}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLatest) primary else MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.width(8.dp))
                Text(r.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isLatest) {
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(50), color = primary.copy(alpha = 0.15f)) {
                        Text(
                            "Installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(r.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            r.notes.forEach { note ->
                Row(Modifier.padding(top = 3.dp)) {
                    Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(14.dp))
                    Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** One-off card after an update. Shows the notes for the installed version. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(onDismiss: () -> Unit, onSeeAll: () -> Unit) {
    val r = releases.first()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            Text("Updated to v${r.version}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(r.title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(10.dp))
            r.notes.forEach { note ->
                Row(Modifier.padding(top = 6.dp)) {
                    Text("•", color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(16.dp))
                    Text(note, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Got it") }
            TextButton(onClick = onSeeAll, modifier = Modifier.fillMaxWidth()) { Text("See all updates") }
        }
    }
}

/* ---------------------------------------------------------------------- */
/* How to use                                                              */
/* ---------------------------------------------------------------------- */

@Composable
fun GuideScreen(onBack: () -> Unit, onReplayTour: () -> Unit) {
    HelpScaffold("How to use", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(guideTopics) { topic ->
                ExpandableCard(title = topic.title, subtitle = topic.summary) {
                    topic.steps.forEachIndexed { i, step ->
                        Row(Modifier.padding(top = if (i == 0) 0.dp else 8.dp)) {
                            Box(
                                Modifier.size(22.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(step, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                TextButton(onClick = onReplayTour, modifier = Modifier.fillMaxWidth()) { Text("Replay the welcome tour") }
            }
        }
    }
}

/* ---------------------------------------------------------------------- */
/* Welcome tour                                                            */
/* ---------------------------------------------------------------------- */

private data class TourPage(val icon: ImageVector, val tint: Color, val title: String, val body: String)

@Composable
private fun tourPages() = listOf(
    TourPage(Icons.Rounded.Bolt, MaterialTheme.colorScheme.primary, "Welcome to Tarang Elite",
        "Training, food, mind and recovery in one calm place. Built for you, with your Garmin data at its heart."),
    TourPage(Icons.Rounded.WbSunny, Cyan, "Today",
        "Your recovery, today's session, water and check-in. The shortcut tiles at the top do the common jobs in one tap."),
    TourPage(Icons.Rounded.Restaurant, Emerald, "Fuel",
        "Scan a barcode, search, describe, speak or photograph a meal. Gujarati home dishes are built in."),
    TourPage(Icons.Rounded.FitnessCenter, GymBlue, "Train and Progress",
        "Follow and edit your weekly programme. Garmin sessions sync automatically and Progress shows the trend."),
    TourPage(Icons.Rounded.SelfImprovement, Violet, "Mind",
        "Six guided breathing patterns and meditation ticks. Slow breathing, steady head."),
    TourPage(Icons.Rounded.AutoAwesome, Rose, "Your coach",
        "Tap Ask on any screen. Help, version updates and this tour live in Settings (gear on Today)."),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IntroScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val meta = remember { AppMeta(context) }
    val pages = tourPages()
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    fun finish() {
        meta.introSeen = true
        meta.markCurrentSeen()
        onDone()
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { finish() }) { Text("Skip") }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
                val p = pages[index]
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(150.dp).clip(CircleShape).background(
                            Brush.radialGradient(listOf(p.tint.copy(alpha = 0.35f), p.tint.copy(alpha = 0.06f), Color.Transparent)),
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(76.dp).clip(CircleShape).background(p.tint.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(p.icon, contentDescription = null, tint = p.tint, modifier = Modifier.size(38.dp))
                        }
                    }
                    Spacer(Modifier.height(32.dp))
                    Text(p.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        p.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // Page dots
            Row(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                pages.forEachIndexed { i, p ->
                    val selected = pager.currentPage == i
                    val w by animateDpAsState(if (selected) 22.dp else 8.dp, label = "dot")
                    val c by animateColorAsState(
                        if (selected) p.tint else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), label = "dotColour",
                    )
                    Box(Modifier.padding(horizontal = 4.dp).size(width = w, height = 8.dp).clip(CircleShape).background(c))
                }
            }
            val last = pager.currentPage == pages.lastIndex
            Button(
                onClick = { if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 20.dp).height(52.dp),
            ) { Text(if (last) "Get started" else "Next") }
        }
    }
}
