package dev.mayurjain.reporadar.core.testing

import androidx.paging.PagingData
import dev.mayurjain.reporadar.core.domain.repository.PreferencesRepository
import dev.mayurjain.reporadar.core.domain.repository.RadarRepository
import dev.mayurjain.reporadar.core.domain.repository.RepoDetailsRepository
import dev.mayurjain.reporadar.core.domain.repository.SearchRepository
import dev.mayurjain.reporadar.core.domain.repository.SyncScheduler
import dev.mayurjain.reporadar.core.model.CheckInterval
import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.model.ThemePreference
import dev.mayurjain.reporadar.core.model.UserPreferences
import dev.mayurjain.reporadar.core.model.WatchedRepo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSearchRepository : SearchRepository {
    val requests = mutableListOf<SearchFilters>()
    var results: List<Repo> = SampleData.searchResults

    override fun search(filters: SearchFilters): Flow<PagingData<Repo>> {
        requests += filters
        return flowOf(PagingData.from(results))
    }
}

class FakeRadarRepository(initial: List<WatchedRepo> = emptyList()) : RadarRepository {
    val watched = MutableStateFlow(initial)
    val seen = mutableListOf<String>()
    var checkResult: Result<List<Release>> = Result.success(emptyList())
    var checks = 0

    override fun observeWatched(): Flow<List<WatchedRepo>> = watched
    override fun observeIsWatched(fullName: String): Flow<Boolean> =
        watched.map { list -> list.any { it.repo.fullName == fullName } }

    override suspend fun follow(repo: Repo) = watched.update {
        it + WatchedRepo(repo, TestNow, latestRelease = null, hasUnseenRelease = false, lastCheckedAt = null)
    }

    override suspend fun unfollow(fullName: String) = watched.update { list -> list.filterNot { it.repo.fullName == fullName } }

    override suspend fun markSeen(fullName: String) {
        seen += fullName
        watched.update { list -> list.map { if (it.repo.fullName == fullName) it.copy(hasUnseenRelease = false) else it } }
    }

    override suspend fun checkForNewReleases(): Result<List<Release>> {
        checks++
        return checkResult
    }
}

class FakeRepoDetailsRepository(
    repos: List<Repo> = SampleData.searchResults + SampleData.coil,
    releases: Map<String, List<Release>> = mapOf(SampleData.coil.fullName to SampleData.coilReleases),
) : RepoDetailsRepository {
    private val repos = MutableStateFlow(repos.associateBy { it.fullName })
    private val releases = MutableStateFlow(releases)
    var refreshResult: Result<Unit> = Result.success(Unit)
    val refreshed = mutableListOf<String>()

    override fun observeRepo(fullName: String): Flow<Repo?> = repos.map { it[fullName] }
    override fun observeReleases(fullName: String): Flow<List<Release>> = releases.map { it[fullName].orEmpty() }

    override suspend fun refresh(fullName: String): Result<Unit> {
        refreshed += fullName
        return refreshResult
    }
}

class FakePreferencesRepository(initial: UserPreferences = UserPreferences()) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state
    override suspend fun setTheme(theme: ThemePreference) = state.update { it.copy(theme = theme) }
    override suspend fun setCheckInterval(interval: CheckInterval) = state.update { it.copy(checkInterval = interval) }
    override suspend fun setNotifyOnRelease(enabled: Boolean) = state.update { it.copy(notifyOnRelease = enabled) }
    override suspend fun setWifiOnly(enabled: Boolean) = state.update { it.copy(wifiOnly = enabled) }
}

class FakeSyncScheduler : SyncScheduler {
    override val isChecking = MutableStateFlow(false)
    val scheduled = mutableListOf<UserPreferences>()
    var checkNowCalls = 0

    override fun schedule(preferences: UserPreferences) { scheduled += preferences }
    override fun checkNow() { checkNowCalls++ }
}
