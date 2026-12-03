package dev.mayurjain.reporadar.feature.explore

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object ExploreRoute

fun NavGraphBuilder.exploreScreen(onOpenRepo: (fullName: String) -> Unit) {
    composable<ExploreRoute> { ExploreRoute(onOpenRepo = onOpenRepo) }
}
