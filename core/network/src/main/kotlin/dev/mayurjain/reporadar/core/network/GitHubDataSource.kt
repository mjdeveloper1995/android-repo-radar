package dev.mayurjain.reporadar.core.network

import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo

data class SearchPage(val totalCount: Int, val repos: List<Repo>)

sealed interface LatestReleaseResult {
    /** Same as last time: GitHub answered 304 and didn't count it against the rate limit. */
    data object NotModified : LatestReleaseResult

    /** [release] is null when the repo has no published releases yet. */
    data class Updated(val release: Release?, val etag: String?) : LatestReleaseResult
}

/** GitHub as the rest of the app sees it: domain models in, [dev.mayurjain.reporadar.core.model.RadarError] out. */
interface GitHubDataSource {
    suspend fun search(query: String, sort: String?, page: Int, perPage: Int): SearchPage
    suspend fun repository(fullName: String): Repo
    suspend fun releases(fullName: String, perPage: Int = 10): List<Release>
    suspend fun latestRelease(fullName: String, etag: String?): LatestReleaseResult
}
