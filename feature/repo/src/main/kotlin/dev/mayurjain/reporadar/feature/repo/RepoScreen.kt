package dev.mayurjain.reporadar.feature.repo

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mayurjain.reporadar.core.designsystem.component.Badge
import dev.mayurjain.reporadar.core.designsystem.component.EmptyState
import dev.mayurjain.reporadar.core.designsystem.component.ErrorBanner
import dev.mayurjain.reporadar.core.designsystem.component.LanguageColors
import dev.mayurjain.reporadar.core.designsystem.component.OwnerAvatar
import dev.mayurjain.reporadar.core.designsystem.component.TopicChip
import dev.mayurjain.reporadar.core.designsystem.component.describe
import dev.mayurjain.reporadar.core.designsystem.theme.BrandGradient
import dev.mayurjain.reporadar.core.designsystem.theme.RadarTheme
import dev.mayurjain.reporadar.core.designsystem.theme.tabular
import dev.mayurjain.reporadar.core.domain.format.CompactNumber
import dev.mayurjain.reporadar.core.domain.format.RelativeTime
import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import java.time.Instant

@Composable
fun RepoRoute(onBack: () -> Unit, viewModel: RepoViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RepoScreen(
        state = state,
        now = Instant.now(),
        onBack = onBack,
        onToggleFollow = viewModel::toggleFollow,
        onRetry = viewModel::refresh,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoScreen(
    state: RepoUiState,
    now: Instant,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onRetry: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.fullName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.repo_back))
                    }
                },
                actions = {
                    state.repo?.let { repo ->
                        IconButton(onClick = { uriHandler.openUri(repo.htmlUrl) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = stringResource(R.string.repo_open_github))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val repo = state.repo
        when {
            repo == null && state.isRefreshing ->
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            repo == null -> {
                val (icon, message) = describe(state.error ?: Exception())
                EmptyState(icon, stringResource(R.string.repo_error_title), message, Modifier.padding(padding),
                    actionLabel = stringResource(R.string.repo_retry), onAction = onRetry)
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.error?.let { item { ErrorBanner(it, onRetry = onRetry) } }
                item { Header(repo, now) }
                item { Stats(repo) }
                item { FollowButton(state.isFollowed, onToggleFollow) }
                item {
                    Row(Modifier.padding(top = 12.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.repo_releases), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (state.isRefreshing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
                if (state.releases.isEmpty() && !state.isRefreshing) {
                    item {
                        EmptyState(
                            Icons.Rounded.NewReleases,
                            stringResource(R.string.repo_no_releases_title),
                            stringResource(R.string.repo_no_releases_message),
                        )
                    }
                }
                items(state.releases, key = { it.id }) { release ->
                    ReleaseCard(
                        release = release,
                        isLatest = release == state.releases.firstOrNull { !it.isPrerelease },
                        now = now,
                        onClick = { uriHandler.openUri(release.htmlUrl) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(repo: Repo, now: Instant) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OwnerAvatar(repo.ownerAvatarUrl, size = 64.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(repo.ownerLogin, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(repo.name, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                repo.pushedAt?.let {
                    Text(
                        stringResource(R.string.repo_last_push, RelativeTime.format(it, now)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        repo.description?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        if (repo.topics.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                repo.topics.take(8).forEach { TopicChip(it) }
            }
        }
    }
}

@Composable
private fun Stats(repo: Repo) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Stat(Icons.Rounded.Star, CompactNumber.format(repo.stars), stringResource(R.string.repo_stars), RadarTheme.colors.star)
            Stat(Icons.AutoMirrored.Rounded.CallSplit, CompactNumber.format(repo.forks), stringResource(R.string.repo_forks))
            Stat(Icons.Rounded.BugReport, CompactNumber.format(repo.openIssues), stringResource(R.string.repo_issues))
            repo.language?.let { Stat(null, it, stringResource(R.string.repo_language), LanguageColors.of(it)) }
                ?: Stat(Icons.Rounded.Gavel, repo.license ?: "—", stringResource(R.string.repo_license))
        }
    }
}

@Composable
private fun Stat(icon: ImageVector?, value: String, label: String, tint: Color? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        } else {
            Box(Modifier.padding(5.dp).size(10.dp).clip(CircleShape).background(tint ?: Color.Gray))
        }
        Text(value, style = MaterialTheme.typography.titleMedium.tabular, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FollowButton(isFollowed: Boolean, onClick: () -> Unit) {
    AnimatedContent(isFollowed, label = "follow") { followed ->
        if (followed) {
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.repo_following))
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(BrandGradient))
                    .clickable(role = Role.Button, onClick = onClick),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.repo_follow), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}

@Composable
private fun ReleaseCard(release: Release, isLatest: Boolean, now: Instant, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    release.tagName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                if (isLatest) Badge(stringResource(R.string.repo_latest))
                if (release.isPrerelease) {
                    Text(stringResource(R.string.repo_prerelease), style = MaterialTheme.typography.labelSmall, color = RadarTheme.colors.warning)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    RelativeTime.format(release.publishedAt, now),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (release.title != release.tagName) {
                Text(release.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            ReleaseNotes.preview(release.body)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
