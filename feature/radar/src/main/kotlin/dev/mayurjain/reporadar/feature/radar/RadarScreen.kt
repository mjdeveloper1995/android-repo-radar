package dev.mayurjain.reporadar.feature.radar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mayurjain.reporadar.core.designsystem.component.Badge
import dev.mayurjain.reporadar.core.designsystem.component.EmptyState
import dev.mayurjain.reporadar.core.designsystem.component.GradientSurface
import dev.mayurjain.reporadar.core.designsystem.component.OwnerAvatar
import dev.mayurjain.reporadar.core.designsystem.component.StarCount
import dev.mayurjain.reporadar.core.domain.format.RelativeTime
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.WatchedRepo
import java.time.Instant

@Composable
fun RadarRoute(
    onOpenRepo: (String) -> Unit,
    onExplore: () -> Unit,
    viewModel: RadarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is RadarEvent.Unfollowed -> {
                    val result = snackbar.showSnackbar(
                        message = context.getString(R.string.radar_unfollowed, event.item.repo.name),
                        actionLabel = context.getString(R.string.radar_undo),
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoUnfollow(event.item)
                }
            }
        }
    }
    RadarScreen(
        state = state,
        now = Instant.now(),
        onOpenRepo = { onOpenRepo(it.repo.fullName) },
        onUnfollow = viewModel::unfollow,
        onCheckNow = viewModel::checkNow,
        onExplore = onExplore,
        snackbarHostState = snackbar,
        topBanner = { NotificationPermissionBanner() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen(
    state: RadarUiState,
    now: Instant,
    onOpenRepo: (WatchedRepo) -> Unit,
    onUnfollow: (WatchedRepo) -> Unit,
    onCheckNow: () -> Unit,
    onExplore: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    topBanner: @Composable () -> Unit = {},
) {
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()).statusBarsPadding()) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.radar_title), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        scheduleText(state, now),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.items.isNotEmpty()) {
                    if (state.isChecking) {
                        CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 3.dp)
                    } else {
                        IconButton(onClick = onCheckNow) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.radar_check_now))
                        }
                    }
                }
            }
            when {
                state.isLoading -> Unit
                state.items.isEmpty() -> Column {
                    topBanner()
                    EmptyState(
                        Icons.Rounded.Radar,
                        stringResource(R.string.radar_empty_title),
                        stringResource(R.string.radar_empty_message),
                        actionLabel = stringResource(R.string.radar_empty_action),
                        onAction = onExplore,
                    )
                }
                else -> PullToRefreshBox(isRefreshing = state.isChecking, onRefresh = onCheckNow) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "banner") { topBanner() }
                        item(key = "summary") { Summary(state) }
                        items(state.items, key = { it.repo.fullName }) { item ->
                            WatchedRow(item, now, onClick = { onOpenRepo(item) }, onUnfollow = { onUnfollow(item) },
                                modifier = Modifier.animateItem())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun scheduleText(state: RadarUiState, now: Instant): String {
    val every = when (state.checkInterval) {
        CheckInterval.OFF -> stringResource(R.string.radar_checks_off)
        CheckInterval.EVERY_6_HOURS -> stringResource(R.string.radar_checks_every, 6)
        CheckInterval.EVERY_12_HOURS -> stringResource(R.string.radar_checks_every, 12)
        CheckInterval.DAILY -> stringResource(R.string.radar_checks_daily)
    }
    val last = state.lastCheckedAt?.let { stringResource(R.string.radar_last_checked, RelativeTime.format(it, now)) }
    return listOfNotNull(every, last).joinToString(" · ")
}

@Composable
private fun Summary(state: RadarUiState) {
    GradientSurface(Modifier.fillMaxWidth()) {
        Text(
            if (state.newCount > 0) pluralStringResource(R.plurals.radar_new_releases, state.newCount, state.newCount)
            else stringResource(R.string.radar_all_caught_up),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )
        Text(
            pluralStringResource(R.plurals.radar_following, state.items.size, state.items.size),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun WatchedRow(
    item: WatchedRepo,
    now: Instant,
    onClick: () -> Unit,
    onUnfollow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val release = item.latestRelease
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                OwnerAvatar(item.repo.ownerAvatarUrl, size = 48.dp)
                if (item.hasUnseenRelease) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(12.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, androidx.compose.foundation.shape.CircleShape)
                            .padding(2.dp)
                            .background(MaterialTheme.colorScheme.secondary, androidx.compose.foundation.shape.CircleShape),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.repo.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.hasUnseenRelease) {
                        Spacer(Modifier.width(8.dp))
                        Badge(stringResource(R.string.radar_new))
                    }
                }
                Spacer(Modifier.padding(top = 4.dp))
                if (release != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            release.tagName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "  ·  " + RelativeTime.format(release.publishedAt, now),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        StarCount(item.repo.stars)
                    }
                } else {
                    Text(
                        stringResource(R.string.radar_no_release_yet),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onUnfollow) {
                Icon(
                    Icons.Rounded.NotificationsOff,
                    contentDescription = stringResource(R.string.radar_unfollow, item.repo.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Shown on Android 13+ until the user allows notifications, since that's the point of the radar. */
@Composable
internal fun PermissionCard(onAllow: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.radar_permission_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onAllow) { Text(stringResource(R.string.radar_permission_allow)) }
        }
    }
}
