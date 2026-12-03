package dev.mayurjain.reporadar.feature.explore

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import dev.mayurjain.reporadar.core.designsystem.component.EmptyState
import dev.mayurjain.reporadar.core.designsystem.component.ErrorBanner
import dev.mayurjain.reporadar.core.designsystem.component.RepoCard
import dev.mayurjain.reporadar.core.designsystem.component.describe
import dev.mayurjain.reporadar.core.model.LanguageFilter
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.model.SortOrder
import java.time.Instant

@Composable
fun ExploreRoute(onOpenRepo: (String) -> Unit, viewModel: ExploreViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val followed by viewModel.followed.collectAsStateWithLifecycle()
    val items = viewModel.results.collectAsLazyPagingItems()
    ExploreScreen(
        query = query,
        filters = filters,
        items = items,
        followed = followed,
        now = Instant.now(),
        onQueryChange = viewModel::onQueryChange,
        onSortChange = viewModel::onSortChange,
        onLanguageChange = viewModel::onLanguageChange,
        onOpenRepo = { onOpenRepo(it.fullName) },
        onToggleFollow = viewModel::toggleFollow,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    query: String,
    filters: SearchFilters,
    items: LazyPagingItems<Repo>,
    followed: Set<String>,
    now: Instant,
    onQueryChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onLanguageChange: (LanguageFilter) -> Unit,
    onOpenRepo: (Repo) -> Unit,
    onToggleFollow: (Repo) -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val refresh = items.loadState.refresh
    val empty = items.itemCount == 0

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Header()
        SearchField(query, onQueryChange, Modifier.padding(horizontal = 16.dp))
        FilterRow(filters, onSortChange, onLanguageChange)

        PullToRefreshBox(
            isRefreshing = refresh is LoadState.Loading && !empty,
            onRefresh = items::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                empty && refresh is LoadState.Loading ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                empty && refresh is LoadState.Error -> {
                    val (icon, message) = describe(refresh.error)
                    EmptyState(icon, stringResource(R.string.explore_error_title), message,
                        actionLabel = stringResource(R.string.explore_retry), onAction = items::retry)
                }
                empty && refresh is LoadState.NotLoading && items.loadState.append.endOfPaginationReached ->
                    EmptyState(
                        Icons.Rounded.SearchOff,
                        stringResource(R.string.explore_empty_title),
                        stringResource(R.string.explore_empty_message),
                    )
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (refresh is LoadState.Error) {
                        item(key = "error") { ErrorBanner(refresh.error, onRetry = items::retry) }
                    }
                    items(count = items.itemCount, key = items.itemKey { it.id }) { index ->
                        items[index]?.let { repo ->
                            RepoCard(
                                repo = repo,
                                now = now,
                                isFollowed = repo.fullName in followed,
                                onClick = { onOpenRepo(repo) },
                                onToggleFollow = { onToggleFollow(repo) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                    item(key = "footer") { Footer(items.loadState.append, onRetry = items::retry) }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Radar, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(stringResource(R.string.explore_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.explore_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.explore_search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.explore_clear))
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

@Composable
private fun FilterRow(
    filters: SearchFilters,
    onSortChange: (SortOrder) -> Unit,
    onLanguageChange: (LanguageFilter) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SortChip(filters.sort, onSortChange)
        LanguageFilter.entries.forEach { language ->
            FilterChip(
                selected = filters.language == language,
                onClick = { onLanguageChange(language) },
                label = { Text(language.label()) },
            )
        }
    }
}

@Composable
private fun SortChip(sort: SortOrder, onSortChange: (SortOrder) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = true,
            onClick = { open = true },
            label = { Text(sort.label()) },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortOrder.entries.forEach {
                DropdownMenuItem(text = { Text(it.label()) }, onClick = { open = false; onSortChange(it) })
            }
        }
    }
}

@Composable
private fun Footer(append: LoadState, onRetry: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
        when (append) {
            is LoadState.Loading -> CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
            is LoadState.Error -> TextButton(onClick = onRetry) { Text(stringResource(R.string.explore_load_more_failed)) }
            is LoadState.NotLoading -> if (append.endOfPaginationReached) {
                Text(
                    stringResource(R.string.explore_end),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SortOrder.label(): String = stringResource(
    when (this) {
        SortOrder.BEST_MATCH -> R.string.sort_best_match
        SortOrder.STARS -> R.string.sort_stars
        SortOrder.RECENTLY_UPDATED -> R.string.sort_updated
    },
)

@Composable
private fun LanguageFilter.label(): String = when (this) {
    LanguageFilter.ANY -> stringResource(R.string.language_any)
    LanguageFilter.KOTLIN -> "Kotlin"
    LanguageFilter.JAVA -> "Java"
    LanguageFilter.DART -> "Dart"
    LanguageFilter.SWIFT -> "Swift"
    LanguageFilter.TYPESCRIPT -> "TypeScript"
}
