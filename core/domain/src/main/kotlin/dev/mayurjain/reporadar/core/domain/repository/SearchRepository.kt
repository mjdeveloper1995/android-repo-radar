package dev.mayurjain.reporadar.core.domain.repository

import androidx.paging.PagingData
import dev.mayurjain.reporadar.core.model.Repo
import dev.mayurjain.reporadar.core.model.SearchFilters
import kotlinx.coroutines.flow.Flow

interface SearchRepository {
    /** Pages of results, served from the local cache and refreshed from GitHub. */
    fun search(filters: SearchFilters): Flow<PagingData<Repo>>
}
