package dev.mayurjain.reporadar.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.domain.repository.SearchRepository
import dev.mayurjain.reporadar.core.model.LanguageFilter
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.model.SortOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val search: SearchRepository,
    private val radar: RadarRepository,
) : ViewModel() {

    /** What's in the text field right now; the search itself waits until typing pauses. */
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _sort = MutableStateFlow(SortOrder.STARS)
    private val _language = MutableStateFlow(LanguageFilter.ANY)

    @OptIn(FlowPreview::class)
    private val settledQuery = _query
        .debounce(DEBOUNCE_MS)
        .onStart { emit(_query.value) }
        .map { it.trim() }
        .distinctUntilChanged()

    val filters: StateFlow<SearchFilters> = combine(settledQuery, _sort, _language) { q, sort, language ->
        SearchFilters(q, sort, language)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SearchFilters())

    @OptIn(ExperimentalCoroutinesApi::class)
    val results: Flow<PagingData<Repo>> = filters
        .flatMapLatest { search.search(it) }
        .cachedIn(viewModelScope)

    val followed: StateFlow<Set<String>> = radar.observeWatched()
        .map { list -> list.mapTo(HashSet()) { it.repo.fullName } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun onQueryChange(text: String) { _query.value = text }
    fun onSortChange(sort: SortOrder) { _sort.value = sort }
    fun onLanguageChange(language: LanguageFilter) { _language.value = language }

    fun toggleFollow(repo: Repo) {
        viewModelScope.launch {
            if (repo.fullName in followed.value) radar.unfollow(repo.fullName) else radar.follow(repo)
        }
    }

    internal companion object {
        const val DEBOUNCE_MS = 400L
    }
}
