package dev.mayurjain.reporadar.core.data.search

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import dev.mayurjain.reporadar.core.database.RepoRadarDatabase
import dev.mayurjain.reporadar.core.database.entity.toModel
import dev.mayurjain.reporadar.core.domain.repository.SearchRepository
import dev.mayurjain.reporadar.core.domain.search.SearchQuery
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.SearchFilters
import dev.mayurjain.reporadar.core.network.GitHubDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

internal class OfflineFirstSearchRepository @Inject constructor(
    private val network: GitHubDataSource,
    private val db: RepoRadarDatabase,
    private val clock: Clock,
) : SearchRepository {

    @OptIn(ExperimentalPagingApi::class)
    override fun search(filters: SearchFilters): Flow<PagingData<Repo>> {
        val queryKey = SearchQuery.cacheKey(filters)
        return Pager(
            config = PagingConfig(
                pageSize = RepoSearchMediator.PAGE_SIZE,
                prefetchDistance = 10,
                enablePlaceholders = false,
            ),
            remoteMediator = RepoSearchMediator(filters, network, db, clock),
            pagingSourceFactory = { db.repoDao().pagingSource(queryKey) },
        ).flow.map { page -> page.map { it.toModel() } }
    }
}
