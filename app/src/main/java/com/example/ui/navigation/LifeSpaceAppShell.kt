package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.localization.LocalStrings
import com.example.ui.screens.*
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import com.example.widget.LifeSpaceWidgetProvider

object LifeSpaceRoutes {
    const val HOME = "home"
    const val TASKS = "tasks"
    const val NOTES = "notes"
    const val CALENDAR = "calendar"
    const val PROFILE = "profile"
    const val HABITS = "habits"
    const val RECORDINGS = "recordings"
    const val DOCUMENTS = "documents"
    const val ANALYTICS = "analytics"
}

private data class NavTabItem(
    val route: String,
    val labelProvider: @Composable () -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun LifeSpaceAppShell(
    viewModel: LifeSpaceViewModel,
    pendingWidgetAction: String? = null,
    onWidgetActionConsumed: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LifeSpaceRoutes.HOME
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var quickTaskTrigger by remember { mutableIntStateOf(0) }
    var quickNoteTrigger by remember { mutableIntStateOf(0) }
    var quickEventTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val tabs = listOf(
        NavTabItem(LifeSpaceRoutes.HOME, { strings.navHome }, Icons.Filled.Home, Icons.Outlined.Home),
        NavTabItem(LifeSpaceRoutes.TASKS, { strings.navTasks }, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
        NavTabItem(LifeSpaceRoutes.NOTES, { strings.navNotes }, Icons.Filled.Description, Icons.Outlined.Description),
        NavTabItem(LifeSpaceRoutes.CALENDAR, { strings.navCalendar }, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        NavTabItem(LifeSpaceRoutes.PROFILE, { strings.navProfile }, Icons.Filled.Person, Icons.Outlined.Person)
    )
    val mainRoutes = tabs.map { it.route }.toSet()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingWidgetAction) {
        when (pendingWidgetAction) {
            LifeSpaceWidgetProvider.WIDGET_ACTION_NEW_TASK -> {
                quickTaskTrigger++
                navigateToTab(LifeSpaceRoutes.TASKS)
                onWidgetActionConsumed()
            }
            LifeSpaceWidgetProvider.WIDGET_ACTION_NEW_NOTE -> {
                quickNoteTrigger++
                navigateToTab(LifeSpaceRoutes.NOTES)
                onWidgetActionConsumed()
            }
            LifeSpaceWidgetProvider.WIDGET_ACTION_CALENDAR -> {
                navigateToTab(LifeSpaceRoutes.CALENDAR)
                onWidgetActionConsumed()
            }
            LifeSpaceWidgetProvider.WIDGET_ACTION_HOME -> {
                navigateToTab(LifeSpaceRoutes.HOME)
                onWidgetActionConsumed()
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && currentRoute in mainRoutes) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = ext.border)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = tab.labelProvider()
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    alwaysShowLabel = true,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = ext.secondaryText,
                                        unselectedTextColor = ext.secondaryText
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && currentRoute in mainRoutes) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = tab.labelProvider()
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = ext.secondaryText,
                                    unselectedTextColor = ext.secondaryText
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = ext.border)
                }

                NavHost(
                    navController = navController,
                    startDestination = LifeSpaceRoutes.HOME,
                    enterTransition = { fadeIn(animationSpec = tween(200)) },
                    exitTransition = { fadeOut(animationSpec = tween(200)) },
                    modifier = Modifier.weight(1f)
                ) {
                    composable(LifeSpaceRoutes.HOME) {
                        HomeScreen(
                            viewModel = viewModel,
                            onNavigateTab = { navigateToTab(it) },
                            onNavigateFeature = { navController.navigate(it) },
                            onQuickCreateTask = {
                                quickTaskTrigger++
                                navigateToTab(LifeSpaceRoutes.TASKS)
                            },
                            onQuickCreateNote = {
                                quickNoteTrigger++
                                navigateToTab(LifeSpaceRoutes.NOTES)
                            },
                            onQuickCreateEvent = {
                                quickEventTrigger++
                                navigateToTab(LifeSpaceRoutes.CALENDAR)
                            }
                        )
                    }
                    composable(LifeSpaceRoutes.TASKS) {
                        TasksScreen(viewModel = viewModel, openEditorTrigger = quickTaskTrigger)
                    }
                    composable(LifeSpaceRoutes.NOTES) {
                        NotesScreen(viewModel = viewModel, openEditorTrigger = quickNoteTrigger)
                    }
                    composable(LifeSpaceRoutes.CALENDAR) {
                        CalendarScreen(viewModel = viewModel, openEditorTrigger = quickEventTrigger)
                    }
                    composable(LifeSpaceRoutes.PROFILE) {
                        ProfileScreen(
                            viewModel = viewModel,
                            onNavigateFeature = { navController.navigate(it) }
                        )
                    }
                    composable(LifeSpaceRoutes.HABITS) {
                        HabitsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable(LifeSpaceRoutes.RECORDINGS) {
                        RecordingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable(LifeSpaceRoutes.DOCUMENTS) {
                        DocumentsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                    composable(LifeSpaceRoutes.ANALYTICS) {
                        AnalyticsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
