package com.tarang.elite.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.tarang.elite.ui.components.rememberFeedback
import com.tarang.elite.ui.settings.SettingsScreen
import com.tarang.elite.ui.setup.SetupScreen
import com.tarang.elite.ui.mobility.MobilityScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tarang.elite.ui.fuel.FuelScreen
import com.tarang.elite.ui.mind.BreathingScreen
import com.tarang.elite.ui.mind.MindScreen
import com.tarang.elite.ui.progress.ProgressScreen
import com.tarang.elite.ui.reminders.RemindersScreen
import com.tarang.elite.ui.coach.CoachScreen
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material.icons.rounded.AutoAwesome
import com.tarang.elite.ui.profile.ProfileScreen
import com.tarang.elite.ui.today.TodayScreen
import com.tarang.elite.ui.train.TrainScreen
import com.tarang.elite.ui.workout.WorkoutEditorScreen
import com.tarang.elite.ui.workout.WorkoutScreen
import androidx.navigation.NavHostController
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tarang.elite.data.settings.AppMeta
import com.tarang.elite.ui.help.GuideScreen
import com.tarang.elite.ui.cloud.CloudScreen
import com.tarang.elite.ui.help.IntroScreen
import com.tarang.elite.ui.help.WhatsNewScreen
import com.tarang.elite.ui.help.WhatsNewSheet
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarang.elite.TarangApp
import com.tarang.elite.ui.components.Praise
import java.time.LocalDate

/** One icon family throughout: filled when selected, outlined when not. */
private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
)

