package dev.mayurjain.reporadar.core.data

import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.network.GitHubDataSource
import dev.mayurjain.reporadar.core.network.LatestReleaseResult
import dev.mayurjain.reporadar.core.network.SearchPage

/** Scriptable GitHub: tests set what each call returns, or an error to throw. */
class FakeGitHubDataSource : GitHubDataSource {
    var searchPages: Map<Int, SearchPage> = emptyMap()
    var error: Exception? = null
    val searchCalls = mutableListOf<Pair<String, Int>>()

    val latest = mutableMapOf<String, LatestReleaseResult>()
    val latestEtagsSent = mutableListOf<String?>()
    var repos = mutableMapOf<String, Repo>()
    var releases = mutableMapOf<String, List<Release>>()

    override suspend fun search(query: String, sort: String?, page: Int, perPage: Int): SearchPage {
        searchCalls += query to page
        error?.let { throw it }
        return searchPages[page] ?: SearchPage(0, emptyList())
    }

    override suspend fun repository(fullName: String): Repo {
        error?.let { throw it }
        return repos.getValue(fullName)
    }

    override suspend fun releases(fullName: String, perPage: Int): List<Release> {
        error?.let { throw it }
        return releases[fullName].orEmpty()
    }

    override suspend fun latestRelease(fullName: String, etag: String?): LatestReleaseResult {
        latestEtagsSent += etag
        error?.let { throw it }
        return latest[fullName] ?: LatestReleaseResult.Updated(null, null)
    }
}
