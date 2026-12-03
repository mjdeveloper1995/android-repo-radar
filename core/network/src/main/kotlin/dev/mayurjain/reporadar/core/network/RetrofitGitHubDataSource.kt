package dev.mayurjain.reporadar.core.network

import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.model.Release
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.network.model.toModel
import kotlinx.coroutines.CancellationException
import okhttp3.Headers
import retrofit2.HttpException
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_NOT_MODIFIED
import java.time.Instant
import javax.inject.Inject

internal class RetrofitGitHubDataSource @Inject constructor(
    private val api: GitHubApi,
) : GitHubDataSource {

    override suspend fun search(query: String, sort: String?, page: Int, perPage: Int): SearchPage = call {
        val response = api.searchRepositories(query, sort, page, perPage)
        SearchPage(response.totalCount, response.items.map { it.toModel() })
    }

    override suspend fun repository(fullName: String): Repo = call {
        val (owner, repo) = split(fullName)
        api.repository(owner, repo).toModel()
    }

    override suspend fun releases(fullName: String, perPage: Int): List<Release> = call {
        val (owner, repo) = split(fullName)
        api.releases(owner, repo, perPage).filterNot { it.draft }.map { it.toModel(fullName) }
    }

    override suspend fun latestRelease(fullName: String, etag: String?): LatestReleaseResult = call {
        val (owner, repo) = split(fullName)
        val response = api.latestRelease(owner, repo, etag)
        when {
            response.code() == HTTP_NOT_MODIFIED -> LatestReleaseResult.NotModified
            response.code() == HTTP_NOT_FOUND -> LatestReleaseResult.Updated(null, response.headers()["ETag"])
            response.isSuccessful -> LatestReleaseResult.Updated(
                release = response.body()?.toModel(fullName),
                etag = response.headers()["ETag"],
            )
            else -> throw HttpException(response)
        }
    }

    private fun split(fullName: String): Pair<String, String> {
        val parts = fullName.split('/')
        require(parts.size == 2 && parts.none { it.isBlank() }) { "Expected owner/repo, got $fullName" }
        return parts[0] to parts[1]
    }

    private inline fun <T> call(block: () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        throw e.toRadarError()
    } catch (e: IOException) {
        throw RadarError.Offline()
    }
}

internal fun HttpException.toRadarError(): RadarError {
    val headers = response()?.headers() ?: Headers.headersOf()
    return when {
        isRateLimited(code(), headers) -> RadarError.RateLimited(
            resetsAt = headers["x-ratelimit-reset"]?.toLongOrNull()?.let(Instant::ofEpochSecond),
        )
        code() == HTTP_NOT_FOUND -> RadarError.NotFound("Repository")
        else -> RadarError.Server(code())
    }
}

/** GitHub uses 403 *and* 429 for rate limits; a plain 403 can also mean "forbidden". */
internal fun isRateLimited(code: Int, headers: Headers): Boolean =
    (code == HTTP_FORBIDDEN || code == 429) &&
        (headers["x-ratelimit-remaining"] == "0" || headers["retry-after"] != null)