private val topTabs = listOf(
    TopTab("today", "Today", Icons.Rounded.WbSunny, Icons.Outlined.WbSunny),
    TopTab("train", "Train", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter),
    TopTab("fuel", "Fuel", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    TopTab("mind", "Mind", Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement),
    TopTab("progress", "Progress", Icons.AutoMirrored.Rounded.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp),
)

private val topRoutes = topTabs.map { it.route }.toSet()

@Composable
fun RootScaffold() {
    val navController = rememberNavController()
    val feedback = rememberFeedback()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.hierarchy?.any { it.route in topRoutes } == true

    // Shortcuts from the welcome screen. Fuel consumes its own two so it can open the sheet.
    val container = (LocalContext.current.applicationContext as TarangApp).container
    val pendingAction by QuickActions.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingAction) {
        when (pendingAction) {
            QuickAction.ADD_FOOD, QuickAction.SPEAK_MEAL -> navController.navigateToTab("fuel")
            QuickAction.TRAIN -> { navController.navigateToTab("train"); QuickActions.consume(QuickAction.TRAIN) }
            QuickAction.BREATHE -> { navController.navigate("breathing"); QuickActions.consume(QuickAction.BREATHE) }
            QuickAction.COACH -> { navController.navigate("coach/today"); QuickActions.consume(QuickAction.COACH) }
            QuickAction.MOBILITY -> { navController.navigate("mobility"); QuickActions.consume(QuickAction.MOBILITY) }
            QuickAction.WATER -> {
                container.tracking.addWater(LocalDate.now().toString(), 250)
                feedback.success("+250 ml. " + Praise.water.random())
                QuickActions.consume(QuickAction.WATER) // last: clearing restarts this effect
            }
            null -> Unit
        }
    }

    // After the welcome overlay: first-run tour, otherwise a one-off "what's new" after an update.
    val appContext = LocalContext.current.applicationContext
    val meta = remember { AppMeta(appContext) }
    val welcomeDone by AppMeta.welcomeDone.collectAsStateWithLifecycle()
    var showWhatsNew by remember { mutableStateOf(false) }
    LaunchedEffect(welcomeDone) {
        if (!welcomeDone) return@LaunchedEffect
        when {
            !meta.introSeen -> if (navController.currentDestination?.route != "intro") navController.navigate("intro")
            meta.lastSeenVersion != meta.currentVersion -> showWhatsNew = true
        }
    }
    if (showWhatsNew) {
        WhatsNewSheet(
            onDismiss = { meta.markCurrentSeen(); showWhatsNew = false },
            onSeeAll = { meta.markCurrentSeen(); showWhatsNew = false; navController.navigate("whatsNew") },
        )
    }

    val currentTab = topTabs.firstOrNull { tab -> currentDestination?.hierarchy?.any { it.route == tab.route } == true }?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (showBottomBar) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate("coach/${currentTab ?: "today"}") },
                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                    text = { Text("Ask") },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    topTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy
                            ?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) feedback.tap()
                                navController.navigateToTab(tab.route)
                            },
                            icon = {
                                val iconScale by animateFloatAsState(if (selected) 1.08f else 1f, label = "navIcon")
                                Icon(
                                    if (selected) tab.selectedIcon else tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(26.dp).scale(iconScale),
                                )
                            },
                            label = {
                                Text(
                                    tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "today",
            modifier = Modifier.padding(padding),
            enterTransition = {
                fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 24 }
            },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = {
                fadeIn(tween(220)) + slideInVertically(tween(220)) { -it / 24 }
            },
            popExitTransition = {
                fadeOut(tween(160)) + slideOutVertically(tween(160)) { it / 24 }
            },
        ) {
            composable("today") {
                TodayScreen(
                    onOpenWorkout = { id -> navController.navigate("workout/$id") },
                    onOpenBreathing = { navController.navigate("breathing") },
                    onOpenPlan = { navController.navigateToTab("train") },
                    onOpenReminders = { navController.navigate("reminders") },
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenReminders = { navController.navigate("reminders") },
                    onOpenCoach = { navController.navigate("coach/today") },
                    onOpenWhatsNew = { navController.navigate("whatsNew") },
                    onOpenGuide = { navController.navigate("guide") },
                    onOpenTour = { navController.navigate("intro") },
                    onOpenCloud = { navController.navigate("cloud") },
                    onOpenSetup = { navController.navigate("setup") },
                )
            }
            composable("setup") { SetupScreen(onBack = { navController.popBackStack() }) }
            composable("mobility") { MobilityScreen(onBack = { navController.popBackStack() }) }
            composable("cloud") { CloudScreen(onBack = { navController.popBackStack() }) }
            composable("whatsNew") { WhatsNewScreen(onBack = { navController.popBackStack() }) }
            composable("guide") {
                GuideScreen(
                    onBack = { navController.popBackStack() },
                    onReplayTour = { navController.navigate("intro") },
                )
            }
            composable("intro") { IntroScreen(onDone = { navController.popBackStack() }) }
            composable("train") {
                TrainScreen(
                    onOpenWorkout = { id -> navController.navigate("workout/$id") },
                    onEditWorkout = { id -> navController.navigate("editWorkout/$id") },
                    onNewWorkout = { navController.navigate("newWorkout") },
                )
            }
            composable("fuel") { FuelScreen(onOpenProfile = { navController.navigate("profile") }) }
            composable("profile") { ProfileScreen(onDone = { navController.popBackStack() }) }
            composable("mind") {
                MindScreen(onOpenBreathing = { navController.navigate("breathing") })
            }
            composable("progress") { ProgressScreen() }
            composable("workout/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                WorkoutScreen(
                    workoutId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("editWorkout/$it") },
                )
            }
            composable("editWorkout/{id}") { entry ->
                WorkoutEditorScreen(
                    workoutId = entry.arguments?.getString("id"),
                    onDone = { navController.popBackStack() },
                )
            }
            composable("newWorkout") {
                WorkoutEditorScreen(
                    workoutId = null,
                    onDone = { navController.popBackStack() },
                )
            }
            composable("coach/{screen}") { entry ->
                CoachScreen(
                    screen = entry.arguments?.getString("screen") ?: "today",
                    onBack = { navController.popBackStack() },
                )
            }
            composable("reminders") {
                RemindersScreen(onBack = { navController.popBackStack() })
            }
            composable("breathing") {
                BreathingScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
