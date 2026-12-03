package dev.mayurjain.reporadar.core.data.search

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import androidx.room.withTransaction
import dev.mayurjain.reporadar.core.database.RepoRadarDatabase
import dev.mayurjain.reporadar.core.database.entity.RepoEntity
import dev.mayurjain.reporadar.core.database.entity.SearchMetaEntity
import dev.mayurjain.reporadar.core.database.entity.SearchResultEntity
import dev.mayurjain.reporadar.core.database.entity.toEntity
import dev.mayurjain.reporadar.core.domain.search.SearchQuery
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.network.GitHubDataSource
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.Duration
import kotlin.math.min

/**
 * Fills the Room cache page by page from GitHub search. The UI only ever reads Room,
 * so results survive process death and are there offline.
 */
@OptIn(ExperimentalPagingApi::class)
internal class RepoSearchMediator(
    private val filters: SearchFilters,
    private val network: GitHubDataSource,
    private val db: RepoRadarDatabase,
    private val clock: Clock,
) : RemoteMediator<Int, RepoEntity>() {

    private val queryKey = SearchQuery.cacheKey(filters)
    private val searchDao = db.searchDao()
    private val repoDao = db.repoDao()

    override suspend fun initialize(): InitializeAction {
        val meta = searchDao.meta(queryKey) ?: return InitializeAction.LAUNCH_INITIAL_REFRESH
        val age = Duration.ofMillis(clock.millis() - meta.updatedAtMillis)
        return if (age < CACHE_TTL) InitializeAction.SKIP_INITIAL_REFRESH else InitializeAction.LAUNCH_INITIAL_REFRESH
    }

    override suspend fun load(loadType: LoadType, state: PagingState<Int, RepoEntity>): MediatorResult {
        val page = when (loadType) {
            LoadType.REFRESH -> 1
            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> searchDao.meta(queryKey)?.nextPage
                ?: return MediatorResult.Success(endOfPaginationReached = true)
        }
        return try {
            val result = network.search(SearchQuery.build(filters), filters.sort.apiValue, page, PAGE_SIZE)
            val now = clock.instant()
            val reachable = min(result.totalCount, MAX_RESULTS)
            val nextPage = if (result.repos.size < PAGE_SIZE || page * PAGE_SIZE >= reachable) null else page + 1

            db.withTransaction {
                if (loadType == LoadType.REFRESH) {
                    searchDao.clearResults(queryKey)
                    repoDao.deleteOrphans(now.minus(ORPHAN_TTL).toEpochMilli())
                }
                // Results can shift between pages while we scroll; never show a repo twice.
                val known = searchDao.repoIds(queryKey).toHashSet()
                val fresh = result.repos.filter { known.add(it.id) }
                repoDao.upsertAll(result.repos.map { it.toEntity(now) })
                val start = searchDao.nextPosition(queryKey)
                searchDao.insertResults(fresh.mapIndexed { i, repo -> SearchResultEntity(queryKey, start + i, repo.id) })
                searchDao.upsertMeta(SearchMetaEntity(queryKey, nextPage, result.totalCount, now.toEpochMilli()))
            }
            MediatorResult.Success(endOfPaginationReached = nextPage == null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediatorResult.Error(e)
        }
    }

    companion object {
        const val PAGE_SIZE = 30

        /** GitHub search never returns more than 1,000 results for one query. */
        const val MAX_RESULTS = 1_000
        val CACHE_TTL: Duration = Duration.ofHours(1)
        val ORPHAN_TTL: Duration = Duration.ofDays(7)
    }
}
