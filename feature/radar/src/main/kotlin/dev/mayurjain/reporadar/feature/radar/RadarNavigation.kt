package dev.mayurjain.reporadar.feature.radar

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object RadarRoute

fun NavGraphBuilder.radarScreen(onOpenRepo: (fullName: String) -> Unit, onExplore: () -> Unit) {
    composable<RadarRoute> { RadarRoute(onOpenRepo = onOpenRepo, onExplore = onExplore) }
}
