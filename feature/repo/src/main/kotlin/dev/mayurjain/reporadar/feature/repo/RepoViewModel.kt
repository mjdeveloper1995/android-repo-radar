package dev.mayurjain.reporadar.feature.repo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.domain.repository.RepoDetailsRepository
import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RepoUiState(
    val fullName: String,
    val repo: Repo? = null,
    val releases: List<Release> = emptyList(),
    val isFollowed: Boolean = false,
    val isRefreshing: Boolean = true,
    val error: Throwable? = null,
)

@HiltViewModel
class RepoViewModel internal constructor(
    private val fullName: String,
    private val details: RepoDetailsRepository,
    private val radar: RadarRepository,
) : ViewModel() {

    @Inject constructor(
        savedStateHandle: SavedStateHandle,
        details: RepoDetailsRepository,
        radar: RadarRepository,
    ) : this(savedStateHandle.toRoute<RepoRoute>().fullName, details, radar)

    private val status = MutableStateFlow(RefreshStatus())

    val uiState: StateFlow<RepoUiState> = combine(
        details.observeRepo(fullName),
        details.observeReleases(fullName),
        radar.observeIsWatched(fullName),
        status,
    ) { repo, releases, followed, status ->
        RepoUiState(fullName, repo, releases, followed, status.isRefreshing, status.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepoUiState(fullName))

    init {
        refresh()
        // Opening the repo is how the user "sees" a new release.
        viewModelScope.launch { radar.markSeen(fullName) }
    }

    fun refresh() {
        status.value = RefreshStatus(isRefreshing = true)
        viewModelScope.launch {
            val result = details.refresh(fullName)
            status.value = RefreshStatus(isRefreshing = false, error = result.exceptionOrNull())
        }
    }

    fun toggleFollow() {
        val state = uiState.value
        val repo = state.repo ?: return
        viewModelScope.launch {
            if (state.isFollowed) radar.unfollow(repo.fullName) else radar.follow(repo)
        }
    }

    fun dismissError() = status.update { it.copy(error = null) }

    private data class RefreshStatus(val isRefreshing: Boolean = false, val error: Throwable? = null)
}
