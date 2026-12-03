package dev.mayurjain.reporadar.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.mayurjain.reporadar.R
import dev.mayurjain.reporadar.feature.explore.ExploreRoute
import dev.mayurjain.reporadar.feature.explore.exploreScreen
import dev.mayurjain.reporadar.feature.radar.RadarRoute
import dev.mayurjain.reporadar.feature.radar.radarScreen
import dev.mayurjain.reporadar.feature.repo.navigateToRepo
import dev.mayurjain.reporadar.feature.repo.repoScreen
import dev.mayurjain.reporadar.feature.settings.SettingsRoute
import dev.mayurjain.reporadar.feature.settings.settingsScreen
import kotlin.reflect.KClass

enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val label: Int,
    val selectedIcon: ImageVector,
    val icon: ImageVector,
) {
    EXPLORE(ExploreRoute, ExploreRoute::class, R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore),
    RADAR(RadarRoute, RadarRoute::class, R.string.nav_radar, Icons.Rounded.Radar, Icons.Outlined.Radar),
    SETTINGS(SettingsRoute, SettingsRoute::class, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@Composable
fun RepoRadarApp(
    unseenReleases: Int,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val current = TopLevelDestination.entries.firstOrNull { destination.isOn(it) }

    AppShell(
        current = current,
        showBottomBar = current != null,
        unseenReleases = unseenReleases,
        onSelect = { navController.navigateToTopLevel(it) },
    ) {
        NavHost(navController = navController, startDestination = ExploreRoute) {
            exploreScreen(onOpenRepo = navController::navigateToRepo)
            radarScreen(
                onOpenRepo = navController::navigateToRepo,
                onExplore = { navController.navigateToTopLevel(TopLevelDestination.EXPLORE) },
            )
            settingsScreen()
            repoScreen(onBack = { navController.popBackStack() })
        }
    }
}

/** Bottom navigation around the current screen. Stateless, so screenshot tests can render it. */
@Composable
fun AppShell(
    current: TopLevelDestination?,
    showBottomBar: Boolean,
    unseenReleases: Int,
    onSelect: (TopLevelDestination) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                .then(if (showBottomBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
        ) { content() }
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                TopLevelDestination.entries.forEach { item ->
                    val selected = item == current
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelect(item) },
                        icon = {
                            BadgedBox(badge = {
                                if (item == TopLevelDestination.RADAR && unseenReleases > 0) Badge { Text("$unseenReleases") }
                            }) {
                                Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null)
                            }
                        },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        }
    }
}

private fun NavDestination?.isOn(top: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(top.routeClass) } == true

private fun NavHostController.navigateToTopLevel(top: TopLevelDestination) {
    navigate(top.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
