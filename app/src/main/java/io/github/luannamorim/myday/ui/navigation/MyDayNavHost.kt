package io.github.luannamorim.myday.ui.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.luannamorim.myday.ui.feature.activities.ActivitiesScreen
import io.github.luannamorim.myday.ui.feature.editor.ActivityEditorScreen
import io.github.luannamorim.myday.ui.feature.phrases.PhrasesScreen
import io.github.luannamorim.myday.ui.feature.settings.BackupScreen
import io.github.luannamorim.myday.ui.feature.settings.SettingsScreen
import io.github.luannamorim.myday.ui.feature.today.TodayScreen
import io.github.luannamorim.myday.ui.theme.MyDayTheme

@Composable
fun MyDayNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    openTodayRequest: Int = 0,
    openBackupRequest: Int = 0,
    appViewModel: AppViewModel = hiltViewModel(),
) {
    val activity = LocalActivity.current
    LifecycleStartEffect(appViewModel) {
        appViewModel.onForeground()
        // Turning the phone is not leaving.
        onStopOrDispose { if (activity?.isChangingConfigurations != true) appViewModel.onBackground() }
    }
    LaunchedEffect(openBackupRequest) {
        if (openBackupRequest > 0) navController.navigate(BackupRoute) { launchSingleTop = true }
    }
    // A reminder was tapped: show today, except over an editor, whose unsaved text would be lost.
    LaunchedEffect(openTodayRequest) {
        if (openTodayRequest > 0) {
            appViewModel.requestToday()
            if (navController.currentDestination?.hasRoute(ActivityEditorRoute::class) != true) {
                navController.popBackStack<TodayRoute>(inclusive = false)
            }
        }
    }

    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val currentTop = TopLevelDestination.entries.firstOrNull { destination.isOn(it) }
    val c = MyDayTheme.colors

    val itemColors = NavigationSuiteDefaults.itemColors(
        navigationBarItemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = c.textPrimary,
            selectedTextColor = c.textPrimary,
            indicatorColor = c.surfaceRaised,
            unselectedIconColor = c.textTertiary,
            unselectedTextColor = c.textTertiary,
        ),
        navigationRailItemColors = NavigationRailItemDefaults.colors(
            selectedIconColor = c.textPrimary,
            selectedTextColor = c.textPrimary,
            indicatorColor = c.surfaceRaised,
            unselectedIconColor = c.textTertiary,
            unselectedTextColor = c.textTertiary,
        ),
    )
    val layoutType = if (currentTop == null && destination != null) {
        NavigationSuiteType.None
    } else {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfoV2())
    }

    NavigationSuiteScaffold(
        modifier = modifier,
        layoutType = layoutType,
        containerColor = c.background,
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            navigationBarContainerColor = c.background,
            navigationRailContainerColor = c.background,
            navigationBarContentColor = c.textSecondary,
            navigationRailContentColor = c.textSecondary,
        ),
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { top ->
                item(
                    selected = top == currentTop,
                    onClick = {
                        if (top == TopLevelDestination.TODAY) appViewModel.requestToday()
                        if (top != currentTop) navController.navigateToTopLevel(top)
                    },
                    icon = { Icon(top.icon, contentDescription = null) },
                    label = { Text(stringResource(top.labelRes), style = MyDayTheme.type.caption) },
                    colors = itemColors,
                )
            }
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(TRANSITION_MS)) },
            exitTransition = { fadeOut(tween(TRANSITION_MS)) },
            popEnterTransition = { fadeIn(tween(TRANSITION_MS)) },
            popExitTransition = { fadeOut(tween(TRANSITION_MS)) },
        ) {
            composable<TodayRoute> {
                val showToday by appViewModel.showToday.collectAsStateWithLifecycle()
                TodayScreen(
                    onAdd = { date -> navController.navigate(ActivityEditorRoute(dateEpochDay = date.toEpochDay())) { launchSingleTop = true } },
                    onEdit = { navController.navigate(ActivityEditorRoute(activityId = it)) { launchSingleTop = true } },
                    onOpenPhrases = { navController.navigate(PhrasesRoute()) { launchSingleTop = true } },
                    onAddPhrase = { navController.navigate(PhrasesRoute(add = true)) { launchSingleTop = true } },
                    showToday = showToday,
                    onTodayShown = appViewModel::todayShown,
                )
            }
            composable<ActivitiesRoute> {
                ActivitiesScreen(
                    onAdd = { navController.navigate(ActivityEditorRoute()) { launchSingleTop = true } },
                    onOpen = { navController.navigate(ActivityEditorRoute(activityId = it)) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                )
            }
            // Popping by route: a second tap during the transition must not close the screen below too.
            composable<ActivityEditorRoute> { ActivityEditorScreen(onClose = { navController.popBackStack<ActivityEditorRoute>(inclusive = true) }) }
            composable<PhrasesRoute> { entry ->
                PhrasesScreen(startAdding = entry.toRoute<PhrasesRoute>().add, onBack = { navController.popBackStack<PhrasesRoute>(inclusive = true) })
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onOpenBackup = { navController.navigate(BackupRoute) { launchSingleTop = true } },
                    onBack = { navController.popBackStack<SettingsRoute>(inclusive = true) },
                )
            }
            composable<BackupRoute> { BackupScreen(onBack = { navController.popBackStack<BackupRoute>(inclusive = true) }) }
        }
    }
}

private const val TRANSITION_MS = 200

private fun NavDestination?.isOn(top: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(top.routeClass) } == true

fun NavHostController.navigateToTopLevel(top: TopLevelDestination) {
    navigate(top.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
