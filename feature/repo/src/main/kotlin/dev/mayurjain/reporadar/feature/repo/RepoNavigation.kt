package dev.mayurjain.reporadar.feature.repo

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import kotlinx.serialization.Serializable

@Serializable
data class RepoRoute(val owner: String, val name: String) {
    val fullName: String get() = "$owner/$name"
}

/** Matches the notification deep link `reporadar://repo/{owner}/{name}`. */
const val REPO_DEEP_LINK_BASE = "reporadar://repo"

fun NavController.navigateToRepo(fullName: String) {
    val (owner, name) = fullName.split('/', limit = 2)
    navigate(RepoRoute(owner, name))
}

fun NavGraphBuilder.repoScreen(onBack: () -> Unit) {
    composable<RepoRoute>(deepLinks = listOf(navDeepLink<RepoRoute>(basePath = REPO_DEEP_LINK_BASE))) {
        RepoRoute(onBack = onBack)
    }
}
